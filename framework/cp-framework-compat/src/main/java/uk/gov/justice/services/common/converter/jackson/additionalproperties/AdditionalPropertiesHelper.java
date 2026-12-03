// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/jackson/additionalproperties/AdditionalPropertiesHelper.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter.jackson.additionalproperties;

import java.util.function.Predicate;

import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;


public class AdditionalPropertiesHelper {

    private AdditionalPropertiesHelper() {
    }

    static final String ADDITIONAL_PROPERTIES_NAME = "additionalProperties";

    static final Predicate<BeanPropertyDefinition> hasAdditionalPropertiesName =
            beanPropertyDefinition -> beanPropertyDefinition.getFullName().getSimpleName().equals(ADDITIONAL_PROPERTIES_NAME);
}
