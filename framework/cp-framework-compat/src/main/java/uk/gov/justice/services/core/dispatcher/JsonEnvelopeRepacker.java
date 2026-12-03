// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/dispatcher/JsonEnvelopeRepacker.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.dispatcher;

import uk.gov.justice.services.messaging.Envelope;
import uk.gov.justice.services.messaging.JsonEnvelope;

import jakarta.json.JsonValue;

public class JsonEnvelopeRepacker {

    public JsonEnvelope repack(final Envelope<JsonValue> envelope) {

        if(envelope == null) {
            return null;
        }

        if(JsonEnvelope.class.isAssignableFrom(envelope.getClass())) {
            return (JsonEnvelope) envelope;
        }
        return JsonEnvelope.envelopeFrom(envelope.metadata(), (JsonValue) envelope.payload());
    }
}
