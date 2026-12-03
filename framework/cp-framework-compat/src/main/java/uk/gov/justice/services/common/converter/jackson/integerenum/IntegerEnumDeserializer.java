// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/jackson/integerenum/IntegerEnumDeserializer.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter.jackson.integerenum;

import static java.util.Arrays.asList;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.EnumDeserializer;
import com.fasterxml.jackson.databind.util.EnumResolver;

public class IntegerEnumDeserializer extends EnumDeserializer {

    private static final long serialVersionUID = 1L;

    private final List<Enum<?>> enumerations;
    private final EnumObjectUtil enumObjectUtil;

    public IntegerEnumDeserializer(final EnumResolver enumResolver,
                                   final EnumObjectUtil enumObjectUtil) {
        this(enumResolver, null, enumObjectUtil);
    }

    // Jackson 2.21: the one-argument super constructor was removed, and EnumDeserializer no longer
    // builds its READ_ENUMS_USING_TO_STRING lookup lazily (2.12 did, from the context's annotation
    // introspector), so the to-string resolver is handed in here.
    public IntegerEnumDeserializer(final EnumResolver enumResolver,
                                   final EnumResolver toStringResolver,
                                   final EnumObjectUtil enumObjectUtil) {
        super(enumResolver, false, null, toStringResolver);
        this.enumerations = asList(enumResolver.getRawEnums());
        this.enumObjectUtil = enumObjectUtil;
    }

    @Override
    public Object deserialize(final JsonParser jsonParser, final DeserializationContext context) throws IOException {

        if (jsonParser.getCurrentToken() == JsonToken.VALUE_NUMBER_INT) {

            final int enumValue = jsonParser.getIntValue();

            for (final Object enumObject : enumerations) {

                final Optional<Object> enumerationFound = enumObjectUtil.findEnumObject(enumObject, enumValue);

                if (enumerationFound.isPresent()) {
                    return enumerationFound.get();
                }
            }
        }

        return super.deserialize(jsonParser, context);
    }
}
