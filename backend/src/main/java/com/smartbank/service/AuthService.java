package com.smartbank.service;
import com.smartbank.config.SecurityConfig;
import com.smartbank.dto.request.*;
import com.smartbank.dto.response.*;
import com.smartbank.entity.BankUser;
import com.smartbank.repository.BankUserRepository;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private static final long TOKEN_SECONDS = 900;
    private final BankUserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder encoder;
    private final String dummyHash;
    public AuthService(BankUserRepository users, PasswordEncoder passwords, JwtEncoder encoder) {
        this.users=users; this.passwords=passwords; this.encoder=encoder;
        this.dummyHash = passwords.encode(java.util.UUID.randomUUID().toString());
    }
    private String normalize(String email) { return email.strip().toLowerCase(Locale.ROOT); }
    private void checkPasswordBytes(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72 || password.indexOf(0) >= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid password length or characters");
    }
    public UserResponse register(RegisterRequest input) {
        checkPasswordBytes(input.password());
        String email = normalize(input.email());
        if (users.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        var user = new BankUser(input.fullName().strip(), email, passwords.encode(input.password()),
                "CUSTOMER", LocalDateTime.now(ZoneOffset.UTC));
        try { return UserResponse.from(users.saveAndFlush(user)); }
        catch (DataIntegrityViolationException ex) {
            // Handles concurrent duplicate registration; never expose SQL details.
            if (users.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
            throw ex;
        }
    }
    public LoginResponse login(LoginRequest input) {
        checkPasswordBytes(input.password());
        var user = users.findByEmail(normalize(input.email())).orElse(null);
        boolean matches = passwords.matches(input.password(), user == null ? dummyHash : user.getPasswordHash());
        if (user == null || !matches) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(SecurityConfig.ISSUER).audience(List.of(SecurityConfig.AUDIENCE))
                .subject(user.getId().toString()).issuedAt(now).expiresAt(now.plusSeconds(TOKEN_SECONDS))
                .claim("role", user.getRole()).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new LoginResponse(token, "Bearer", TOKEN_SECONDS, UserResponse.from(user));
    }
    public UserResponse currentUser(String subject) {
        Long id;
        try { id=Long.valueOf(subject); }
        catch (NumberFormatException ex) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED); }
        return users.findById(id).map(UserResponse::from).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
