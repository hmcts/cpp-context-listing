// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/StringToJsonObjectConverter.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter;

import java.io.StringReader;

import jakarta.json.JsonObject;
import jakarta.json.JsonReader;

import static uk.gov.justice.services.messaging.JsonObjects.getJsonReaderFactory;

/**
 * Converts a Json String to a JsonObject.
 */
public class StringToJsonObjectConverter implements Converter<String, JsonObject> {

    @Override
    public JsonObject convert(final String source) {
        try (final JsonReader reader = getJsonReaderFactory().createReader(new StringReader(source))) {
            return reader.readObject();
        }
    }

}
