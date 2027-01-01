package ru.rpgorganizer.city.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "cities",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_cities_name_region_country",
            columnNames = {"name", "region", "country"}
        )
    }
)
public class City {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "region", length = 150)
    private String region;

    @Column(name = "country", nullable = false, length = 100)
    private String country;

    protected City() {
    }

    public static City create(
            String name,
            String region,
            String country
    ) {
        City city = new City();
        city.setName(name);
        city.setRegion(region);
        city.setCountry(country);
        return city;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }
}
