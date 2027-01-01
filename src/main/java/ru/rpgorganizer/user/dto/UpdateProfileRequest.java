package ru.rpgorganizer.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.AssertTrue;

import java.time.DateTimeException;
import java.time.ZoneId;

public record UpdateProfileRequest(

        @Size(max = 100, message = "Имя не должно превышать 100 символов")
        String firstName,

        @Size(max = 100, message = "Фамилия не должна превышать 100 символов")
        String lastName,

        @Size(max = 2048, message = "Ссылка на аватар слишком длинная")
        @Pattern(
                regexp = "^(https?://.*)?$",
                message = "Ссылка на аватар должна начинаться с http:// или https://"
        )
        String avatarUrl,

        @NotBlank(message = "Часовой пояс обязателен")
        @Size(max = 64, message = "Название часового пояса слишком длинное")
        String timezone

) {

    @AssertTrue(message = "Указан неизвестный часовой пояс")
    public boolean isTimezoneValid() {
        if (timezone == null || timezone.isBlank()) {
            return true;
        }

        try {
            ZoneId.of(timezone.trim());
            return true;
        } catch (DateTimeException exception) {
            return false;
        }
    }
}
