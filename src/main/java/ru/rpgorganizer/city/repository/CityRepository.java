package ru.rpgorganizer.city.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.rpgorganizer.city.entity.City;

import java.util.List;

public interface CityRepository extends JpaRepository<City, Long> {

    List<City> findAllByOrderByNameAsc();

    List<City> findByNameContainingIgnoreCaseOrderByNameAsc(String name);

    boolean existsByNameAndRegionAndCountry(
            String name,
            String region,
            String country
    );
}