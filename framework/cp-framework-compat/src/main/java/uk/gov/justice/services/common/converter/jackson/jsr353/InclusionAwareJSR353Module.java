// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/jackson/jsr353/InclusionAwareJSR353Module.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter.jackson.jsr353;

import jakarta.json.JsonValue;

import com.fasterxml.jackson.datatype.jsonp.JSONPModule;

/**
 * Customised version of the JSR353Module that excludes null values.
 */
public class InclusionAwareJSR353Module extends JSONPModule {

    private static final long serialVersionUID = -1112006287109681036L;

    public InclusionAwareJSR353Module() {
        addSerializer(JsonValue.class, new InclusionAwareJsonValueSerializer());
    }
}
