package ru.rpgorganizer.gamesystem.service;

import ru.rpgorganizer.common.exception.ResourceNotFoundException;
import ru.rpgorganizer.gamesystem.dto.CreateGameSystemRequest;
import ru.rpgorganizer.gamesystem.dto.GameSystemResponse;
import ru.rpgorganizer.gamesystem.entity.GameSystem;
import ru.rpgorganizer.gamesystem.repository.GameSystemRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class GameSystemService {

    private final GameSystemRepository gameSystemRepository;

    public GameSystemService(GameSystemRepository gameSystemRepository) {
        this.gameSystemRepository = gameSystemRepository;
    }

    public List<GameSystemResponse> getAllActiveGameSystems() {
        return gameSystemRepository.findAllByActiveTrueOrderByNameAsc()
            .stream()
            .map(GameSystemResponse::from)
            .toList();
    }

    public GameSystemResponse getGameSystemById(Long id) {
        GameSystem gameSystem = gameSystemRepository.findByIdAndActiveTrue(id)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Игровая система с ID " + id + " не найдена"
            ));

        return GameSystemResponse.from(gameSystem);
    }

    public List<GameSystemResponse> searchGameSystems(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Поисковый запрос не должен быть пустым");
        }

        return gameSystemRepository
            .findByNameContainingIgnoreCaseAndActiveTrueOrderByNameAsc(name.trim())
            .stream()
            .map(GameSystemResponse::from)
            .toList();
    }

    @Transactional
    public GameSystemResponse createGameSystem(CreateGameSystemRequest request) {
        String name = request.name().trim();

        if (gameSystemRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException(
                "Игровая система с таким названием уже существует"
            );
        }

        String description = request.description();

        if (description != null) {
            description = description.trim();

            if (description.isEmpty()) {
                description = null;
            }
        }

        GameSystem gameSystem = GameSystem.create(name, description);
        GameSystem savedGameSystem = gameSystemRepository.save(gameSystem);

        return GameSystemResponse.from(savedGameSystem);
    }
}