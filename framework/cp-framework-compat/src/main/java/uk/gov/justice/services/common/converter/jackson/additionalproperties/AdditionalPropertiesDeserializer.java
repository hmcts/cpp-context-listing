// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/jackson/additionalproperties/AdditionalPropertiesDeserializer.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter.jackson.additionalproperties;


import static uk.gov.justice.services.common.converter.jackson.additionalproperties.AdditionalPropertiesHelper.ADDITIONAL_PROPERTIES_NAME;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.deser.BeanDeserializer;
import com.fasterxml.jackson.databind.deser.BeanDeserializerBase;
import org.apache.commons.lang3.reflect.FieldUtils;


public class AdditionalPropertiesDeserializer extends BeanDeserializer {

    public AdditionalPropertiesDeserializer(final BeanDeserializerBase originalDeserializer) {
        super(originalDeserializer);
    }

    @Override
    public void handleUnknownProperty(final JsonParser jsonParser,
                                      final DeserializationContext context,
                                      final Object bean,
                                      final String propName) throws IOException {
        final Object value = deserializeFromType(jsonParser, context, jsonParser.getCurrentToken());

        Map<String, Object> additionalPropertiesMap;

        try {
            final Field additionalPropertiesMapField = FieldUtils.getDeclaredField(bean.getClass(), ADDITIONAL_PROPERTIES_NAME, true);

            if (isValidAdditionalPropertiesField(additionalPropertiesMapField)) {

                additionalPropertiesMap = (Map<String, Object>) FieldUtils.readDeclaredField(bean, ADDITIONAL_PROPERTIES_NAME, true);
                if (additionalPropertiesMap == null) {
                    additionalPropertiesMap = new HashMap<>();
                    FieldUtils.writeDeclaredField(bean, ADDITIONAL_PROPERTIES_NAME, additionalPropertiesMap, true);
                }
                additionalPropertiesMap.put(propName, value);
            } else {
                // Jackson 2.21: DeserializationContext#mappingException(String) was removed; it built exactly this.
                throw JsonMappingException.from(context.getParser(), "Expected target object to have additionalProperties attribute! [" + bean.getClass() + "]");
            }
        } catch (final Exception ex) {
            // Jackson 2.21: DeserializationContext#mappingException(String, Throwable) was removed; it built exactly this.
            throw JsonMappingException.from(context.getParser(), "Couldn't add [" + propName + "] to additionalProperties attribute!", ex);
        }
    }

    private boolean isValidAdditionalPropertiesField(final Field mapField) {
        if (mapField != null) {
            final ParameterizedType mapFieldParameterizedType = (ParameterizedType) mapField.getGenericType();
            final Class<?> mapKey = (Class<?>) mapFieldParameterizedType.getActualTypeArguments()[0];
            final Class<?> mapValue = (Class<?>) mapFieldParameterizedType.getActualTypeArguments()[1];
            if (mapKey == String.class && mapValue == Object.class) {
                return true;
            }
        }
        return false;
    }

    private Object deserializeFromType(final JsonParser jsonParser, final DeserializationContext context, final JsonToken jsonToken) throws IOException {
        final Object obj;
        switch (jsonToken) {
            case VALUE_STRING:
                obj = jsonParser.getValueAsString();
                break;
            case VALUE_NUMBER_INT:
                obj = jsonParser.getValueAsInt();
                break;
            case VALUE_NUMBER_FLOAT:
                obj = (float) jsonParser.getValueAsDouble();
                break;
            case VALUE_TRUE:
            case VALUE_FALSE:
                obj = jsonParser.getValueAsBoolean();
                break;
            case VALUE_NULL:
                obj = null;
                break;
            default:
                // Jackson 2.21: DeserializationContext#mappingException(Class) was removed; same message format as 2.12.
                throw JsonMappingException.from(context.getParser(), String.format("Can not deserialize instance of %s out of %s token", this.handledType().getName(), jsonParser.currentToken()));
        }
        return obj;
    }
}
