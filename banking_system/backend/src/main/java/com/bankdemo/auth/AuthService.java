package com.bankdemo.auth;

import com.bankdemo.auth.AuthDtos.AuthResponse;
import com.bankdemo.auth.AuthDtos.LoginRequest;
import com.bankdemo.auth.AuthDtos.RegisterRequest;
import com.bankdemo.common.ApiException;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.user.User;
import com.bankdemo.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final boolean demoEnabled;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt,
                       @Value("${app.demo.enabled}") boolean demoEnabled) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.demoEnabled = demoEnabled;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (users.existsByUsername(request.username())) throw ApiException.conflict("Username already taken");
        if (users.existsByEmail(request.email())) throw ApiException.conflict("Email already registered");
        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        user.setPasswordHash(encoder.encode(request.password()));
        user.setRole(Role.CUSTOMER);
        users.save(user);
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = users.findByUsername(request.username())
                .orElseThrow(() -> ApiException.unauthorized("Invalid credentials"));
        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid credentials");
        }
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse demoLogin(Role role) {
        if (!demoEnabled) throw ApiException.forbidden("Demo login is disabled");
        User user = users.findByUsername("demo_" + role.name().toLowerCase())
                .orElseThrow(() -> ApiException.notFound("Demo user not found"));
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public UserProfile profile(AuthUser actor) {
        User user = users.findById(actor.id()).orElseThrow(() -> ApiException.notFound("User not found"));
        return new UserProfile(user.getFullName(), user.getRole());
    }

    public record UserProfile(String displayName, Role role) { }

    private AuthResponse toResponse(User user) {
        return new AuthResponse(jwt.generate(user), user.getUsername(), user.getFullName(), user.getRole());
    }
}