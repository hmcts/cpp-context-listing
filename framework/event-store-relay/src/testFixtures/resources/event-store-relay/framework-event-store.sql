-- The framework's event-store tables as 17.104 leaves them (checked on STE 07, 2026-11-30): the final state of
-- the event-repository-liquibase changesets, for tests only. Production uses the real database.
CREATE SEQUENCE IF NOT EXISTS event_sequence_seq;
CREATE SEQUENCE IF NOT EXISTS event_stream_seq;

CREATE TABLE IF NOT EXISTS event_log (
    id uuid PRIMARY KEY,
    stream_id uuid,
    position_in_stream bigint,
    name text,
    payload text,
    metadata text,
    date_created timestamp with time zone,
    event_number bigint DEFAULT nextval('event_sequence_seq'),
    previous_event_number bigint,
    is_published boolean DEFAULT true,
    event_status varchar DEFAULT 'HEALTHY',
    CONSTRAINT stream_id_sequence_id UNIQUE (stream_id, position_in_stream)
);
ALTER TABLE event_log ALTER COLUMN event_number DROP NOT NULL;
CREATE INDEX IF NOT EXISTS event_log_event_number_idx ON event_log (event_number);

CREATE TABLE IF NOT EXISTS event_stream (
    stream_id uuid PRIMARY KEY,
    position_in_stream bigint DEFAULT nextval('event_stream_seq') UNIQUE,
    active boolean DEFAULT true,
    date_created timestamp with time zone
);

CREATE TABLE IF NOT EXISTS publish_queue (
    event_log_id uuid PRIMARY KEY,
    date_queued timestamp with time zone
);

CREATE TABLE IF NOT EXISTS pre_publish_queue (
    event_log_id uuid PRIMARY KEY,
    date_queued timestamp with time zone
);

CREATE TABLE IF NOT EXISTS published_event (
    id uuid PRIMARY KEY,
    stream_id uuid,
    position_in_stream bigint,
    name text,
    payload text,
    metadata text,
    date_created timestamp with time zone,
    event_number bigint,
    previous_event_number bigint
);

CREATE OR REPLACE FUNCTION update_publish_queue() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF (TG_OP = 'INSERT') THEN
    INSERT INTO publish_queue(event_log_id, date_queued) VALUES (NEW.id, timezone('UTC', now()));
  END IF;
  RETURN NULL;
END;
$$;
