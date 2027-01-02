package ru.rpgorganizer.event.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.rpgorganizer.event.enums.EventApprovalMode;
import ru.rpgorganizer.event.enums.EventFormat;
import ru.rpgorganizer.event.enums.EventVisibility;

import java.time.OffsetDateTime;

public record CreateEventRequest(

        @NotBlank(message = "Название мероприятия обязательно")
        @Size(max = 200, message = "Название не должно превышать 200 символов")
        String title,

        String description,

        @NotNull(message = "Необходимо указать мастера")
        Long gameMasterId,

        @NotNull(message = "Необходимо указать город")
        Long cityId,

        Long gameSystemId,

        @NotNull(message = "Необходимо указать формат мероприятия")
        EventFormat format,

        Long locationId,

        String meetingUrl,

        @NotNull(message = "Необходимо указать видимость мероприятия")
        EventVisibility visibility,

        @NotNull(message = "Необходимо указать режим подтверждения заявок")
        EventApprovalMode approvalMode,

        @NotNull(message = "Продолжительность обязательна")
        @Min(value = 1, message = "Продолжительность должна быть положительной")
        @Max(value = 1440, message = "Продолжительность не должна превышать 1440 минут")
        Integer durationMinutes,

        @NotNull(message = "Минимальное количество игроков обязательно")
        @Min(value = 1, message = "Минимум должен быть не менее 1 игрока")
        Integer minPlayers,

        @NotNull(message = "Максимальное количество игроков обязательно")
        @Min(value = 1, message = "Максимум должен быть не менее 1 игрока")
        Integer maxPlayers,

        OffsetDateTime searchStart,

        OffsetDateTime searchEnd,

        @NotBlank(message = "Необходимо указать часовой пояс")
        @Size(max = 64, message = "Название часового пояса слишком длинное")
        String timezone

) {
}