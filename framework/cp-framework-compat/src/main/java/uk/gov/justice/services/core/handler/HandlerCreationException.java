// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/handler/HandlerCreationException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.handler;

public class HandlerCreationException extends RuntimeException {
    public HandlerCreationException(final Throwable cause) {
        super(cause);
    }
}
