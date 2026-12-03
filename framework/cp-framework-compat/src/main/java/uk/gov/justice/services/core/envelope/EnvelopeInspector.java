// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/envelope/EnvelopeInspector.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.envelope;

import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.Metadata;

public class EnvelopeInspector {

    public String getActionNameFor(final JsonEnvelope jsonEnvelope) {
        return getMetadataFor(jsonEnvelope).name();
    }

    public Metadata getMetadataFor(final JsonEnvelope jsonEnvelope) {
        final Metadata metadata = jsonEnvelope.metadata();
        if (metadata != null) {
            return metadata;
        }

        throw new EnvelopeValidationException("Metadata not set in the envelope.");
    }
}
