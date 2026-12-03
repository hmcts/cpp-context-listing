// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/test-utils/test-utils-framework-api/src/main/java/uk/gov/justice/services/test/utils/framework/api/JsonObjectConvertersFactory.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.test.utils.framework.api;

import uk.gov.justice.services.common.converter.JsonObjectToObjectConverter;
import uk.gov.justice.services.common.converter.ObjectToJsonObjectConverter;
import uk.gov.justice.services.common.converter.ObjectToJsonValueConverter;
import uk.gov.justice.services.common.converter.StringToJsonObjectConverter;
import uk.gov.justice.services.common.converter.jackson.ObjectMapperProducer;

import com.fasterxml.jackson.databind.ObjectMapper;

public class JsonObjectConvertersFactory {

    private final ObjectMapper objectMapper = new ObjectMapperProducer().objectMapper();

    public JsonObjectToObjectConverter jsonObjectToObjectConverter() {
        return new JsonObjectToObjectConverter(objectMapper);
    }

    public ObjectToJsonObjectConverter objectToJsonObjectConverter() {
        return new ObjectToJsonObjectConverter(objectMapper);
    }

    public ObjectToJsonValueConverter objectToJsonValueConverter() {
        return new ObjectToJsonValueConverter(objectMapper);
    }

    public StringToJsonObjectConverter stringToJsonObjectConverter() {
        return new StringToJsonObjectConverter();
    }
}
