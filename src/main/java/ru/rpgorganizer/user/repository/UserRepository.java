package ru.rpgorganizer.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.rpgorganizer.user.entity.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    Optional<User> findByIdAndActiveTrue(Long id);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);
}

