// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/handler/registry/NullEnvelopeException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.handler.registry;

public class NullEnvelopeException extends RuntimeException {
    public NullEnvelopeException(String message, Throwable cause) {
        super(message, cause);
    }
}
