package ru.rpgorganizer.location.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import ru.rpgorganizer.location.dto.CreateLocationRequest;
import ru.rpgorganizer.location.dto.LocationResponse;
import ru.rpgorganizer.location.service.LocationService;
import ru.rpgorganizer.user.entity.User;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping
    public ResponseEntity<List<LocationResponse>> getAllLocations() {
        return ResponseEntity.ok(
                locationService.getAllLocations()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<LocationResponse> getLocationById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                locationService.getLocationById(id)
        );
    }

    @GetMapping("/by-city/{cityId}")
    public ResponseEntity<List<LocationResponse>> getLocationsByCity(
            @PathVariable Long cityId
    ) {
        return ResponseEntity.ok(
                locationService.getLocationsByCity(cityId)
        );
    }

    @GetMapping("/search")
    public ResponseEntity<List<LocationResponse>> searchLocations(
            @RequestParam Long cityId,
            @RequestParam String name
    ) {
        return ResponseEntity.ok(
                locationService.searchLocations(cityId, name)
        );
    }

    @PostMapping
    public ResponseEntity<LocationResponse> createLocation(
            Authentication authentication,
            @Valid @RequestBody CreateLocationRequest request
    ) {
        User currentUser = (User) authentication.getPrincipal();

        LocationResponse response = locationService.createLocation(
                request,
                currentUser.getId()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}