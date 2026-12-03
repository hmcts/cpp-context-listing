// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-messaging-jms/src/main/java/uk/gov/justice/services/messaging/jms/exception/JmsConverterException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.jms.exception;

public class JmsConverterException extends RuntimeException {

    private static final long serialVersionUID = -1385799003531742131L;

    public JmsConverterException(final String message, final Throwable cause) {
        super(message, cause);
    }

}
