package ru.rpgorganizer.gamesystem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateGameSystemRequest(

    @NotBlank(message = "Название игровой системы обязательно")
    @Size(max = 150, message = "Название не должно превышать 150 символов")
    String name,

    String description

) {
}