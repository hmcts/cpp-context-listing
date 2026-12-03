package uk.gov.hmcts.cp.eventstore.relay;

/**
 * Sends one event to the context's private topic (for listing, {@code listing.event}). Called in
 * {@code event_number} order, only after the event's {@code event_log} row is committed, and possibly more than
 * once for the same event after a crash (delivery is at least once, as on WildFly).
 */
@FunctionalInterface
public interface EventPublisher {

    void publish(RelayedEvent event);
}
