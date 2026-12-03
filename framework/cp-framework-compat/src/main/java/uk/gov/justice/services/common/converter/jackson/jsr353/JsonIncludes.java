// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/jackson/jsr353/JsonIncludes.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter.jackson.jsr353;

import static jakarta.json.JsonValue.NULL;

import jakarta.json.JsonArray;
import jakarta.json.JsonString;
import jakarta.json.JsonValue;

import com.fasterxml.jackson.annotation.JsonInclude.Include;

/**
 * Helper functions for the inclusion-aware serializer.
 */
public final class JsonIncludes {

    private JsonIncludes() {
    }

    public static boolean includeField(final JsonValue jsonValue, final Include include) {
        switch (include) {
            case NON_NULL:
            case NON_ABSENT:
                return !NULL.equals(jsonValue);
            case NON_EMPTY:
                return !isJsonValueEmpty(jsonValue);
            case ALWAYS:
            case NON_DEFAULT:
            case USE_DEFAULTS:
            default:
                return true;
        }
    }

    private static boolean isJsonValueEmpty(final JsonValue value) {
        switch (value.getValueType()) {
            case ARRAY:
                return ((JsonArray) value).isEmpty();
            case STRING:
                return ((JsonString) value).getString().isEmpty();
            case NULL:
                return true;
            default:
                return false;
        }
    }
}
