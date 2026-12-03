// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/mapping/ActionNameToMediaTypesMapper.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.mapping;

import java.util.Map;

public interface ActionNameToMediaTypesMapper {

    Map<String, MediaTypes> getActionNameToMediaTypesMap();
}
