// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-rest-adapter/src/main/java/uk/gov/justice/services/adapter/rest/parameter/Parameter.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.adapter.rest.parameter;

import java.math.BigDecimal;

public interface Parameter {

    ParameterType getType();

    String getName();

    String getStringValue();

    BigDecimal getNumericValue();

    Boolean getBooleanValue();
}