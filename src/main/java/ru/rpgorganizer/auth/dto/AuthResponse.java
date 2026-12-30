package ru.rpgorganizer.auth.dto;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresIn,
        Long userId,
        String email,
        String username,
        String firstName,
        String lastName
) {}
