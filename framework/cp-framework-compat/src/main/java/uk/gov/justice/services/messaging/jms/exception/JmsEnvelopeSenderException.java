// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-messaging-jms/src/main/java/uk/gov/justice/services/messaging/jms/exception/JmsEnvelopeSenderException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.jms.exception;

/**
 * Exception representing a failure to send an envelope via Jms to a {@link jakarta.jms.Queue} or
 * {@link jakarta.jms.Topic}.
 */
public class JmsEnvelopeSenderException extends RuntimeException {

    private static final long serialVersionUID = -6321871357233248686L;

    public JmsEnvelopeSenderException(String message, Throwable cause) {
        super(message, cause);
    }
}
