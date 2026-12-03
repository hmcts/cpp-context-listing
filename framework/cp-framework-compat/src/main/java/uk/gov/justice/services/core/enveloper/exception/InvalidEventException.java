// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/enveloper/exception/InvalidEventException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.enveloper.exception;

import uk.gov.justice.domain.annotation.Event;
import uk.gov.justice.services.core.enveloper.Enveloper;

/**
 * Exception thrown when {@link Enveloper} receives an invalid {@link Event} object.
 */
public class InvalidEventException extends RuntimeException {

    private static final long serialVersionUID = 4943839098543355539L;

    public InvalidEventException(final String message) {
        super(message);
    }

}
