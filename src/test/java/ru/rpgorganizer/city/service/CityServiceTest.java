package ru.rpgorganizer.city.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.rpgorganizer.city.dto.CityResponse;
import ru.rpgorganizer.city.dto.CreateCityRequest;
import ru.rpgorganizer.city.entity.City;
import ru.rpgorganizer.city.repository.CityRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CityServiceTest {

    @Mock
    private CityRepository cityRepository;

    @InjectMocks
    private CityService cityService;

    @Test
    void getAllCitiesShouldReturnCityList() {
        City city = City.create("Москва", "Московская область", "Россия");
        City secondCity = City.create("Казань", "Татарстан", "Россия");

        when(cityRepository.findAllByOrderByNameAsc())
                .thenReturn(List.of(city, secondCity));

        List<CityResponse> result = cityService.getAllCities();

        assertEquals(2, result.size());
        assertEquals("Москва", result.get(0).name());
        assertEquals("Казань", result.get(1).name());

        verify(cityRepository).findAllByOrderByNameAsc();
    }

    @Test
    void searchCitiesShouldReturnMatchingCities() {
        City city = City.create("Москва", "Московская область", "Россия");

        when(cityRepository
                .findByNameContainingIgnoreCaseOrderByNameAsc("Моск"))
                .thenReturn(List.of(city));

        List<CityResponse> result = cityService.searchCities("Моск");

        assertEquals(1, result.size());
        assertEquals("Москва", result.get(0).name());

        verify(cityRepository)
                .findByNameContainingIgnoreCaseOrderByNameAsc("Моск");
    }

    @Test
    void getCityByIdShouldReturnCity() {
        City city = City.create("Москва", "Московская область", "Россия");

        when(cityRepository.findById(1L))
                .thenReturn(Optional.of(city));

        CityResponse result = cityService.getCityById(1L);

        assertEquals("Москва", result.name());
        assertEquals("Московская область", result.region());
        assertEquals("Россия", result.country());
    }

    @Test
    void getCityByIdShouldThrowWhenCityDoesNotExist() {
        when(cityRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> cityService.getCityById(999L)
        );
    }

    @Test
    void createCityShouldNormalizeInput() {
        CreateCityRequest request = new CreateCityRequest(
                " Москва ",
                " Московская область ",
                " Россия "
        );

        when(cityRepository.existsByNameAndRegionAndCountry(
                "Москва",
                "Московская область",
                "Россия"
        )).thenReturn(false);

        when(cityRepository.save(any(City.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CityResponse result = cityService.createCity(request);

        assertEquals("Москва", result.name());
        assertEquals("Московская область", result.region());
        assertEquals("Россия", result.country());

        verify(cityRepository).save(any(City.class));
    }

    @Test
    void createCityShouldConvertBlankRegionToNull() {
        CreateCityRequest request = new CreateCityRequest(
                "Москва",
                "   ",
                "Россия"
        );

        when(cityRepository.existsByNameAndRegionAndCountry(
                "Москва",
                null,
                "Россия"
        )).thenReturn(false);

        when(cityRepository.save(any(City.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CityResponse result = cityService.createCity(request);

        assertNull(result.region());

        verify(cityRepository).existsByNameAndRegionAndCountry(
                "Москва",
                null,
                "Россия"
        );
    }

    @Test
    void createCityShouldRejectDuplicate() {
        CreateCityRequest request = new CreateCityRequest(
                "Москва",
                "Московская область",
                "Россия"
        );

        when(cityRepository.existsByNameAndRegionAndCountry(
                "Москва",
                "Московская область",
                "Россия"
        )).thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> cityService.createCity(request)
        );

        verify(cityRepository, never()).save(any(City.class));
    }

    @Test
    void createCityShouldRejectBlankName() {
        CreateCityRequest request = new CreateCityRequest(
                "   ",
                "Московская область",
                "Россия"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> cityService.createCity(request)
        );

        verify(cityRepository, never()).save(any(City.class));
    }

    @Test
    void createCityShouldRejectBlankCountry() {
        CreateCityRequest request = new CreateCityRequest(
                "Москва",
                "Московская область",
                "   "
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> cityService.createCity(request)
        );

        verify(cityRepository, never()).save(any(City.class));
    }
}