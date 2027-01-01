package ru.rpgorganizer.location.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.rpgorganizer.city.repository.CityRepository;
import ru.rpgorganizer.common.exception.ResourceNotFoundException;
import ru.rpgorganizer.location.dto.CreateLocationRequest;
import ru.rpgorganizer.location.dto.LocationResponse;
import ru.rpgorganizer.location.entity.Location;
import ru.rpgorganizer.location.repository.LocationRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class LocationService {

    private final LocationRepository locationRepository;
    private final CityRepository cityRepository;

    public LocationService(
            LocationRepository locationRepository,
            CityRepository cityRepository
    ) {
        this.locationRepository = locationRepository;
        this.cityRepository = cityRepository;
    }

    public List<LocationResponse> getAllLocations() {
        return locationRepository.findAllByOrderByNameAsc()
                .stream()
                .map(LocationResponse::from)
                .toList();
    }

    public List<LocationResponse> getLocationsByCity(Long cityId) {
        validateCityExists(cityId);

        return locationRepository.findAllByCityIdOrderByNameAsc(cityId)
                .stream()
                .map(LocationResponse::from)
                .toList();
    }

    public List<LocationResponse> searchLocations(
            Long cityId,
            String name
    ) {
        validateCityExists(cityId);

        String normalizedName = normalizeRequired(
                name,
                "Название места"
        );

        return locationRepository
                .findByCityIdAndNameContainingIgnoreCaseOrderByNameAsc(
                        cityId,
                        normalizedName
                )
                .stream()
                .map(LocationResponse::from)
                .toList();
    }

    public LocationResponse getLocationById(Long id) {
        Location location = locationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Место проведения с ID " + id + " не найдено"
                        )
                );

        return LocationResponse.from(location);
    }

    @Transactional
    public LocationResponse createLocation(
            CreateLocationRequest request,
            Long createdBy
    ) {
        validateCityExists(request.cityId());

        String name = normalizeRequired(
                request.name(),
                "Название места"
        );

        String address = normalizeRequired(
                request.address(),
                "Адрес"
        );

        String description = normalizeOptional(request.description());

        if (locationRepository.existsByCityIdAndNameAndAddress(
                request.cityId(),
                name,
                address
        )) {
            throw new IllegalArgumentException(
                    "Такое место проведения уже существует в этом городе"
            );
        }

        Location location = Location.create(
                request.cityId(),
                name,
                address,
                description,
                createdBy
        );

        Location savedLocation = locationRepository.save(location);

        return LocationResponse.from(savedLocation);
    }

    private void validateCityExists(Long cityId) {
        if (cityId == null || cityId <= 0) {
            throw new IllegalArgumentException(
                    "Необходимо указать корректный идентификатор города"
            );
        }

        if (!cityRepository.existsById(cityId)) {
            throw new ResourceNotFoundException(
                    "Город с ID " + cityId + " не найден"
            );
        }
    }

    private String normalizeRequired(
            String value,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " обязательно"
            );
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
