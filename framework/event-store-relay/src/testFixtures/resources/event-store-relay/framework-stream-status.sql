-- The framework event listener's stream_status table (event-buffer-liquibase 17.104, changesets 001-017), as
-- every viewstore a WildFly deployment ran against has it; for tests only. stream_error is left out.
CREATE TABLE IF NOT EXISTS stream_status (
    stream_id uuid NOT NULL,
    position bigint NOT NULL,
    source varchar(100) NOT NULL DEFAULT 'unknown',
    component varchar(100) NOT NULL DEFAULT 'EVENT_LISTENER',
    stream_error_id uuid,
    stream_error_position bigint,
    updated_at timestamp with time zone NOT NULL DEFAULT '1970-01-01 00:00:00.000+00',
    latest_known_position bigint NOT NULL DEFAULT 0,
    is_up_to_date boolean NOT NULL DEFAULT false,
    CONSTRAINT stream_status_pkey PRIMARY KEY (stream_id, source, component)
);
