package ru.rpgorganizer.location.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "locations",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_locations_id_city",
            columnNames = {"id", "city_id"}
        )
    }
)
public class Location {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "city_id", nullable = false)
    private Long cityId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "address", nullable = false, length = 255)
    private String address;

    @Column(name = "description")
    private String description;

    @Column(name = "created_by")
    private Long createdBy;

    protected Location() {
    }

    public static Location create(
            Long cityId,
            String name,
            String address,
            String description,
            Long createdBy
    ) {
        Location location = new Location();
        location.setCityId(cityId);
        location.setName(name);
        location.setAddress(address);
        location.setDescription(description);
        location.setCreatedBy(createdBy);
        return location;
    }

    public Long getId() {
        return id;
    }

    public Long getCityId() {
        return cityId;
    }

    public void setCityId(Long cityId) {
        this.cityId = cityId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }
}