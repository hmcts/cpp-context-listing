package uk.gov.hmcts.cp.eventstore.relay;

/**
 * The event store already holds a different event at a stream position the relay is writing, or an event the
 * relay wrote has changed. The two stores have diverged; the relay stops and a person must look.
 */
public class EventStoreDivergedException extends IllegalStateException {

    public EventStoreDivergedException(final String message, final Throwable cause) {
        super(message, cause);
    }

    public EventStoreDivergedException(final String message) {
        super(message);
    }
}
