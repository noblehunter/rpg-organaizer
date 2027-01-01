package ru.rpgorganizer.user.controller;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ru.rpgorganizer.user.dto.UpdateProfileRequest;
import ru.rpgorganizer.user.entity.User;
import ru.rpgorganizer.user.service.UserService;

@RestController
@RequestMapping("/api/users")
public class CurrentUserController {

    private final UserService userService;

    public CurrentUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<CurrentUserResponse> getCurrentUser(
            Authentication authentication
    ) {
        User user = (User) authentication.getPrincipal();

        return ResponseEntity.ok(toResponse(user));
    }

    @PutMapping("/me")
    public ResponseEntity<CurrentUserResponse> updateCurrentUser(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        User currentUser = (User) authentication.getPrincipal();

        User updatedUser = userService.updateProfile(
                currentUser.getId(),
                request
        );

        return ResponseEntity.ok(toResponse(updatedUser));
    }

    private CurrentUserResponse toResponse(User user) {
        return new CurrentUserResponse(
                user.getId(),
                user.getEmail(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getAvatarUrl(),
                user.getTimezone()
        );
    }

    public record CurrentUserResponse(
            Long id,
            String email,
            String username,
            String firstName,
            String lastName,
            String avatarUrl,
            String timezone
    ) {}
}


