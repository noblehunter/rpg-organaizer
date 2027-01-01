package ru.rpgorganizer.gamesystem.controller;

import ru.rpgorganizer.gamesystem.dto.CreateGameSystemRequest;
import ru.rpgorganizer.gamesystem.dto.GameSystemResponse;
import ru.rpgorganizer.gamesystem.service.GameSystemService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/game-systems")
public class GameSystemController {

    private final GameSystemService gameSystemService;

    public GameSystemController(GameSystemService gameSystemService) {
        this.gameSystemService = gameSystemService;
    }

    @GetMapping
    public ResponseEntity<List<GameSystemResponse>> getAllGameSystems() {
        return ResponseEntity.ok(gameSystemService.getAllActiveGameSystems());
    }

    @GetMapping("/{id}")
    public ResponseEntity<GameSystemResponse> getGameSystemById(
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(gameSystemService.getGameSystemById(id));
    }

    @GetMapping("/search")
    public ResponseEntity<List<GameSystemResponse>> searchGameSystems(
        @RequestParam String name
    ) {
        return ResponseEntity.ok(gameSystemService.searchGameSystems(name));
    }

    @PostMapping
    public ResponseEntity<GameSystemResponse> createGameSystem(
        @Valid @RequestBody CreateGameSystemRequest request
    ) {
        GameSystemResponse response = gameSystemService.createGameSystem(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}