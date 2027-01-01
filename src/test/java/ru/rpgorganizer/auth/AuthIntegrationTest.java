package ru.rpgorganizer.auth;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AuthIntegrationTest {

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

        // Резервное значение для placeholder в application.yml.
        // Подключение к БД обеспечивает ServiceConnection.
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
                "it_" + suffix + "@example.com",
                "it_" + suffix,
                "TestPassword123!"
        );
    }

    private void registerUser(TestUser user) throws Exception {
        String request = objectMapper.writeValueAsString(
                new RegisterRequestBody(
                        user.email(),
                        user.username(),
                        user.password(),
                        "Integration",
                        "Tester"
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());
    }

    private String loginUser(TestUser user) throws Exception {
        String request = objectMapper.writeValueAsString(
                new LoginRequestBody(
                        user.email(),
                        user.password()
                )
        );

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900000))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        return json.get("token").asText();
    }

    private String createAuthenticatedUserToken() throws Exception {
        TestUser user = createTestUser();
        registerUser(user);
        return loginUser(user);
    }

    @Test
    void registrationShouldReturnCreatedUser() throws Exception {
        TestUser user = createTestUser();

        String request = objectMapper.writeValueAsString(
                new RegisterRequestBody(
                        user.email(),
                        user.username(),
                        user.password(),
                        "Integration",
                        "Tester"
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value(user.email()))
                .andExpect(jsonPath("$.username").value(user.username()))
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    void loginShouldReturnJwtToken() throws Exception {
        TestUser user = createTestUser();
        registerUser(user);

        loginUser(user);
    }

    @Test
    void authenticatedUserShouldAccessCurrentUserEndpoint()
            throws Exception {

        TestUser user = createTestUser();
        registerUser(user);

        String token = loginUser(user);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(user.email()))
                .andExpect(jsonPath("$.username").value(user.username()));
    }

    @Test
    void authenticatedUserShouldUpdateOwnProfile() throws Exception {
        TestUser user = createTestUser();
        registerUser(user);

        String token = loginUser(user);

        String request = """
                {
                    "firstName": "Updated",
                    "lastName": "Player",
                    "avatarUrl": "https://example.com/avatar.png",
                    "timezone": "Europe/Moscow"
                }
                """;

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(user.email()))
                .andExpect(jsonPath("$.username").value(user.username()))
                .andExpect(jsonPath("$.firstName").value("Updated"))
                .andExpect(jsonPath("$.lastName").value("Player"))
                .andExpect(jsonPath("$.avatarUrl")
                        .value("https://example.com/avatar.png"))
                .andExpect(jsonPath("$.timezone").value("Europe/Moscow"));

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Updated"))
                .andExpect(jsonPath("$.lastName").value("Player"))
                .andExpect(jsonPath("$.avatarUrl")
                        .value("https://example.com/avatar.png"));
    }

    @Test
    void profileUpdateShouldRejectInvalidAvatarUrl() throws Exception {
        String token = createAuthenticatedUserToken();

        String request = objectMapper.writeValueAsString(
                new UpdateProfileRequestBody(
                        "Test",
                        "User",
                        "javascript:alert(1)",
                        "Europe/Moscow"
                )
        );

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void profileUpdateShouldRejectBlankTimezone() throws Exception {
        String token = createAuthenticatedUserToken();

        String request = objectMapper.writeValueAsString(
                new UpdateProfileRequestBody(
                        "Test",
                        "User",
                        null,
                        "   "
                )
        );

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

        @Test
    void profileUpdateShouldRejectInvalidTimezone() throws Exception {
        String token = createAuthenticatedUserToken();

        String request = objectMapper.writeValueAsString(
                new UpdateProfileRequestBody(
                        "Test",
                        "User",
                        null,
                        "Invalid/Timezone"
                )
        );

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

        @Test
        void profileUpdateShouldAcceptUtcTimezone() throws Exception {
        String token = createAuthenticatedUserToken();

        UpdateProfileRequestBody request = new UpdateProfileRequestBody(
                "Test",
                "Player",
                null,
                "UTC"
        );

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timezone").value("UTC"));
        }

        @Test
        void profileUpdateShouldAcceptEuropeBerlinTimezone() throws Exception {
        String token = createAuthenticatedUserToken();

        UpdateProfileRequestBody request = new UpdateProfileRequestBody(
                "Test",
                "Player",
                null,
                "Europe/Berlin"
        );

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timezone").value("Europe/Berlin"));
        }


    @Test
    void profileUpdateShouldRejectTooLongFirstName() throws Exception {
        String token = createAuthenticatedUserToken();

        String request = objectMapper.writeValueAsString(
                new UpdateProfileRequestBody(
                        "A".repeat(101),
                        "User",
                        null,
                        "Europe/Moscow"
                )
        );

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void profileUpdateShouldRejectTooLongLastName() throws Exception {
        String token = createAuthenticatedUserToken();

        String request = objectMapper.writeValueAsString(
                new UpdateProfileRequestBody(
                        "Test",
                        "B".repeat(101),
                        null,
                        "Europe/Moscow"
                )
        );

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void profileUpdateShouldRejectTooLongAvatarUrl() throws Exception {
        String token = createAuthenticatedUserToken();

        String request = objectMapper.writeValueAsString(
                new UpdateProfileRequestBody(
                        "Test",
                        "User",
                        "https://" + "a".repeat(2048),
                        "Europe/Moscow"
                )
        );

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void profileUpdateShouldRejectTooLongTimezone() throws Exception {
        String token = createAuthenticatedUserToken();

        String request = objectMapper.writeValueAsString(
                new UpdateProfileRequestBody(
                        "Test",
                        "User",
                        null,
                        "A".repeat(65)
                )
        );

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unauthenticatedUserShouldNotAccessCurrentUserEndpoint()
            throws Exception {

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidJwtShouldBeRejected() throws Exception {

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationShouldRejectInvalidEmail() throws Exception {

        String request = """
                {
                    "email": "invalid-email",
                    "username": "valid_user",
                    "password": "TestPassword123!",
                    "firstName": "Test",
                    "lastName": "User"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationShouldRejectDuplicateEmail() throws Exception {
        TestUser user = createTestUser();
        registerUser(user);

        String request = objectMapper.writeValueAsString(
                new RegisterRequestBody(
                        user.email(),
                        "another_" + user.username(),
                        user.password(),
                        "Another",
                        "User"
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict());
    }

    @Test
    void loginShouldRejectIncorrectPassword() throws Exception {
        TestUser user = createTestUser();
        registerUser(user);

        String request = objectMapper.writeValueAsString(
                new LoginRequestBody(
                        user.email(),
                        "WrongPassword123!"
                )
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginShouldRejectUnknownEmail() throws Exception {

        String request = objectMapper.writeValueAsString(
                new LoginRequestBody(
                        "unknown_" + UUID.randomUUID() + "@example.com",
                        "TestPassword123!"
                )
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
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

    private record UpdateProfileRequestBody(
            String firstName,
            String lastName,
            String avatarUrl,
            String timezone
    ) {}
}

