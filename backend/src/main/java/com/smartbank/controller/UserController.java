package com.smartbank.controller;
import com.smartbank.dto.response.UserResponse;
import com.smartbank.service.AuthService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/v1")
public class UserController {
    private final AuthService auth;
    public UserController(AuthService auth) { this.auth=auth; }
    @GetMapping("/users/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) { return auth.currentUser(jwt.getSubject()); }
    // A minimal role check, not an administrative banking operation.
    @GetMapping("/admin/access")
    public Map<String,String> adminAccess() { return Map.of("access", "ADMIN"); }
}
