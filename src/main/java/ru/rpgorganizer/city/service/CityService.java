package ru.rpgorganizer.city.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.rpgorganizer.city.dto.CityResponse;
import ru.rpgorganizer.city.dto.CreateCityRequest;
import ru.rpgorganizer.city.entity.City;
import ru.rpgorganizer.city.repository.CityRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CityService {

    private final CityRepository cityRepository;

    public CityService(CityRepository cityRepository) {
        this.cityRepository = cityRepository;
    }

    public List<CityResponse> getAllCities() {
        return cityRepository.findAllByOrderByNameAsc()
                .stream()
                .map(CityResponse::from)
                .toList();
    }

    public List<CityResponse> searchCities(String name) {
        String normalizedName = normalizeRequired(name, "Название города");

        return cityRepository
                .findByNameContainingIgnoreCaseOrderByNameAsc(normalizedName)
                .stream()
                .map(CityResponse::from)
                .toList();
    }

    public CityResponse getCityById(Long id) {
        City city = cityRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Город с ID " + id + " не найден")
                );

        return CityResponse.from(city);
    }

    @Transactional
    public CityResponse createCity(CreateCityRequest request) {
        String name = normalizeRequired(request.name(), "Название города");
        String region = normalizeOptional(request.region());
        String country = normalizeRequired(request.country(), "Название страны");

        if (cityRepository.existsByNameAndRegionAndCountry(
                name,
                region,
                country
        )) {
            throw new IllegalArgumentException(
                    "Такой город уже существует"
            );
        }

        City city = City.create(name, region, country);

        City savedCity = cityRepository.save(city);

        return CityResponse.from(savedCity);
    }

    private String normalizeRequired(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " обязательно");
        }

        return value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}