// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/json/JsonValidationLoggerHelper.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.json;

import jakarta.json.JsonObject;

/**
 * Handles message logging for Json schema validation.
 */
public interface JsonValidationLoggerHelper {

    /**
     * Converts {@link JsonSchemaValidationException} to a readable log message
     * @param jsonSchemaValidatonException
     * @return tlog message as String
     */
    String toValidationTrace(final JsonSchemaValidationException jsonSchemaValidatonException);

    /**
     * Converts {@link JsonSchemaValidationException} to a {@link JsonObject}
     * @param jsonSchemaValidatonException
     * @return log message in {@ JsonObject} format
     */
    JsonObject toJsonObject(final JsonSchemaValidationException jsonSchemaValidatonException);

}