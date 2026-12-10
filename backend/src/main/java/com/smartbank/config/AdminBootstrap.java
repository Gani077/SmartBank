package com.smartbank.config;

import com.smartbank.entity.BankUser;
import com.smartbank.repository.BankUserRepository;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminBootstrap {
    @Bean
    ApplicationRunner provisionAdmin(BankUserRepository users, PasswordEncoder encoder,
        @Value("${SMARTBANK_ADMIN_EMAIL:}") String email, @Value("${SMARTBANK_ADMIN_PASSWORD:}") String password) {
        return args -> {
            if (email.isBlank() && password.isBlank()) return;
            String normalized = email.strip().toLowerCase(Locale.ROOT);
            if (!normalized.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || normalized.length()>150 || password.length()<16 || password.getBytes(StandardCharsets.UTF_8).length>72 || password.indexOf(0)>=0)
                throw new IllegalStateException("Set a valid admin email and a private password of 16–72 UTF-8 bytes");
            var existing=users.findByEmail(normalized);
            if(existing.isPresent()) {
                if(!"ADMIN".equals(existing.get().getRole())) throw new IllegalStateException("Admin email already belongs to a customer; choose another email");
                return; // Never promote customers or overwrite an existing password on startup.
            }
            users.saveAndFlush(new BankUser("SmartBank Administrator",normalized,encoder.encode(password),"ADMIN",LocalDateTime.now(ZoneOffset.UTC)));
        };
    }
}
