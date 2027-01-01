package ru.rpgorganizer.gamesystem.service;

import ru.rpgorganizer.common.exception.ResourceNotFoundException;
import ru.rpgorganizer.gamesystem.dto.CreateGameSystemRequest;
import ru.rpgorganizer.gamesystem.dto.GameSystemResponse;
import ru.rpgorganizer.gamesystem.entity.GameSystem;
import ru.rpgorganizer.gamesystem.repository.GameSystemRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameSystemServiceTest {

    @Mock
    private GameSystemRepository gameSystemRepository;

    @InjectMocks
    private GameSystemService gameSystemService;

    @Test
    void getAllActiveGameSystemsShouldReturnList() {
        GameSystem first = GameSystem.create("Dungeons & Dragons", "Fantasy RPG");
        GameSystem second = GameSystem.create("Pathfinder", "Fantasy RPG");

        when(gameSystemRepository.findAllByActiveTrueOrderByNameAsc())
            .thenReturn(List.of(first, second));

        List<GameSystemResponse> result =
            gameSystemService.getAllActiveGameSystems();

        assertEquals(2, result.size());
        assertEquals("Dungeons & Dragons", result.get(0).name());
        assertEquals("Pathfinder", result.get(1).name());

        verify(gameSystemRepository).findAllByActiveTrueOrderByNameAsc();
    }

    @Test
    void getAllActiveGameSystemsShouldReturnEmptyList() {
        when(gameSystemRepository.findAllByActiveTrueOrderByNameAsc())
            .thenReturn(List.of());

        List<GameSystemResponse> result =
            gameSystemService.getAllActiveGameSystems();

        assertTrue(result.isEmpty());
    }

    @Test
    void getGameSystemByIdShouldReturnSystem() {
        GameSystem gameSystem =
            GameSystem.create("Dungeons & Dragons", "Fantasy RPG");

        when(gameSystemRepository.findByIdAndActiveTrue(1L))
            .thenReturn(Optional.of(gameSystem));

        GameSystemResponse result =
            gameSystemService.getGameSystemById(1L);

        assertEquals("Dungeons & Dragons", result.name());
        assertEquals("Fantasy RPG", result.description());
        assertTrue(result.active());
    }

    @Test
    void getGameSystemByIdShouldThrowWhenNotFound() {
        when(gameSystemRepository.findByIdAndActiveTrue(999L))
            .thenReturn(Optional.empty());

        assertThrows(
            ResourceNotFoundException.class,
            () -> gameSystemService.getGameSystemById(999L)
        );
    }

    @Test
    void searchGameSystemsShouldReturnMatches() {
        GameSystem gameSystem =
            GameSystem.create("Dungeons & Dragons", "Fantasy RPG");

        when(gameSystemRepository
            .findByNameContainingIgnoreCaseAndActiveTrueOrderByNameAsc("dungeons"))
            .thenReturn(List.of(gameSystem));

        List<GameSystemResponse> result =
            gameSystemService.searchGameSystems(" dungeons ");

        assertEquals(1, result.size());
        assertEquals("Dungeons & Dragons", result.get(0).name());
    }

    @Test
    void searchGameSystemsShouldReturnEmptyListWhenNoMatches() {
        when(gameSystemRepository
            .findByNameContainingIgnoreCaseAndActiveTrueOrderByNameAsc("unknown"))
            .thenReturn(List.of());

        List<GameSystemResponse> result =
            gameSystemService.searchGameSystems("unknown");

        assertTrue(result.isEmpty());
    }

    @Test
    void searchGameSystemsShouldRejectBlankQuery() {
        assertThrows(
            IllegalArgumentException.class,
            () -> gameSystemService.searchGameSystems("   ")
        );

        verifyNoInteractions(gameSystemRepository);
    }

    @Test
    void createGameSystemShouldSaveSystem() {
        CreateGameSystemRequest request =
            new CreateGameSystemRequest("  Dungeons & Dragons  ", "  Fantasy RPG  ");

        when(gameSystemRepository.existsByNameIgnoreCase("Dungeons & Dragons"))
            .thenReturn(false);

        when(gameSystemRepository.save(any(GameSystem.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        GameSystemResponse result =
            gameSystemService.createGameSystem(request);

        assertEquals("Dungeons & Dragons", result.name());
        assertEquals("Fantasy RPG", result.description());
        assertTrue(result.active());

        verify(gameSystemRepository).save(any(GameSystem.class));
    }

    @Test
    void createGameSystemShouldConvertBlankDescriptionToNull() {
        CreateGameSystemRequest request =
            new CreateGameSystemRequest("Pathfinder", "   ");

        when(gameSystemRepository.existsByNameIgnoreCase("Pathfinder"))
            .thenReturn(false);

        when(gameSystemRepository.save(any(GameSystem.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        GameSystemResponse result =
            gameSystemService.createGameSystem(request);

        assertNull(result.description());
    }

    @Test
    void createGameSystemShouldRejectDuplicateName() {
        CreateGameSystemRequest request =
            new CreateGameSystemRequest("Dungeons & Dragons", "Fantasy RPG");

        when(gameSystemRepository.existsByNameIgnoreCase("Dungeons & Dragons"))
            .thenReturn(true);

        assertThrows(
            IllegalArgumentException.class,
            () -> gameSystemService.createGameSystem(request)
        );

        verify(gameSystemRepository, never()).save(any(GameSystem.class));
    }
}