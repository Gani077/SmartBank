package com.smartbank.controller;
import com.jayway.jsonpath.JsonPath;
import com.smartbank.entity.BankUser;
import com.smartbank.repository.BankUserRepository;
import com.smartbank.config.SecurityConfig;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.junit.jupiter.api.Test;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthControllerTest {
    @LocalServerPort int port;
    @Autowired BankUserRepository users;
    @Autowired PasswordEncoder passwords;
    @Autowired JwtEncoder encoder;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final String PASSWORD="Integration-Test-Only-123!";
    private String email() { return "auth-test-"+UUID.randomUUID()+"@example.invalid"; }
    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/v1"+path)).timeout(Duration.ofSeconds(20));
    }
    private HttpResponse<String> post(String path, String json) throws Exception {
        return client.send(request(path).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.ofString());
    }
    private HttpResponse<String> get(String path,String token) throws Exception {
        var req=request(path); if(token!=null) req.header("Authorization","Bearer "+token);
        return client.send(req.GET().build(),HttpResponse.BodyHandlers.ofString());
    }
    private String registration(String email) {
        return "{\"fullName\":\"Integration User\",\"email\":\""+email+"\",\"password\":\""+PASSWORD+"\"}";
    }
    private String loginBody(String email,String password) {
        return "{\"email\":\""+email+"\",\"password\":\""+password+"\"}";
    }
    private void cleanup(String email) { users.findByEmail(email).ifPresent(u -> users.deleteById(u.getId())); }
    @Test void customerRegistrationLoginAndProfile() throws Exception {
        String email=email();
        try {
            var registered=post("/auth/register",registration(email));
            assertThat(registered.statusCode()).isEqualTo(201);
            assertThat(JsonPath.<String>read(registered.body(),"$.role")).isEqualTo("CUSTOMER");
            var saved=users.findByEmail(email).orElseThrow();
            assertThat(saved.getPasswordHash()).isNotEqualTo(PASSWORD);
            assertThat(passwords.matches(PASSWORD,saved.getPasswordHash())).isTrue();
            assertThat(registered.body()).doesNotContain("passwordHash",PASSWORD);
            var logged=post("/auth/login",loginBody(email,PASSWORD));
            assertThat(logged.statusCode()).isEqualTo(200);
            String token=JsonPath.read(logged.body(),"$.accessToken");
            var me=get("/users/me",token);
            assertThat(me.statusCode()).isEqualTo(200);
            assertThat(JsonPath.<String>read(me.body(),"$.email")).isEqualTo(email);
            assertThat(get("/admin/access",token).statusCode()).isEqualTo(403);
            assertThat(post("/auth/login",loginBody(email,"Wrong-password-123")).statusCode()).isEqualTo(401);
        } finally { cleanup(email); }
    }
    @Test void duplicateRegistrationConflicts() throws Exception {
        String email=email();
        try {
            assertThat(post("/auth/register",registration(email)).statusCode()).isEqualTo(201);
            assertThat(post("/auth/register",registration(email)).statusCode()).isEqualTo(409);
        } finally { cleanup(email); }
    }
    @Test void invalidRegistrationRejected() throws Exception {
        assertThat(post("/auth/register","{}").statusCode()).isEqualTo(400);
    }
    @Test void anonymousProfileRejected() throws Exception {
        assertThat(get("/users/me",null).statusCode()).isEqualTo(401);
    }
    @Test void malformedTokenRejected() throws Exception {
        assertThat(get("/users/me","invalid.token.value").statusCode()).isEqualTo(401);
    }
    @Test void expiredTokenRejected() throws Exception {
        Instant now=Instant.now();
        var claims=JwtClaimsSet.builder().issuer(SecurityConfig.ISSUER).audience(List.of(SecurityConfig.AUDIENCE))
                .subject("1").claim("role","CUSTOMER").issuedAt(now.minusSeconds(600)).expiresAt(now.minusSeconds(180)).build();
        String token=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
        assertThat(get("/users/me",token).statusCode()).isEqualTo(401);
    }
    @Test void adminRoleCanAccessAdminProbe() throws Exception {
        String email=email();
        try {
            users.saveAndFlush(new BankUser("Integration Admin",email,passwords.encode(PASSWORD),"ADMIN",LocalDateTime.now(ZoneOffset.UTC)));
            var login=post("/auth/login",loginBody(email,PASSWORD));
            assertThat(login.statusCode()).isEqualTo(200);
            String token=JsonPath.read(login.body(),"$.accessToken");
            assertThat(get("/admin/access",token).statusCode()).isEqualTo(200);
        } finally { cleanup(email); }
    }
}
