package ru.rpgorganizer.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "Email обязателен")
        @Email(message = "Некорректный формат email")
        @Size(max = 255, message = "Email слишком длинный")
        String email,

        @NotBlank(message = "Имя пользователя обязательно")
        @Size(min = 3, max = 50,
                message = "Username должен содержать от 3 до 50 символов")
        String username,

        @NotBlank(message = "Пароль обязателен")
        @Size(min = 8, max = 72,
                message = "Пароль должен содержать от 8 до 72 символов")
        String password,

        @Size(max = 100, message = "Имя слишком длинное")
        String firstName,

        @Size(max = 100, message = "Фамилия слишком длинная")
        String lastName
) {
}

