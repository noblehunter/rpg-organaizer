package ru.rpgorganizer.city.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCityRequest(

        @NotBlank(message = "Название города обязательно")
        @Size(max = 150, message = "Название города не должно превышать 150 символов")
        String name,

        @Size(max = 150, message = "Название региона не должно превышать 150 символов")
        String region,

        @NotBlank(message = "Название страны обязательно")
        @Size(max = 100, message = "Название страны не должно превышать 100 символов")
        String country

) {
}