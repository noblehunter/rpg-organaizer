package ru.rpgorganizer.event.controller;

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

import ru.rpgorganizer.event.entity.Event;
import ru.rpgorganizer.event.enums.EventStatus;
import ru.rpgorganizer.event.repository.EventRepository;
import ru.rpgorganizer.user.repository.UserRepository;

import java.util.Base64;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class EventControllerIntegrationTest {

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

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    private TestUser createTestUser() {
        String suffix = UUID.randomUUID().toString().replace("-", "");

        return new TestUser(
                "event_it_" + suffix + "@example.com",
                "event_it_" + suffix,
                "TestPassword123!"
        );
    }

    private AuthenticatedUser createAuthenticatedUser() throws Exception {
        TestUser user = createTestUser();

        String registrationRequest = objectMapper.writeValueAsString(
                new RegisterRequestBody(
                        user.email(),
                        user.username(),
                        user.password(),
                        "Event",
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

        String token = objectMapper.readTree(response)
                .get("token")
                .asText();

        Long userId = userRepository.findByEmail(user.email())
                .orElseThrow()
                .getId();

        return new AuthenticatedUser(token, userId);
    }

    private long createCity(String token) throws Exception {
        String request = objectMapper.writeValueAsString(
                new CreateCityRequestBody(
                        "Event City " + UUID.randomUUID(),
                        "Test Region",
                        "Test Country"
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

        return objectMapper.readTree(response)
                .get("id")
                .asLong();
    }

    private String createEventRequest(
            String title,
            long gameMasterId,
            long cityId
    ) throws Exception {
        return createEventRequest(
                title,
                gameMasterId,
                cityId,
                "PUBLIC"
        );
    }

    private String createEventRequest(
            String title,
            long gameMasterId,
            long cityId,
            String visibility
    ) throws Exception {
        return objectMapper.writeValueAsString(
                new CreateEventRequestBody(
                        title,
                        "Integration test event",
                        gameMasterId,
                        cityId,
                        null,
                        "ONLINE",
                        null,
                        "https://example.com/session",
                        visibility,
                        "AUTO",
                        180,
                        2,
                        5,
                        null,
                        null,
                        "Europe/Moscow"
                )
        );
    }

    private long createEvent(
            String token,
            String title,
            long gameMasterId,
            long cityId,
            String visibility
    ) throws Exception {
        String response = mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createEventRequest(
                                title,
                                gameMasterId,
                                cityId,
                                visibility
                        )))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response)
                .get("id")
                .asLong();
    }

    private void setEventStatus(long eventId, EventStatus status) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow();

        event.setStatus(status);

        eventRepository.save(event);
    }

    @Test
    void createEventShouldReturnCreatedEvent() throws Exception {
        AuthenticatedUser user = createAuthenticatedUser();
        long cityId = createCity(user.token());

        String title = "Test Event " + UUID.randomUUID();

        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + user.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createEventRequest(
                                title,
                                user.userId(),
                                cityId
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.organizerId").value(user.userId()))
                .andExpect(jsonPath("$.gameMasterId").value(user.userId()))
                .andExpect(jsonPath("$.cityId").value(cityId))
                .andExpect(jsonPath("$.format").value("ONLINE"))
                .andExpect(jsonPath("$.visibility").value("PUBLIC"))
                .andExpect(jsonPath("$.approvalMode").value("AUTO"))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void getEventByIdShouldReturnEvent() throws Exception {
        AuthenticatedUser user = createAuthenticatedUser();
        long cityId = createCity(user.token());

        String title = "Get Event " + UUID.randomUUID();

        long eventId = createEvent(
                user.token(),
                title,
                user.userId(),
                cityId,
                "PUBLIC"
        );

        mockMvc.perform(get("/api/events/{id}", eventId)
                        .header("Authorization", "Bearer " + user.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(eventId))
                .andExpect(jsonPath("$.title").value(title));
    }

    @Test
    void getPrivateEventShouldAllowOrganizer() throws Exception {
        AuthenticatedUser organizer = createAuthenticatedUser();
        long cityId = createCity(organizer.token());

        long eventId = createEvent(
                organizer.token(),
                "Private Event " + UUID.randomUUID(),
                organizer.userId(),
                cityId,
                "PRIVATE"
        );

        mockMvc.perform(get("/api/events/{id}", eventId)
                        .header(
                                "Authorization",
                                "Bearer " + organizer.token()
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visibility").value("PRIVATE"));
    }

    @Test
    void getPrivateEventShouldAllowGameMaster() throws Exception {
        AuthenticatedUser organizer = createAuthenticatedUser();
        AuthenticatedUser gameMaster = createAuthenticatedUser();

        long cityId = createCity(organizer.token());

        long eventId = createEvent(
                organizer.token(),
                "Private Event " + UUID.randomUUID(),
                gameMaster.userId(),
                cityId,
                "PRIVATE"
        );

        mockMvc.perform(get("/api/events/{id}", eventId)
                        .header(
                                "Authorization",
                                "Bearer " + gameMaster.token()
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visibility").value("PRIVATE"));
    }

    @Test
    void getPrivateEventShouldDenyOtherUser() throws Exception {
        AuthenticatedUser organizer = createAuthenticatedUser();
        AuthenticatedUser otherUser = createAuthenticatedUser();

        long cityId = createCity(organizer.token());

        long eventId = createEvent(
                organizer.token(),
                "Private Event " + UUID.randomUUID(),
                organizer.userId(),
                cityId,
                "PRIVATE"
        );

        mockMvc.perform(get("/api/events/{id}", eventId)
                        .header(
                                "Authorization",
                                "Bearer " + otherUser.token()
                        ))
                .andExpect(status().isForbidden());
    }

    @Test
    void getMyEventsShouldReturnOrganizerEvents() throws Exception {
        AuthenticatedUser user = createAuthenticatedUser();
        long cityId = createCity(user.token());

        String title = "My Event " + UUID.randomUUID();

        createEvent(
                user.token(),
                title,
                user.userId(),
                cityId,
                "PUBLIC"
        );

        mockMvc.perform(get("/api/events/my")
                        .header("Authorization", "Bearer " + user.token()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].title").value(title));
    }

    @Test
    void getEventsByCityShouldShowOnlyPublicEvents() throws Exception {
        AuthenticatedUser organizer = createAuthenticatedUser();
        AuthenticatedUser otherUser = createAuthenticatedUser();

        long cityId = createCity(organizer.token());

        String publicTitle = "Public Event " + UUID.randomUUID();
        String privateTitle = "Private Event " + UUID.randomUUID();

        long publicEventId = createEvent(
                organizer.token(),
                publicTitle,
                organizer.userId(),
                cityId,
                "PUBLIC"
        );

        long privateEventId = createEvent(
                organizer.token(),
                privateTitle,
                organizer.userId(),
                cityId,
                "PRIVATE"
        );

        setEventStatus(publicEventId, EventStatus.RECRUITING);
        setEventStatus(privateEventId, EventStatus.RECRUITING);

        mockMvc.perform(get("/api/events/city/{cityId}", cityId)
                        .header(
                                "Authorization",
                                "Bearer " + otherUser.token()
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value(publicTitle))
                .andExpect(jsonPath("$[0].visibility").value("PUBLIC"));
    }

    @Test
    void getEventByIdShouldReturnNotFoundForUnknownId() throws Exception {
        AuthenticatedUser user = createAuthenticatedUser();

        mockMvc.perform(get("/api/events/{id}", Long.MAX_VALUE)
                        .header("Authorization", "Bearer " + user.token()))
                .andExpect(status().isNotFound());
    }

    @Test
    void createEventShouldRejectBlankTitle() throws Exception {
        AuthenticatedUser user = createAuthenticatedUser();
        long cityId = createCity(user.token());

        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + user.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createEventRequest(
                                "   ",
                                user.userId(),
                                cityId
                        )))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unauthenticatedUserShouldNotAccessEvents() throws Exception {
        mockMvc.perform(get("/api/events/my"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/events/city/{cityId}", 1L))
                .andExpect(status().isUnauthorized());
    }

    private record TestUser(
            String email,
            String username,
            String password
    ) {}

    private record AuthenticatedUser(
            String token,
            Long userId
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

    private record CreateEventRequestBody(
            String title,
            String description,
            Long gameMasterId,
            Long cityId,
            Long gameSystemId,
            String format,
            Long locationId,
            String meetingUrl,
            String visibility,
            String approvalMode,
            Integer durationMinutes,
            Integer minPlayers,
            Integer maxPlayers,
            String searchStart,
            String searchEnd,
            String timezone
    ) {}
}
