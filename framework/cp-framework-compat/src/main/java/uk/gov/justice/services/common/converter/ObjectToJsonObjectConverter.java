// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/ObjectToJsonObjectConverter.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter;

import static java.lang.String.format;

import uk.gov.justice.services.common.converter.exception.ConverterException;

import java.io.IOException;

import jakarta.json.JsonObject;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Converts a Pojo to a JsonObject
 */
public class ObjectToJsonObjectConverter implements Converter<Object, JsonObject> {

    private final ObjectMapper mapper;

    /**
     * @see JsonObjectConvertersProducer
     * @deprecated Please use the parameterised constructor in your tests. This constructor is never
     * used in production code as it is always injected and will be removed soon.
     * <p>
     * There is now a Producer for CDI injection:
     */
    @Deprecated
    public ObjectToJsonObjectConverter() {
        mapper = null;
    }

    public ObjectToJsonObjectConverter(final ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public JsonObject convert(final Object source) {
        try {
            final String json = mapper.writeValueAsString(source);

            if (json != null) {
                final JsonObject jsonObject = mapper.readValue(json, JsonObject.class);

                if (jsonObject != null) {
                    return jsonObject;
                }

            }
            throw new ConverterException(format("Failed to convert %s to JsonObject", source));

        } catch (IOException e) {
            throw new IllegalArgumentException(format("Error while converting %s toJsonObject", source), e);
        }
    }

}
