package ru.rpgorganizer.city.dto;

import ru.rpgorganizer.city.entity.City;

public record CityResponse(
        Long id,
        String name,
        String region,
        String country
) {

    public static CityResponse from(City city) {
        return new CityResponse(
                city.getId(),
                city.getName(),
                city.getRegion(),
                city.getCountry()
        );
    }
}