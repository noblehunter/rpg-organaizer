package ru.rpgorganizer.auth.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import ru.rpgorganizer.auth.dto.AuthResponse;
import ru.rpgorganizer.auth.dto.LoginRequest;
import ru.rpgorganizer.auth.dto.RegisterRequest;
import ru.rpgorganizer.auth.service.AuthService;
import ru.rpgorganizer.auth.service.JwtService;
import ru.rpgorganizer.auth.config.JwtProperties;
import ru.rpgorganizer.user.entity.User;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            JwtProperties jwtProperties
    ) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        User user = authService.register(request);

        RegisterResponse response = new RegisterResponse(
                user.getId(),
                user.getEmail(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        User user = authService.login(request);
        String token = jwtService.generateToken(user);

        AuthResponse response = new AuthResponse(
                token,
                "Bearer",
                jwtProperties.getExpirationMs(),
                user.getId(),
                user.getEmail(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName()
        );

        return ResponseEntity.ok(response);
    }

    public record RegisterResponse(
            Long id,
            String email,
            String username,
            String firstName,
            String lastName
    ) {}
}

