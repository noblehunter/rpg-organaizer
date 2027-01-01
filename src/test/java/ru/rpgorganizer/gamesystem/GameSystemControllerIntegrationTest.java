package ru.rpgorganizer.gamesystem;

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
class GameSystemControllerIntegrationTest {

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
                "game_system_it_" + suffix + "@example.com",
                "game_system_it_" + suffix,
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
                        "Game",
                        "System Tester"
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

    private String createGameSystemRequest(
            String name,
            String description
    ) throws Exception {
        return objectMapper.writeValueAsString(
                new CreateGameSystemRequestBody(name, description)
        );
    }

    private long createGameSystem(
            String token,
            String name,
            String description
    ) throws Exception {
        String response = mockMvc.perform(post("/api/game-systems")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createGameSystemRequest(name, description)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).get("id").asLong();
    }

    @Test
    void createGameSystemShouldReturnCreatedSystem() throws Exception {
        String token = createAuthenticatedUserToken();
        String name = "System_" + UUID.randomUUID();

        mockMvc.perform(post("/api/game-systems")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createGameSystemRequest(
                                name,
                                "Test description"
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.description").value("Test description"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void getAllGameSystemsShouldReturnSystemList() throws Exception {
        String token = createAuthenticatedUserToken();

        createGameSystem(
                token,
                "List_" + UUID.randomUUID(),
                "List test"
        );

        mockMvc.perform(get("/api/game-systems")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void searchGameSystemsShouldReturnMatchingSystem() throws Exception {
        String token = createAuthenticatedUserToken();
        String name = "Search_" + UUID.randomUUID();

        createGameSystem(token, name, "Search description");

        mockMvc.perform(get("/api/game-systems/search")
                        .header("Authorization", "Bearer " + token)
                        .param("name", name))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value(name))
                .andExpect(jsonPath("$[0].description").value("Search description"))
                .andExpect(jsonPath("$[0].active").value(true));
    }

    @Test
    void getGameSystemByIdShouldReturnSystem() throws Exception {
        String token = createAuthenticatedUserToken();
        String name = "Get_" + UUID.randomUUID();

        long systemId = createGameSystem(
                token,
                name,
                "Get description"
        );

        mockMvc.perform(get("/api/game-systems/{id}", systemId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(systemId))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.description").value("Get description"));
    }

    @Test
    void createGameSystemShouldRejectBlankName() throws Exception {
        String token = createAuthenticatedUserToken();

        mockMvc.perform(post("/api/game-systems")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createGameSystemRequest("   ", "Description")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createGameSystemShouldRejectTooLongName() throws Exception {
        String token = createAuthenticatedUserToken();
        String name = "A".repeat(151);

        mockMvc.perform(post("/api/game-systems")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createGameSystemRequest(name, "Description")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createGameSystemShouldRejectDuplicate() throws Exception {
        String token = createAuthenticatedUserToken();
        String name = "Duplicate_" + UUID.randomUUID();

        createGameSystem(token, name, "First description");

        mockMvc.perform(post("/api/game-systems")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createGameSystemRequest(name, "Second description")))
                .andExpect(status().isConflict());
    }

    @Test
    void createGameSystemShouldConvertBlankDescriptionToNull() throws Exception {
        String token = createAuthenticatedUserToken();
        String name = "BlankDescription_" + UUID.randomUUID();

        mockMvc.perform(post("/api/game-systems")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createGameSystemRequest(name, "   ")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.description").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void getGameSystemByIdShouldReturnNotFoundForUnknownId() throws Exception {
        String token = createAuthenticatedUserToken();

        mockMvc.perform(get("/api/game-systems/{id}", Long.MAX_VALUE)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void unauthenticatedUserShouldNotAccessGameSystems() throws Exception {
        mockMvc.perform(get("/api/game-systems"))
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

    private record CreateGameSystemRequestBody(
            String name,
            String description
    ) {}
}