package com.example.coursetracker.gateway.service;

import com.example.coursetracker.common.LoginRequest;
import com.example.coursetracker.common.LoginResponse;
import com.example.coursetracker.gateway.domain.UserEntity;
import com.example.coursetracker.gateway.repo.UserRepository;
import com.example.coursetracker.gateway.security.JwtService;
import com.example.coursetracker.gateway.web.GatewayException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

/** Регистрация закрыта: пользователи создаются только миграцией/админом. */
@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        String email = request.email() == null ? "" : request.email().trim().toLowerCase(Locale.ROOT);
        UserEntity user = users.findByEmail(email)
                .orElseThrow(() -> new GatewayException(401, "Неверный логин или пароль"));
        if (request.password() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new GatewayException(401, "Неверный логин или пароль");
        }
        return new LoginResponse(jwtService.generate(user.getEmail()), "Bearer",
                jwtService.ttlSeconds(), user.getEmail());
    }
}
