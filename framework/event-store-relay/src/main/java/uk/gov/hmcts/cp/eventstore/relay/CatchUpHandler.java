package uk.gov.hmcts.cp.eventstore.relay;

/**
 * Applies to the viewstore one event that another runtime (a WildFly deployment) wrote to {@code event_log}
 * while this one was not running. Called at start-up, before the service takes traffic, in
 * {@code event_number} order, inside a viewstore transaction that also advances the watermark.
 * <p>For listing: keep {@code viewstore_supplement} current and, where the event is its stream's next position
 * ({@link StreamStatus#applyIfNext}), run the event listener.
 */
@FunctionalInterface
public interface CatchUpHandler {

    void handle(RelayedEvent event, EventLogReader eventLog);

    /** Read access to the event store while catching up, e.g. to look at a stream's earlier events. */
    interface EventLogReader {

        /** The stream's events up to and including {@code toEventNumber}, in position order. */
        java.util.List<RelayedEvent> stream(java.util.UUID streamId, long toEventNumber);
    }
}
