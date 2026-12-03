// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/json/JsonSchemaValidator.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.json;

import uk.gov.justice.services.core.mapping.MediaType;

import java.util.Optional;

public interface JsonSchemaValidator {

    void validate(final String payload, final String actionName);

    void validate(final String payload, final String actionName, final Optional<MediaType> mediaType);
}
