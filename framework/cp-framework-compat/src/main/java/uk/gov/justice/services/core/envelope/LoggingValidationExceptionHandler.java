// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/envelope/LoggingValidationExceptionHandler.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.envelope;

import jakarta.inject.Inject;

import org.slf4j.Logger;
public class LoggingValidationExceptionHandler implements EnvelopeValidationExceptionHandler {

    @Inject
    private Logger logger;

    @Override
    public void handle(final EnvelopeValidationException ex) {
        logger.warn("Message validation failed", ex);
    }
}
