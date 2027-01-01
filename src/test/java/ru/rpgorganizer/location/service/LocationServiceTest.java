package ru.rpgorganizer.location.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.rpgorganizer.city.repository.CityRepository;
import ru.rpgorganizer.common.exception.ResourceNotFoundException;
import ru.rpgorganizer.location.dto.CreateLocationRequest;
import ru.rpgorganizer.location.dto.LocationResponse;
import ru.rpgorganizer.location.entity.Location;
import ru.rpgorganizer.location.repository.LocationRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LocationServiceTest {

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private CityRepository cityRepository;

    @InjectMocks
    private LocationService locationService;

    private Location location;

    @BeforeEach
    void setUp() {
        location = Location.create(
                1L,
                "Игровой клуб",
                "ул. Ленина, 10",
                "Помещение для настольных игр",
                5L
        );
    }

    @Test
    void getAllLocationsShouldReturnAllLocations() {
        when(locationRepository.findAllByOrderByNameAsc())
                .thenReturn(List.of(location));

        List<LocationResponse> result =
                locationService.getAllLocations();

        assertEquals(1, result.size());
        assertEquals("Игровой клуб", result.get(0).name());
        assertEquals(1L, result.get(0).cityId());

        verify(locationRepository).findAllByOrderByNameAsc();
    }

    @Test
    void getLocationsByCityShouldReturnLocationsFromCity() {
        when(cityRepository.existsById(1L)).thenReturn(true);
        when(locationRepository.findAllByCityIdOrderByNameAsc(1L))
                .thenReturn(List.of(location));

        List<LocationResponse> result =
                locationService.getLocationsByCity(1L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).cityId());

        verify(cityRepository).existsById(1L);
        verify(locationRepository).findAllByCityIdOrderByNameAsc(1L);
    }

    @Test
    void getLocationsByCityShouldThrowWhenCityDoesNotExist() {
        when(cityRepository.existsById(999L)).thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> locationService.getLocationsByCity(999L)
        );

        verify(locationRepository, never())
                .findAllByCityIdOrderByNameAsc(any());
    }

    @Test
    void searchLocationsShouldReturnMatchingLocations() {
        when(cityRepository.existsById(1L)).thenReturn(true);
        when(locationRepository
                .findByCityIdAndNameContainingIgnoreCaseOrderByNameAsc(
                        1L,
                        "клуб"
                ))
                .thenReturn(List.of(location));

        List<LocationResponse> result =
                locationService.searchLocations(1L, "клуб");

        assertEquals(1, result.size());
        assertEquals("Игровой клуб", result.get(0).name());

        verify(locationRepository)
                .findByCityIdAndNameContainingIgnoreCaseOrderByNameAsc(
                        1L,
                        "клуб"
                );
    }

    @Test
    void searchLocationsShouldTrimSearchText() {
        when(cityRepository.existsById(1L)).thenReturn(true);
        when(locationRepository
                .findByCityIdAndNameContainingIgnoreCaseOrderByNameAsc(
                        1L,
                        "клуб"
                ))
                .thenReturn(List.of(location));

        locationService.searchLocations(1L, "  клуб  ");

        verify(locationRepository)
                .findByCityIdAndNameContainingIgnoreCaseOrderByNameAsc(
                        1L,
                        "клуб"
                );
    }

    @Test
    void searchLocationsShouldRejectBlankName() {
        when(cityRepository.existsById(1L)).thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> locationService.searchLocations(1L, "   ")
        );

        verify(locationRepository, never())
                .findByCityIdAndNameContainingIgnoreCaseOrderByNameAsc(
                        any(),
                        any()
                );
    }

    @Test
    void getLocationByIdShouldReturnLocation() {
        when(locationRepository.findById(1L))
                .thenReturn(Optional.of(location));

        LocationResponse result =
                locationService.getLocationById(1L);

        assertEquals("Игровой клуб", result.name());
        assertEquals("ул. Ленина, 10", result.address());
        assertEquals(1L, result.cityId());
        assertEquals(5L, result.createdBy());
    }

    @Test
    void getLocationByIdShouldThrowWhenLocationDoesNotExist() {
        when(locationRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> locationService.getLocationById(999L)
        );
    }

    @Test
    void createLocationShouldSaveLocation() {
        CreateLocationRequest request = new CreateLocationRequest(
                1L,
                "Игровой клуб",
                "ул. Ленина, 10",
                "Помещение для настольных игр"
        );

        when(cityRepository.existsById(1L)).thenReturn(true);
        when(locationRepository.existsByCityIdAndNameAndAddress(
                1L,
                "Игровой клуб",
                "ул. Ленина, 10"
        )).thenReturn(false);
        when(locationRepository.save(any(Location.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LocationResponse result =
                locationService.createLocation(request, 5L);

        assertEquals("Игровой клуб", result.name());
        assertEquals("ул. Ленина, 10", result.address());
        assertEquals("Помещение для настольных игр", result.description());
        assertEquals(1L, result.cityId());
        assertEquals(5L, result.createdBy());

        verify(locationRepository).save(any(Location.class));
    }

    @Test
    void createLocationShouldTrimFields() {
        CreateLocationRequest request = new CreateLocationRequest(
                1L,
                "  Игровой клуб  ",
                "  ул. Ленина, 10  ",
                "  Помещение для игр  "
        );

        when(cityRepository.existsById(1L)).thenReturn(true);
        when(locationRepository.existsByCityIdAndNameAndAddress(
                1L,
                "Игровой клуб",
                "ул. Ленина, 10"
        )).thenReturn(false);
        when(locationRepository.save(any(Location.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LocationResponse result =
                locationService.createLocation(request, 5L);

        assertEquals("Игровой клуб", result.name());
        assertEquals("ул. Ленина, 10", result.address());
        assertEquals("Помещение для игр", result.description());
    }

    @Test
    void createLocationShouldConvertBlankDescriptionToNull() {
        CreateLocationRequest request = new CreateLocationRequest(
                1L,
                "Игровой клуб",
                "ул. Ленина, 10",
                "   "
        );

        when(cityRepository.existsById(1L)).thenReturn(true);
        when(locationRepository.existsByCityIdAndNameAndAddress(
                1L,
                "Игровой клуб",
                "ул. Ленина, 10"
        )).thenReturn(false);
        when(locationRepository.save(any(Location.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LocationResponse result =
                locationService.createLocation(request, 5L);

        assertNull(result.description());
    }

    @Test
    void createLocationShouldThrowWhenCityDoesNotExist() {
        CreateLocationRequest request = new CreateLocationRequest(
                999L,
                "Игровой клуб",
                "ул. Ленина, 10",
                null
        );

        when(cityRepository.existsById(999L)).thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> locationService.createLocation(request, 5L)
        );

        verify(locationRepository, never()).save(any());
    }

    @Test
    void createLocationShouldThrowWhenLocationAlreadyExists() {
        CreateLocationRequest request = new CreateLocationRequest(
                1L,
                "Игровой клуб",
                "ул. Ленина, 10",
                null
        );

        when(cityRepository.existsById(1L)).thenReturn(true);
        when(locationRepository.existsByCityIdAndNameAndAddress(
                1L,
                "Игровой клуб",
                "ул. Ленина, 10"
        )).thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> locationService.createLocation(request, 5L)
        );

        verify(locationRepository, never()).save(any());
    }

    @Test
    void createLocationShouldRejectBlankName() {
        CreateLocationRequest request = new CreateLocationRequest(
                1L,
                "   ",
                "ул. Ленина, 10",
                null
        );

        when(cityRepository.existsById(1L)).thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> locationService.createLocation(request, 5L)
        );

        verify(locationRepository, never()).save(any());
    }

    @Test
    void createLocationShouldRejectBlankAddress() {
        CreateLocationRequest request = new CreateLocationRequest(
                1L,
                "Игровой клуб",
                "   ",
                null
        );

        when(cityRepository.existsById(1L)).thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> locationService.createLocation(request, 5L)
        );

        verify(locationRepository, never()).save(any());
    }
}