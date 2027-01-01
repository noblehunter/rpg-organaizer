package ru.rpgorganizer.gamesystem.dto;

import ru.rpgorganizer.gamesystem.entity.GameSystem;

public record GameSystemResponse(
    Long id,
    String name,
    String description,
    boolean active
) {

    public static GameSystemResponse from(GameSystem gameSystem) {
        return new GameSystemResponse(
            gameSystem.getId(),
            gameSystem.getName(),
            gameSystem.getDescription(),
            gameSystem.isActive()
        );
    }
}