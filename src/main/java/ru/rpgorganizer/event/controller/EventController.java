package ru.rpgorganizer.event.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import ru.rpgorganizer.event.dto.CreateEventRequest;
import ru.rpgorganizer.event.dto.EventResponse;
import ru.rpgorganizer.event.service.EventService;
import ru.rpgorganizer.user.entity.User;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/city/{cityId}")
    public ResponseEntity<List<EventResponse>> getEventsByCity(
            @PathVariable Long cityId
    ) {
        return ResponseEntity.ok(
                eventService.getEventsByCity(cityId)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getEventById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        User currentUser = (User) authentication.getPrincipal();

        return ResponseEntity.ok(
                eventService.getEventById(id, currentUser.getId())
        );
    }

    @GetMapping("/my")
    public ResponseEntity<List<EventResponse>> getMyEvents(
            Authentication authentication
    ) {
        User currentUser = (User) authentication.getPrincipal();

        return ResponseEntity.ok(
                eventService.getEventsByOrganizer(currentUser.getId())
        );
    }

    @PostMapping
    public ResponseEntity<EventResponse> createEvent(
            Authentication authentication,
            @Valid @RequestBody CreateEventRequest request
    ) {
        User currentUser = (User) authentication.getPrincipal();

        EventResponse response = eventService.createEvent(
                request,
                currentUser.getId()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
