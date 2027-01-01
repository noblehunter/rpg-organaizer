package ru.rpgorganizer.city;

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
class CityControllerIntegrationTest {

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
                "city_it_" + suffix + "@example.com",
                "city_it_" + suffix,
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
                        "City",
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

    private String createCityRequest(
            String name,
            String region,
            String country
    ) throws Exception {
        return objectMapper.writeValueAsString(
                new CreateCityRequestBody(name, region, country)
        );
    }

    private long createCity(
            String token,
            String name,
            String region,
            String country
    ) throws Exception {
        String response = mockMvc.perform(post("/api/cities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createCityRequest(name, region, country)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).get("id").asLong();
    }

    @Test
    void createCityShouldReturnCreatedCity() throws Exception {
        String token = createAuthenticatedUserToken();
        String name = "City_" + UUID.randomUUID();

        mockMvc.perform(post("/api/cities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createCityRequest(
                                name,
                                "Test Region",
                                "Test Country"
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.region").value("Test Region"))
                .andExpect(jsonPath("$.country").value("Test Country"));
    }

    @Test
    void getAllCitiesShouldReturnCityList() throws Exception {
        String token = createAuthenticatedUserToken();

        mockMvc.perform(get("/api/cities")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void searchCitiesShouldReturnMatchingCity() throws Exception {
        String token = createAuthenticatedUserToken();
        String name = "Search_" + UUID.randomUUID();

        createCity(token, name, "Search Region", "Search Country");

        mockMvc.perform(get("/api/cities/search")
                        .header("Authorization", "Bearer " + token)
                        .param("name", name))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value(name))
                .andExpect(jsonPath("$[0].region").value("Search Region"))
                .andExpect(jsonPath("$[0].country").value("Search Country"));
    }

    @Test
    void getCityByIdShouldReturnCity() throws Exception {
        String token = createAuthenticatedUserToken();
        String name = "Get_" + UUID.randomUUID();

        long cityId = createCity(
                token,
                name,
                "Get Region",
                "Get Country"
        );

        mockMvc.perform(get("/api/cities/{id}", cityId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cityId))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.region").value("Get Region"))
                .andExpect(jsonPath("$.country").value("Get Country"));
    }

    @Test
    void createCityShouldRejectBlankName() throws Exception {
        String token = createAuthenticatedUserToken();

        mockMvc.perform(post("/api/cities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createCityRequest(
                                "   ",
                                "Test Region",
                                "Test Country"
                        )))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createCityShouldRejectBlankCountry() throws Exception {
        String token = createAuthenticatedUserToken();

        mockMvc.perform(post("/api/cities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createCityRequest(
                                "Test City",
                                "Test Region",
                                "   "
                        )))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createCityShouldRejectDuplicate() throws Exception {
        String token = createAuthenticatedUserToken();

        String name = "Duplicate_" + UUID.randomUUID();

        createCity(token, name, "Duplicate Region", "Duplicate Country");

        mockMvc.perform(post("/api/cities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createCityRequest(
                                name,
                                "Duplicate Region",
                                "Duplicate Country"
                        )))
                .andExpect(status().isConflict());
    }

    @Test
    void unauthenticatedUserShouldNotAccessCities() throws Exception {
        mockMvc.perform(get("/api/cities"))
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
}