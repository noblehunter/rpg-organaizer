package ru.rpgorganizer.location.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.rpgorganizer.location.entity.Location;

import java.util.List;

public interface LocationRepository extends JpaRepository<Location, Long> {

    List<Location> findAllByOrderByNameAsc();

    List<Location> findAllByCityIdOrderByNameAsc(Long cityId);

    List<Location> findByCityIdAndNameContainingIgnoreCaseOrderByNameAsc(
            Long cityId,
            String name
    );

    boolean existsByCityIdAndNameAndAddress(
            Long cityId,
            String name,
            String address
    );
}