package ru.rpgorganizer.event.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.rpgorganizer.event.entity.Event;
import ru.rpgorganizer.event.enums.EventStatus;
import ru.rpgorganizer.event.enums.EventVisibility;

import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findAllByOrderByCreatedAtDesc();

    List<Event> findAllByCityIdOrderByCreatedAtDesc(Long cityId);

    List<Event> findAllByOrganizerIdOrderByCreatedAtDesc(Long organizerId);

    List<Event> findAllByGameMasterIdOrderByCreatedAtDesc(Long gameMasterId);

    List<Event> findAllByStatusOrderByCreatedAtDesc(EventStatus status);

    List<Event> findAllByCityIdAndStatusOrderByCreatedAtDesc(
            Long cityId,
            EventStatus status
    );

    List<Event> findAllByCityIdAndVisibilityAndStatusInOrderByCreatedAtDesc(
            Long cityId,
            EventVisibility visibility,
            List<EventStatus> statuses
    );
}