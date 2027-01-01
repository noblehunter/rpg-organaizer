package ru.rpgorganizer.location.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateLocationRequest(

        @NotNull(message = "Необходимо выбрать город")
        @Positive(message = "Идентификатор города должен быть положительным")
        Long cityId,

        @NotBlank(message = "Название места обязательно")
        @Size(max = 150, message = "Название места не должно превышать 150 символов")
        String name,

        @NotBlank(message = "Адрес обязателен")
        @Size(max = 255, message = "Адрес не должен превышать 255 символов")
        String address,

        String description

) {
}