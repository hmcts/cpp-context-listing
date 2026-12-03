// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/handler/exception/HandlerExecutionException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.handler.exception;

public class HandlerExecutionException extends RuntimeException {

    private static final long serialVersionUID = -4765722727204371744L;

    public HandlerExecutionException(final String message, final Throwable cause) {
        super(message, cause);
    }

}
