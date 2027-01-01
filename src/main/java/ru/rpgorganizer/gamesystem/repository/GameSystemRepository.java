package ru.rpgorganizer.gamesystem.repository;

import ru.rpgorganizer.gamesystem.entity.GameSystem;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GameSystemRepository extends JpaRepository<GameSystem, Long> {

    List<GameSystem> findAllByOrderByNameAsc();

    List<GameSystem> findAllByActiveTrueOrderByNameAsc();

    List<GameSystem> findByNameContainingIgnoreCaseAndActiveTrueOrderByNameAsc(String name);

    Optional<GameSystem> findByIdAndActiveTrue(Long id);

    boolean existsByNameIgnoreCase(String name);
}