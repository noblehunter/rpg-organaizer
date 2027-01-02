package ru.rpgorganizer.event.service;

import ru.rpgorganizer.city.repository.CityRepository;
import ru.rpgorganizer.common.exception.ResourceNotFoundException;
import ru.rpgorganizer.event.dto.CreateEventRequest;
import ru.rpgorganizer.event.dto.EventResponse;
import ru.rpgorganizer.event.entity.Event;
import ru.rpgorganizer.event.enums.EventApprovalMode;
import ru.rpgorganizer.event.enums.EventFormat;
import ru.rpgorganizer.event.enums.EventStatus;
import ru.rpgorganizer.event.enums.EventVisibility;
import ru.rpgorganizer.event.repository.EventRepository;
import ru.rpgorganizer.gamesystem.repository.GameSystemRepository;
import ru.rpgorganizer.location.entity.Location;
import ru.rpgorganizer.location.repository.LocationRepository;
import ru.rpgorganizer.user.entity.User;
import ru.rpgorganizer.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CityRepository cityRepository;

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private GameSystemRepository gameSystemRepository;

    @InjectMocks
    private EventService eventService;

    private CreateEventRequest createOnlineRequest() {
        return new CreateEventRequest(
                "Тестовая игра",
                "Описание игры",
                2L,
                1L,
                null,
                EventFormat.ONLINE,
                null,
                "https://example.com/meeting",
                EventVisibility.PUBLIC,
                EventApprovalMode.MANUAL,
                180,
                2,
                5,
                OffsetDateTime.parse("2027-02-01T10:00:00+03:00"),
                OffsetDateTime.parse("2027-02-28T22:00:00+03:00"),
                "Europe/Moscow"
        );
    }

    private void mockValidOnlineEventDependencies() {
        when(userRepository.findByIdAndActiveTrue(1L))
                .thenReturn(Optional.of(mock(User.class)));

        when(userRepository.findByIdAndActiveTrue(2L))
                .thenReturn(Optional.of(mock(User.class)));

        when(cityRepository.existsById(1L))
                .thenReturn(true);
    }

    @Test
    void getEventByIdShouldReturnEvent() {
        Event event = Event.create();
        event.setTitle("Тестовая игра");
        event.setOrganizerId(1L);
        event.setGameMasterId(2L);
        event.setVisibility(EventVisibility.PUBLIC);

        when(eventRepository.findById(1L))
                .thenReturn(Optional.of(event));

        EventResponse result = eventService.getEventById(1L, 3L);

        assertEquals("Тестовая игра", result.title());
        verify(eventRepository).findById(1L);
    }

    @Test
    void getEventByIdShouldThrowWhenNotFound() {
        when(eventRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> eventService.getEventById(999L, 1L)
        );
    }

     @Test
    void getPrivateEventShouldAllowOrganizer() {
        Event event = Event.create();
        event.setTitle("Приватная игра");
        event.setOrganizerId(1L);
        event.setGameMasterId(2L);
        event.setVisibility(EventVisibility.PRIVATE);

        when(eventRepository.findById(1L))
                .thenReturn(Optional.of(event));

        EventResponse result = eventService.getEventById(1L, 1L);

        assertEquals("Приватная игра", result.title());
    }

    @Test
    void getPrivateEventShouldAllowGameMaster() {
        Event event = Event.create();
        event.setTitle("Приватная игра");
        event.setOrganizerId(1L);
        event.setGameMasterId(2L);
        event.setVisibility(EventVisibility.PRIVATE);

        when(eventRepository.findById(1L))
                .thenReturn(Optional.of(event));

        EventResponse result = eventService.getEventById(1L, 2L);

        assertEquals("Приватная игра", result.title());
    }

    @Test
    void getPrivateEventShouldDenyOtherUser() {
        Event event = Event.create();
        event.setTitle("Приватная игра");
        event.setOrganizerId(1L);
        event.setGameMasterId(2L);
        event.setVisibility(EventVisibility.PRIVATE);

        when(eventRepository.findById(1L))
                .thenReturn(Optional.of(event));

        assertThrows(
                org.springframework.security.access.AccessDeniedException.class,
                () -> eventService.getEventById(1L, 3L)
        );
    }

        @Test
        void getEventsByCityShouldReturnPublicActiveEvents() {
        Event first = Event.create();
        first.setTitle("Первая игра");

        Event second = Event.create();
        second.setTitle("Вторая игра");

        when(cityRepository.existsById(1L))
                .thenReturn(true);

        when(eventRepository
                .findAllByCityIdAndVisibilityAndStatusInOrderByCreatedAtDesc(
                        eq(1L),
                        eq(EventVisibility.PUBLIC),
                        eq(List.of(
                                EventStatus.RECRUITING,
                                EventStatus.SCHEDULING,
                                EventStatus.SCHEDULE_PROPOSED,
                                EventStatus.CONFIRMED
                        ))
                ))
                .thenReturn(List.of(first, second));

        List<EventResponse> result = eventService.getEventsByCity(1L);

        assertEquals(2, result.size());
        assertEquals("Первая игра", result.get(0).title());
        assertEquals("Вторая игра", result.get(1).title());

        verify(eventRepository)
                .findAllByCityIdAndVisibilityAndStatusInOrderByCreatedAtDesc(
                        eq(1L),
                        eq(EventVisibility.PUBLIC),
                        eq(List.of(
                                EventStatus.RECRUITING,
                                EventStatus.SCHEDULING,
                                EventStatus.SCHEDULE_PROPOSED,
                                EventStatus.CONFIRMED
                        ))
                );

        verify(eventRepository, never())
                .findAllByCityIdOrderByCreatedAtDesc(anyLong());
        }



    @Test
    void getEventsByCityShouldThrowWhenCityNotFound() {
        when(cityRepository.existsById(999L))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> eventService.getEventsByCity(999L)
        );

        verifyNoInteractions(eventRepository);
    }

    @Test
    void getEventsByOrganizerShouldReturnList() {
        Event event = Event.create();
        event.setTitle("Игра организатора");

        when(eventRepository.findAllByOrganizerIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(event));

        List<EventResponse> result =
                eventService.getEventsByOrganizer(1L);

        assertEquals(1, result.size());
        assertEquals("Игра организатора", result.get(0).title());
    }

    @Test
    void createOnlineEventShouldSaveEvent() {
        mockValidOnlineEventDependencies();

        when(eventRepository.save(any(Event.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EventResponse result = eventService.createEvent(
                createOnlineRequest(),
                1L
        );

        assertEquals("Тестовая игра", result.title());
        assertEquals(1L, result.organizerId());
        assertEquals(2L, result.gameMasterId());
        assertEquals(EventFormat.ONLINE, result.format());
        assertEquals(EventStatus.DRAFT, result.status());
        assertNull(result.locationId());
        assertEquals(
                "https://example.com/meeting",
                result.meetingUrl()
        );

        verify(eventRepository).save(any(Event.class));
    }

    @Test
    void createEventShouldRejectInactiveOrganizer() {
        when(userRepository.findByIdAndActiveTrue(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> eventService.createEvent(createOnlineRequest(), 1L)
        );

        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void createEventShouldRejectInactiveGameMaster() {
        when(userRepository.findByIdAndActiveTrue(1L))
                .thenReturn(Optional.of(mock(User.class)));

        when(userRepository.findByIdAndActiveTrue(2L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> eventService.createEvent(createOnlineRequest(), 1L)
        );

        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void createEventShouldRejectMissingCity() {
        when(userRepository.findByIdAndActiveTrue(1L))
                .thenReturn(Optional.of(mock(User.class)));

        when(userRepository.findByIdAndActiveTrue(2L))
                .thenReturn(Optional.of(mock(User.class)));

        when(cityRepository.existsById(1L))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> eventService.createEvent(createOnlineRequest(), 1L)
        );

        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void createEventShouldRejectInvalidPlayersRange() {
        mockValidOnlineEventDependencies();

        CreateEventRequest request = new CreateEventRequest(
                "Тестовая игра",
                null,
                2L,
                1L,
                null,
                EventFormat.ONLINE,
                null,
                "https://example.com/meeting",
                EventVisibility.PUBLIC,
                EventApprovalMode.AUTO,
                180,
                5,
                2,
                null,
                null,
                "Europe/Moscow"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(request, 1L)
        );

        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void createEventShouldRejectInvalidTimezone() {
        mockValidOnlineEventDependencies();

        CreateEventRequest request = new CreateEventRequest(
                "Тестовая игра",
                null,
                2L,
                1L,
                null,
                EventFormat.ONLINE,
                null,
                "https://example.com/meeting",
                EventVisibility.PUBLIC,
                EventApprovalMode.AUTO,
                180,
                2,
                5,
                null,
                null,
                "Invalid/Timezone"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(request, 1L)
        );

        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void createEventShouldRejectInvalidMeetingUrl() {
        mockValidOnlineEventDependencies();

        CreateEventRequest request = new CreateEventRequest(
                "Тестовая игра",
                null,
                2L,
                1L,
                null,
                EventFormat.ONLINE,
                null,
                "not-a-url",
                EventVisibility.PUBLIC,
                EventApprovalMode.AUTO,
                180,
                2,
                5,
                null,
                null,
                "Europe/Moscow"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(request, 1L)
        );

        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void createEventShouldRejectIncompleteSearchPeriod() {
        mockValidOnlineEventDependencies();

        CreateEventRequest request = new CreateEventRequest(
                "Тестовая игра",
                null,
                2L,
                1L,
                null,
                EventFormat.ONLINE,
                null,
                "https://example.com/meeting",
                EventVisibility.PUBLIC,
                EventApprovalMode.AUTO,
                180,
                2,
                5,
                OffsetDateTime.parse("2027-02-01T10:00:00+03:00"),
                null,
                "Europe/Moscow"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(request, 1L)
        );

        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void createEventShouldRejectInactiveGameSystem() {
        mockValidOnlineEventDependencies();

        CreateEventRequest request = new CreateEventRequest(
                "Тестовая игра",
                null,
                2L,
                1L,
                10L,
                EventFormat.ONLINE,
                null,
                "https://example.com/meeting",
                EventVisibility.PUBLIC,
                EventApprovalMode.AUTO,
                180,
                2,
                5,
                null,
                null,
                "Europe/Moscow"
        );

        when(gameSystemRepository.findByIdAndActiveTrue(10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> eventService.createEvent(request, 1L)
        );

        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void createOfflineEventShouldSaveLocation() {
        mockValidOnlineEventDependencies();

        Location location = mock(Location.class);

        when(locationRepository.findById(5L))
                .thenReturn(Optional.of(location));

        when(location.getCityId()).thenReturn(1L);

        when(eventRepository.save(any(Event.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateEventRequest request = new CreateEventRequest(
                "Очная игра",
                null,
                2L,
                1L,
                null,
                EventFormat.OFFLINE,
                5L,
                null,
                EventVisibility.PUBLIC,
                EventApprovalMode.MANUAL,
                180,
                2,
                5,
                null,
                null,
                "Europe/Moscow"
        );

        EventResponse result = eventService.createEvent(request, 1L);

        assertEquals(EventFormat.OFFLINE, result.format());
        assertEquals(5L, result.locationId());
        assertNull(result.meetingUrl());
    }

    @Test
    void createOfflineEventShouldRejectLocationFromAnotherCity() {
        mockValidOnlineEventDependencies();

        Location location = mock(Location.class);

        when(locationRepository.findById(5L))
                .thenReturn(Optional.of(location));

        when(location.getCityId()).thenReturn(2L);

        CreateEventRequest request = new CreateEventRequest(
                "Очная игра",
                null,
                2L,
                1L,
                null,
                EventFormat.OFFLINE,
                5L,
                null,
                EventVisibility.PUBLIC,
                EventApprovalMode.MANUAL,
                180,
                2,
                5,
                null,
                null,
                "Europe/Moscow"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(request, 1L)
        );

        verify(eventRepository, never()).save(any(Event.class));
    }
}
