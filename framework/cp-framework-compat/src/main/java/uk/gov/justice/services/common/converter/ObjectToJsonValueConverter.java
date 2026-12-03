// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/ObjectToJsonValueConverter.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter;

import static jakarta.json.JsonValue.NULL;

import uk.gov.justice.services.common.converter.exception.ConverterException;

import java.io.IOException;

import jakarta.json.JsonValue;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Converts a Pojo to a JsonValue
 */
public class ObjectToJsonValueConverter implements Converter<Object, JsonValue> {

    private final ObjectMapper mapper;

    public ObjectToJsonValueConverter(final ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public JsonValue convert(final Object source) {
        try {
            if (source == null) {
                return NULL;
            }

            final JsonValue jsonValue = mapper.readValue(mapper.writeValueAsString(source), JsonValue.class);

            if (jsonValue == null) {
                throw new ConverterException(String.format("Failed to convert %s to JsonValue", source));
            }

            return jsonValue;
        } catch (IOException e) {
            throw new IllegalArgumentException(String.format("Error while converting %s to JsonValue", source), e);
        }
    }

}
