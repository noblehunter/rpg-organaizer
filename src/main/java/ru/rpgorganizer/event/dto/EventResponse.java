package ru.rpgorganizer.event.dto;

import ru.rpgorganizer.event.entity.Event;
import ru.rpgorganizer.event.enums.EventApprovalMode;
import ru.rpgorganizer.event.enums.EventFormat;
import ru.rpgorganizer.event.enums.EventStatus;
import ru.rpgorganizer.event.enums.EventVisibility;

import java.time.OffsetDateTime;

public record EventResponse(
        Long id,
        String title,
        String description,
        Long organizerId,
        Long gameMasterId,
        Long cityId,
        Long gameSystemId,
        EventFormat format,
        Long locationId,
        String meetingUrl,
        EventVisibility visibility,
        EventApprovalMode approvalMode,
        Integer durationMinutes,
        Integer minPlayers,
        Integer maxPlayers,
        OffsetDateTime searchStart,
        OffsetDateTime searchEnd,
        OffsetDateTime scheduledStartAt,
        OffsetDateTime scheduledEndAt,
        String timezone,
        EventStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    public static EventResponse from(Event event) {
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getOrganizerId(),
                event.getGameMasterId(),
                event.getCityId(),
                event.getGameSystemId(),
                event.getFormat(),
                event.getLocationId(),
                event.getMeetingUrl(),
                event.getVisibility(),
                event.getApprovalMode(),
                event.getDurationMinutes(),
                event.getMinPlayers(),
                event.getMaxPlayers(),
                event.getSearchStart(),
                event.getSearchEnd(),
                event.getScheduledStartAt(),
                event.getScheduledEndAt(),
                event.getTimezone(),
                event.getStatus(),
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }
}

