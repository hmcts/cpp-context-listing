// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/jackson/integerenum/IntegerEnumBeanDeserializerModifier.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter.jackson.integerenum;

import static com.fasterxml.jackson.databind.AnnotationIntrospector.nopInstance;
import static com.fasterxml.jackson.databind.util.EnumResolver.constructFor;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.DeserializationConfig;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.deser.BeanDeserializerModifier;
import com.fasterxml.jackson.databind.util.EnumResolver;

public class IntegerEnumBeanDeserializerModifier extends BeanDeserializerModifier {

    @SuppressWarnings("unchecked")
    @Override
    public JsonDeserializer<?> modifyEnumDeserializer(
            final DeserializationConfig config,
            final JavaType type,
            final BeanDescription beanDesc,
            final JsonDeserializer<?> deserializer) {

        final Class<Enum<?>> enumClass = (Class<Enum<?>>) type.getRawClass();

        // Jackson 2.21: constructFor(Class, AnnotationIntrospector) was removed. Passing a config whose
        // introspector is the no-op one keeps 2.12 behaviour: constants resolved by name, annotations ignored.
        final EnumResolver enumResolver = constructFor(config.with(nopInstance()), beanDesc.getClassInfo());

        // Jackson 2.21: the READ_ENUMS_USING_TO_STRING lookup must be supplied up front. Built from the
        // mapper's own config, as 2.12 built it lazily from the context's annotation introspector.
        return new IntegerEnumDeserializer(
                enumResolver,
                EnumResolver.constructUsingToString(config, beanDesc.getClassInfo()),
                new EnumObjectUtil());
    }
}
