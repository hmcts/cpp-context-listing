// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/json/JsonSchemaValidationException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.json;

/**
 * Exception thrown when JSON payload is not valid against the relevant JSON schema.
 */
public class JsonSchemaValidationException extends RuntimeException {

    private static final long serialVersionUID =  -9004984738197385375L;

    public JsonSchemaValidationException(final String message, final Throwable cause) {
        super(message, cause);
    }

    public JsonSchemaValidationException(final String message) {
        super(message);
    }

}
