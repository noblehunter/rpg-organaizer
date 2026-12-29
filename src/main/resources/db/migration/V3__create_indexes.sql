-- Flyway: V3__create_indexes.sql
-- Индексы для типовых запросов MVP.

-- Географический поиск и справочники.
CREATE INDEX idx_users_city
    ON users (city_id);

CREATE INDEX idx_locations_city
    ON locations (city_id);

-- Поиск мероприятий по городу, состоянию и видимости.
CREATE INDEX idx_events_city_status_visibility
    ON events (city_id, status, visibility);

CREATE INDEX idx_events_organizer
    ON events (organizer_id);

CREATE INDEX idx_events_game_master
    ON events (game_master_id);

CREATE INDEX idx_events_game_system
    ON events (game_system_id);

-- Участники: выборка по мероприятию и по пользователю.
CREATE INDEX idx_event_participants_event_status
    ON event_participants (event_id, status);

CREATE INDEX idx_event_participants_user_status
    ON event_participants (user_id, status);

-- Расписания.
CREATE INDEX idx_weekly_intervals_schedule_day
    ON weekly_availability_intervals (schedule_id, day_of_week);

CREATE INDEX idx_schedule_exceptions_schedule_start
    ON schedule_exceptions (schedule_id, start_at);

-- История расчётов и полученные варианты.
CREATE INDEX idx_scheduling_runs_event_created
    ON scheduling_runs (event_id, created_at DESC);

CREATE INDEX idx_event_time_options_run_status
    ON event_time_options (scheduling_run_id, status);

-- Только один вариант может быть выбран в рамках одного запуска подбора.
CREATE UNIQUE INDEX uq_event_time_options_one_selected_per_run
    ON event_time_options (scheduling_run_id)
    WHERE status = 'SELECTED';

-- Приглашения и уведомления.
CREATE INDEX idx_event_invitations_event_status
    ON event_invitations (event_id, status);

CREATE INDEX idx_event_invitations_invited_user
    ON event_invitations (invited_user_id)
    WHERE invited_user_id IS NOT NULL;

CREATE INDEX idx_notifications_user_read_created
    ON notifications (user_id, is_read, created_at DESC);
