package ru.rpgorganizer.location.dto;

import ru.rpgorganizer.location.entity.Location;

public record LocationResponse(
        Long id,
        Long cityId,
        String name,
        String address,
        String description,
        Long createdBy
) {

    public static LocationResponse from(Location location) {
        return new LocationResponse(
                location.getId(),
                location.getCityId(),
                location.getName(),
                location.getAddress(),
                location.getDescription(),
                location.getCreatedBy()
        );
    }
}