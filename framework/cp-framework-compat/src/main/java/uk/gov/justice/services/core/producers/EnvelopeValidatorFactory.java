// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/producers/EnvelopeValidatorFactory.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.producers;

import uk.gov.justice.services.core.envelope.EnvelopeValidationExceptionHandler;
import uk.gov.justice.services.core.envelope.EnvelopeValidator;
import uk.gov.justice.services.core.json.JsonSchemaValidator;

import jakarta.inject.Inject;

import com.fasterxml.jackson.databind.ObjectMapper;

public class EnvelopeValidatorFactory {

    @Inject
    private JsonSchemaValidator jsonSchemaValidator;

    @Inject
    private ObjectMapper objectMapper;

    @Inject
    private EnvelopeValidationExceptionHandler envelopeValidationExceptionHandler;

    public EnvelopeValidator createNew() {
        return new EnvelopeValidator(
                jsonSchemaValidator,
                objectMapper,
                envelopeValidationExceptionHandler
        );
    }
}
