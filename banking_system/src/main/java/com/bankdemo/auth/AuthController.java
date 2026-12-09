package com.bankdemo.auth;

import com.bankdemo.auth.AuthDtos.AuthResponse;
import com.bankdemo.auth.AuthDtos.LoginRequest;
import com.bankdemo.auth.AuthDtos.RegisterRequest;
import com.bankdemo.common.Role;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return auth.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @PostMapping("/demo-login")
    public AuthResponse demoLogin(@RequestParam Role role) {
        return auth.demoLogin(role);
    }
}