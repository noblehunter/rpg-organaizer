-- Flyway: V2__add_constraints.sql
-- Проверки значений, диапазонов, статусов и согласованности полей.

ALTER TABLE cities
    ADD CONSTRAINT ck_cities_name_not_blank CHECK (btrim(name) <> ''),
    ADD CONSTRAINT ck_cities_country_not_blank CHECK (btrim(country) <> '');

ALTER TABLE game_systems
    ADD CONSTRAINT ck_game_systems_name_not_blank CHECK (btrim(name) <> '');

ALTER TABLE users
    ADD CONSTRAINT ck_users_email_not_blank CHECK (btrim(email) <> ''),
    ADD CONSTRAINT ck_users_username_not_blank CHECK (btrim(username) <> ''),
    ADD CONSTRAINT ck_users_timezone_not_blank CHECK (btrim(timezone) <> '');

ALTER TABLE locations
    ADD CONSTRAINT ck_locations_name_not_blank CHECK (btrim(name) <> ''),
    ADD CONSTRAINT ck_locations_address_not_blank CHECK (btrim(address) <> '');

ALTER TABLE events
    ADD CONSTRAINT ck_events_title_not_blank CHECK (btrim(title) <> ''),
    ADD CONSTRAINT ck_events_timezone_not_blank CHECK (btrim(timezone) <> ''),
    ADD CONSTRAINT ck_events_format
        CHECK (event_format IN ('ONLINE', 'OFFLINE')),
    ADD CONSTRAINT ck_events_visibility
        CHECK (visibility IN ('PUBLIC', 'PRIVATE')),
    ADD CONSTRAINT ck_events_approval_mode
        CHECK (approval_mode IN ('AUTO', 'MANUAL')),
    ADD CONSTRAINT ck_events_status
        CHECK (status IN (
            'DRAFT',
            'RECRUITING',
            'SCHEDULING',
            'SCHEDULE_PROPOSED',
            'CONFIRMED',
            'IN_PROGRESS',
            'COMPLETED',
            'CANCELLED'
        )),
    ADD CONSTRAINT ck_events_duration_positive
        CHECK (duration_minutes > 0),
    ADD CONSTRAINT ck_events_players_range
        CHECK (min_players > 0 AND max_players >= min_players),
    ADD CONSTRAINT ck_events_search_period
        CHECK (
            (search_start IS NULL AND search_end IS NULL)
            OR
            (search_start IS NOT NULL AND search_end IS NOT NULL
             AND search_start < search_end)
        ),
    ADD CONSTRAINT ck_events_scheduled_period
        CHECK (
            (scheduled_start_at IS NULL AND scheduled_end_at IS NULL)
            OR
            (scheduled_start_at IS NOT NULL AND scheduled_end_at IS NOT NULL
             AND scheduled_start_at < scheduled_end_at)
        ),
    ADD CONSTRAINT ck_events_format_location
        CHECK (
            (event_format = 'OFFLINE'
                AND location_id IS NOT NULL
                AND meeting_url IS NULL)
            OR
            (event_format = 'ONLINE'
                AND location_id IS NULL
                AND meeting_url IS NOT NULL
                AND btrim(meeting_url) <> '')
        );

ALTER TABLE event_participants
    ADD CONSTRAINT ck_event_participants_status
        CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED'));

ALTER TABLE user_schedules
    ADD CONSTRAINT ck_user_schedules_revision_positive CHECK (revision > 0);

ALTER TABLE weekly_availability_intervals
    ADD CONSTRAINT ck_weekly_intervals_day
        CHECK (day_of_week BETWEEN 1 AND 7),
    ADD CONSTRAINT ck_weekly_intervals_time
        CHECK (start_time < end_time);

ALTER TABLE schedule_exceptions
    ADD CONSTRAINT ck_schedule_exceptions_type
        CHECK (exception_type IN ('BUSY', 'AVAILABLE')),
    ADD CONSTRAINT ck_schedule_exceptions_period
        CHECK (start_at < end_at);

ALTER TABLE scheduling_runs
    ADD CONSTRAINT ck_scheduling_runs_period
        CHECK (search_start < search_end),
    ADD CONSTRAINT ck_scheduling_runs_status
        CHECK (status IN ('RUNNING', 'COMPLETED', 'FAILED', 'SUPERSEDED')),
    ADD CONSTRAINT ck_scheduling_runs_completion
        CHECK (completed_at IS NULL OR completed_at >= created_at);

ALTER TABLE event_time_options
    ADD CONSTRAINT ck_event_time_options_period
        CHECK (start_at < end_at),
    ADD CONSTRAINT ck_event_time_options_counts
        CHECK (
            available_players >= 0
            AND total_confirmed_players >= 0
            AND available_players <= total_confirmed_players
        ),
    ADD CONSTRAINT ck_event_time_options_score
        CHECK (availability_score BETWEEN 0 AND 100),
    ADD CONSTRAINT ck_event_time_options_status
        CHECK (status IN ('PROPOSED', 'SELECTED', 'REJECTED', 'STALE'));

ALTER TABLE event_invitations
    ADD CONSTRAINT ck_event_invitations_type
        CHECK (invitation_type IN ('LINK', 'USER')),
    ADD CONSTRAINT ck_event_invitations_status
        CHECK (status IN ('ACTIVE', 'REVOKED', 'EXPIRED')),
    ADD CONSTRAINT ck_event_invitations_target
        CHECK (
            (invitation_type = 'LINK'
                AND token_hash IS NOT NULL
                AND invited_user_id IS NULL)
            OR
            (invitation_type = 'USER'
                AND invited_user_id IS NOT NULL
                AND token_hash IS NULL)
        ),
    ADD CONSTRAINT ck_event_invitations_max_uses
        CHECK (max_uses IS NULL OR max_uses > 0),
    ADD CONSTRAINT ck_event_invitations_token_not_blank
        CHECK (token_hash IS NULL OR btrim(token_hash) <> '');

ALTER TABLE notifications
    ADD CONSTRAINT ck_notifications_type_not_blank
        CHECK (btrim(notification_type) <> ''),
    ADD CONSTRAINT ck_notifications_title_not_blank
        CHECK (btrim(title) <> '');
