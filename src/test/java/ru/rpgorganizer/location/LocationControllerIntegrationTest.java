package ru.rpgorganizer.location;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Base64;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class LocationControllerIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add(
                "app.jwt.secret",
                () -> Base64.getEncoder().encodeToString(new byte[64])
        );

        registry.add("app.jwt.expiration-ms", () -> "900000");

        registry.add(
                "SPRING_DATASOURCE_PASSWORD",
                () -> "test-only-placeholder"
        );
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private TestUser createTestUser() {
        String suffix = UUID.randomUUID().toString().replace("-", "");

        return new TestUser(
                "location_it_" + suffix + "@example.com",
                "location_it_" + suffix,
                "TestPassword123!"
        );
    }

    private String createAuthenticatedUserToken() throws Exception {
        TestUser user = createTestUser();

        String registrationRequest = objectMapper.writeValueAsString(
                new RegisterRequestBody(
                        user.email(),
                        user.username(),
                        user.password(),
                        "Location",
                        "Tester"
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationRequest))
                .andExpect(status().isCreated());

        String loginRequest = objectMapper.writeValueAsString(
                new LoginRequestBody(
                        user.email(),
                        user.password()
                )
        );

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode json = objectMapper.readTree(response);

        return json.get("token").asText();
    }

    private long createCity(String token) throws Exception {
        String name = "LocationCity_" + UUID.randomUUID();

        String request = objectMapper.writeValueAsString(
                new CreateCityRequestBody(
                        name,
                        "Location Region",
                        "Location Country"
                )
        );

        String response = mockMvc.perform(post("/api/cities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).get("id").asLong();
    }

    private String createLocationRequest(
            long cityId,
            String name,
            String address,
            String description
    ) throws Exception {
        return objectMapper.writeValueAsString(
                new CreateLocationRequestBody(
                        cityId,
                        name,
                        address,
                        description
                )
        );
    }

    private long createLocation(
            String token,
            long cityId,
            String name,
            String address
    ) throws Exception {
        String response = mockMvc.perform(post("/api/locations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createLocationRequest(
                                cityId,
                                name,
                                address,
                                "Test description"
                        )))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).get("id").asLong();
    }

    @Test
    void createLocationShouldReturnCreatedLocation() throws Exception {
        String token = createAuthenticatedUserToken();
        long cityId = createCity(token);

        String name = "Location_" + UUID.randomUUID();

        mockMvc.perform(post("/api/locations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createLocationRequest(
                                cityId,
                                name,
                                "Test Street, 10",
                                "Test description"
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.cityId").value(cityId))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.address").value("Test Street, 10"))
                .andExpect(jsonPath("$.description").value("Test description"))
                .andExpect(jsonPath("$.createdBy").isNumber());
    }

    @Test
    void getAllLocationsShouldReturnLocationList() throws Exception {
        String token = createAuthenticatedUserToken();
        long cityId = createCity(token);

        createLocation(token, cityId, "All_" + UUID.randomUUID(), "Street 1");

        mockMvc.perform(get("/api/locations")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void getLocationByIdShouldReturnLocation() throws Exception {
        String token = createAuthenticatedUserToken();
        long cityId = createCity(token);

        String name = "Get_" + UUID.randomUUID();

        long locationId = createLocation(
                token,
                cityId,
                name,
                "Get Street, 15"
        );

        mockMvc.perform(get("/api/locations/{id}", locationId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(locationId))
                .andExpect(jsonPath("$.cityId").value(cityId))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.address").value("Get Street, 15"));
    }

    @Test
    void getLocationsByCityShouldReturnMatchingLocations() throws Exception {
        String token = createAuthenticatedUserToken();
        long cityId = createCity(token);

        String name = "ByCity_" + UUID.randomUUID();

        createLocation(token, cityId, name, "City Street, 20");

        mockMvc.perform(get("/api/locations/by-city/{cityId}", cityId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].cityId").value(cityId))
                .andExpect(jsonPath("$[0].name").value(name));
    }

    @Test
    void searchLocationsShouldReturnMatchingLocation() throws Exception {
        String token = createAuthenticatedUserToken();
        long cityId = createCity(token);

        String name = "Search_" + UUID.randomUUID();

        createLocation(token, cityId, name, "Search Street, 25");

        mockMvc.perform(get("/api/locations/search")
                        .header("Authorization", "Bearer " + token)
                        .param("cityId", String.valueOf(cityId))
                        .param("name", name))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cityId").value(cityId))
                .andExpect(jsonPath("$[0].name").value(name))
                .andExpect(jsonPath("$[0].address").value("Search Street, 25"));
    }

    @Test
    void createLocationShouldRejectBlankName() throws Exception {
        String token = createAuthenticatedUserToken();
        long cityId = createCity(token);

        mockMvc.perform(post("/api/locations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createLocationRequest(
                                cityId,
                                "   ",
                                "Test Street, 10",
                                null
                        )))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createLocationShouldRejectBlankAddress() throws Exception {
        String token = createAuthenticatedUserToken();
        long cityId = createCity(token);

        mockMvc.perform(post("/api/locations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createLocationRequest(
                                cityId,
                                "Valid name",
                                "   ",
                                null
                        )))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createLocationShouldRejectNonexistentCity() throws Exception {
        String token = createAuthenticatedUserToken();

        mockMvc.perform(post("/api/locations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createLocationRequest(
                                Long.MAX_VALUE,
                                "Valid name",
                                "Valid address",
                                null
                        )))
                .andExpect(status().isNotFound());
    }

    @Test
    void createLocationShouldRejectDuplicate() throws Exception {
        String token = createAuthenticatedUserToken();
        long cityId = createCity(token);

        String name = "Duplicate_" + UUID.randomUUID();
        String address = "Duplicate Street, 30";

        createLocation(token, cityId, name, address);

        mockMvc.perform(post("/api/locations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createLocationRequest(
                                cityId,
                                name,
                                address,
                                null
                        )))
                .andExpect(status().isConflict());
    }

    @Test
    void unauthenticatedUserShouldNotAccessLocations() throws Exception {
        mockMvc.perform(get("/api/locations"))
                .andExpect(status().isUnauthorized());
    }

    private record TestUser(
            String email,
            String username,
            String password
    ) {}

    private record RegisterRequestBody(
            String email,
            String username,
            String password,
            String firstName,
            String lastName
    ) {}

    private record LoginRequestBody(
            String email,
            String password
    ) {}

    private record CreateCityRequestBody(
            String name,
            String region,
            String country
    ) {}

    private record CreateLocationRequestBody(
            long cityId,
            String name,
            String address,
            String description
    ) {}
}