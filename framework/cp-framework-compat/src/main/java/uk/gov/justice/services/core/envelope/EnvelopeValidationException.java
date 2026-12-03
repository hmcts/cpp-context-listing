// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/envelope/EnvelopeValidationException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.envelope;

public class EnvelopeValidationException extends RuntimeException {

    public EnvelopeValidationException(final String message, final Throwable throwable) {
        super(message, throwable);
    }

    public EnvelopeValidationException(final String message) {
        super(message);
    }
}
