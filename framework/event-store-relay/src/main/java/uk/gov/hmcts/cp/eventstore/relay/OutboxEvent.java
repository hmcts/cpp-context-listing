package uk.gov.hmcts.cp.eventstore.relay;

import java.time.Instant;
import java.util.UUID;

/**
 * One event as the framework's {@code event_log} holds it: {@code metadata} and {@code payload} are JSON text,
 * {@code metadata} without event numbers (the framework adds those only when it publishes).
 *
 * @param outboxId {@code event_outbox.id}, or {@code null} for an event read from {@code event_log}
 */
public record OutboxEvent(Long outboxId, UUID eventId, UUID streamId, long positionInStream, String name,
                          String metadata, String payload, Instant createdAt) {

    /** An event about to be written to the outbox (its id is assigned by the database). */
    public static OutboxEvent pending(final UUID eventId, final UUID streamId, final long positionInStream, final String name,
                                      final String metadata, final String payload, final Instant createdAt) {
        return new OutboxEvent(null, eventId, streamId, positionInStream, name, metadata, payload, createdAt);
    }
}
