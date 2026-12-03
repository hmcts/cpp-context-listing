// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/jackson/integerenum/IntegerEnumModule.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter.jackson.integerenum;

import com.fasterxml.jackson.databind.module.SimpleModule;

public class IntegerEnumModule extends SimpleModule {

    @Override
    public void setupModule(final SetupContext context) {
        super.setupModule(context);
        context.addBeanSerializerModifier(new IntegerEnumBeanSerializerModifier());
        context.addBeanDeserializerModifier(new IntegerEnumBeanDeserializerModifier());
    }

}
