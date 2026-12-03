package uk.gov.hmcts.cp.eventstore.relay;

/**
 * An event with the numbers it has in {@code event_log}. The framework's publisher adds exactly these two to
 * the stored metadata before it sends a message ({@code LinkedJsonEnvelopeCreator}); an {@link EventPublisher}
 * must do the same.
 */
public record RelayedEvent(OutboxEvent event, long eventNumber, long previousEventNumber) {
}
