// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/json/SchemaLoadingException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.json;


public class SchemaLoadingException extends RuntimeException {

    public SchemaLoadingException(final String message) {
        super(message);
    }

    public SchemaLoadingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
