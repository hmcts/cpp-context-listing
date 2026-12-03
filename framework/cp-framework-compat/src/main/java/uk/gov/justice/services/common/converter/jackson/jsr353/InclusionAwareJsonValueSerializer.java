// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/jackson/jsr353/InclusionAwareJsonValueSerializer.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter.jackson.jsr353;

import static uk.gov.justice.services.common.converter.jackson.jsr353.JsonIncludes.includeField;

import java.io.IOException;
import java.util.Map.Entry;

import jakarta.json.JsonObject;
import jakarta.json.JsonValue;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.datatype.jsonp.JsonValueSerializer;

/**
 * Customised version of the JSR353 JsonValueSerializer that excludes null values.
 */
public class InclusionAwareJsonValueSerializer extends JsonValueSerializer {

    private static final long serialVersionUID = -1774633256022315530L;

    @Override
    protected void serializeObjectContents(final JsonObject jsonObject,
                                           final JsonGenerator generator,
                                           final SerializerProvider provider) throws IOException {
        if (!jsonObject.isEmpty()) {
            for (final Entry<String, JsonValue> entry : jsonObject.entrySet()) {
                if (includeField(entry.getValue(), provider.getConfig().getSerializationInclusion())) {
                    generator.writeFieldName(entry.getKey());
                    serialize(entry.getValue(), generator, provider);
                }
            }
        }
    }
}
