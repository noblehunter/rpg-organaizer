package ru.rpgorganizer.event.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.access.AccessDeniedException;
import ru.rpgorganizer.event.enums.EventVisibility;
import ru.rpgorganizer.event.enums.EventStatus;

import ru.rpgorganizer.city.repository.CityRepository;
import ru.rpgorganizer.common.exception.ResourceNotFoundException;
import ru.rpgorganizer.event.dto.CreateEventRequest;
import ru.rpgorganizer.event.dto.EventResponse;
import ru.rpgorganizer.event.entity.Event;
import ru.rpgorganizer.event.repository.EventRepository;
import ru.rpgorganizer.event.enums.EventFormat;
import ru.rpgorganizer.gamesystem.repository.GameSystemRepository;
import ru.rpgorganizer.location.entity.Location;
import ru.rpgorganizer.location.repository.LocationRepository;
import ru.rpgorganizer.user.repository.UserRepository;

import java.net.URI;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final CityRepository cityRepository;
    private final LocationRepository locationRepository;
    private final GameSystemRepository gameSystemRepository;

    public EventService(
            EventRepository eventRepository,
            UserRepository userRepository,
            CityRepository cityRepository,
            LocationRepository locationRepository,
            GameSystemRepository gameSystemRepository
    ) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.cityRepository = cityRepository;
        this.locationRepository = locationRepository;
        this.gameSystemRepository = gameSystemRepository;
    }

     public EventResponse getEventById(Long id, Long currentUserId) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Мероприятие с ID " + id + " не найдено"
                        )
                );

        validateEventAccess(event, currentUserId);

        return EventResponse.from(event);
    }

    private void validateEventAccess(Event event, Long currentUserId) {
        if (event.getVisibility() == EventVisibility.PRIVATE
                && !event.getOrganizerId().equals(currentUserId)
                && !event.getGameMasterId().equals(currentUserId)) {
            throw new AccessDeniedException(
                    "Недостаточно прав для просмотра мероприятия"
            );
        }
    }

    public List<EventResponse> getEventsByCity(Long cityId) {
    validateCityExists(cityId);

    List<EventStatus> publicStatuses = List.of(
            EventStatus.RECRUITING,
            EventStatus.SCHEDULING,
            EventStatus.SCHEDULE_PROPOSED,
            EventStatus.CONFIRMED
    );

    return eventRepository
            .findAllByCityIdAndVisibilityAndStatusInOrderByCreatedAtDesc(
                    cityId,
                    EventVisibility.PUBLIC,
                    publicStatuses
            )
            .stream()
            .map(EventResponse::from)
            .toList();
    }

    public List<EventResponse> getEventsByOrganizer(Long organizerId) {
        return eventRepository.findAllByOrganizerIdOrderByCreatedAtDesc(organizerId)
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional
    public EventResponse createEvent(
            CreateEventRequest request,
            Long organizerId
    ) {
        validateActiveUser(organizerId, "Организатор");
        validateActiveUser(request.gameMasterId(), "Мастер");
        validateCityExists(request.cityId());
        validateGameSystem(request.gameSystemId());

        String title = normalizeRequired(request.title(), "Название мероприятия");
        String description = normalizeOptional(request.description());
        String timezone = normalizeRequired(request.timezone(), "Часовой пояс");

        validateTimezone(timezone);
        validateDuration(request.durationMinutes());
        validatePlayers(request.minPlayers(), request.maxPlayers());
        validateSearchPeriod(request.searchStart(), request.searchEnd());

        Event event = Event.create();

        event.setTitle(title);
        event.setDescription(description);
        event.setOrganizerId(organizerId);
        event.setGameMasterId(request.gameMasterId());
        event.setCityId(request.cityId());
        event.setGameSystemId(request.gameSystemId());
        event.setFormat(request.format());
        event.setVisibility(request.visibility());
        event.setApprovalMode(request.approvalMode());
        event.setDurationMinutes(request.durationMinutes());
        event.setMinPlayers(request.minPlayers());
        event.setMaxPlayers(request.maxPlayers());
        event.setSearchStart(request.searchStart());
        event.setSearchEnd(request.searchEnd());
        event.setTimezone(timezone);

        validateEventFormat(
                request.format(),
                request.locationId(),
                request.meetingUrl(),
                request.cityId()
        );

        if (request.format() == EventFormat.OFFLINE) {
            event.setLocationId(request.locationId());
            event.setMeetingUrl(null);
        } else {
            event.setLocationId(null);
            event.setMeetingUrl(normalizeRequired(
                    request.meetingUrl(),
                    "Ссылка на онлайн-встречу"
            ));
        }

        Event savedEvent = eventRepository.save(event);

        return EventResponse.from(savedEvent);
    }

    private void validateActiveUser(Long userId, String role) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException(
                    "Необходимо указать корректный идентификатор: " + role
            );
        }

        if (userRepository.findByIdAndActiveTrue(userId).isEmpty()) {
            throw new ResourceNotFoundException(
                    role + " с ID " + userId + " не найден или неактивен"
            );
        }
    }

    private void validateCityExists(Long cityId) {
        if (cityId == null || cityId <= 0) {
            throw new IllegalArgumentException(
                    "Необходимо указать корректный идентификатор города"
            );
        }

        if (!cityRepository.existsById(cityId)) {
            throw new ResourceNotFoundException(
                    "Город с ID " + cityId + " не найден"
            );
        }
    }

    private void validateGameSystem(Long gameSystemId) {
        if (gameSystemId == null) {
            return;
        }

        if (gameSystemId <= 0) {
            throw new IllegalArgumentException(
                    "Необходимо указать корректный идентификатор игровой системы"
            );
        }

        if (gameSystemRepository.findByIdAndActiveTrue(gameSystemId).isEmpty()) {
            throw new ResourceNotFoundException(
                    "Активная игровая система с ID " + gameSystemId + " не найдена"
            );
        }
    }

    private void validateEventFormat(
            EventFormat format,
            Long locationId,
            String meetingUrl,
            Long cityId
    ) {
        if (format == null) {
            throw new IllegalArgumentException(
                    "Необходимо указать формат мероприятия"
            );
        }

        if (format == EventFormat.OFFLINE) {
            if (locationId == null || locationId <= 0) {
                throw new IllegalArgumentException(
                        "Для очного мероприятия необходимо указать место проведения"
                );
            }

            if (meetingUrl != null && !meetingUrl.isBlank()) {
                throw new IllegalArgumentException(
                        "Для очного мероприятия нельзя указывать ссылку на онлайн-встречу"
                );
            }

            Location location = locationRepository.findById(locationId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Место проведения с ID " + locationId + " не найдено"
                            )
                    );

            if (!location.getCityId().equals(cityId)) {
                throw new IllegalArgumentException(
                        "Место проведения должно находиться в выбранном городе"
                );
            }
        }

        if (format == EventFormat.ONLINE) {
            if (locationId != null) {
                throw new IllegalArgumentException(
                        "Для онлайн-мероприятия нельзя указывать физическое место проведения"
                );
            }

            String normalizedUrl = normalizeRequired(
                    meetingUrl,
                    "Ссылка на онлайн-встречу"
            );

            validateMeetingUrl(normalizedUrl);
        }
    }

    private void validateMeetingUrl(String meetingUrl) {
        try {
            URI uri = URI.create(meetingUrl);

            if (!uri.isAbsolute()
                    || uri.getHost() == null
                    || !("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme()))) {
                throw new IllegalArgumentException(
                        "Ссылка на онлайн-встречу должна начинаться с http:// или https://"
                );
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Указана некорректная ссылка на онлайн-встречу"
            );
        }
    }

    private void validateTimezone(String timezone) {
        try {
            ZoneId.of(timezone);
        } catch (DateTimeException exception) {
            throw new IllegalArgumentException(
                    "Указан некорректный часовой пояс: " + timezone
            );
        }
    }

    private void validateDuration(Integer durationMinutes) {
        if (durationMinutes == null
                || durationMinutes <= 0
                || durationMinutes > 1440) {
            throw new IllegalArgumentException(
                    "Продолжительность должна быть от 1 до 1440 минут"
            );
        }
    }

    private void validatePlayers(Integer minPlayers, Integer maxPlayers) {
        if (minPlayers == null || minPlayers <= 0) {
            throw new IllegalArgumentException(
                    "Минимальное количество игроков должно быть больше нуля"
            );
        }

        if (maxPlayers == null || maxPlayers < minPlayers) {
            throw new IllegalArgumentException(
                    "Максимальное количество игроков не может быть меньше минимального"
            );
        }
    }

    private void validateSearchPeriod(
            java.time.OffsetDateTime searchStart,
            java.time.OffsetDateTime searchEnd
    ) {
        if ((searchStart == null) != (searchEnd == null)) {
            throw new IllegalArgumentException(
                    "Необходимо указать обе границы периода поиска"
            );
        }

        if (searchStart != null && !searchStart.isBefore(searchEnd)) {
            throw new IllegalArgumentException(
                    "Начало периода поиска должно быть раньше его окончания"
            );
        }
    }

    private String normalizeRequired(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " обязательно"
            );
        }

        return value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
