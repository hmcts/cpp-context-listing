// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-event-stream/src/main/java/uk/gov/justice/services/eventsourcing/source/core/exception/EventStreamException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.eventsourcing.source.core.exception;

/**
 * Exception raised when an event stream cannot be stored.
 */
public class EventStreamException extends Exception {

    public EventStreamException(final String message) {
        super(message);
    }

    public EventStreamException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
