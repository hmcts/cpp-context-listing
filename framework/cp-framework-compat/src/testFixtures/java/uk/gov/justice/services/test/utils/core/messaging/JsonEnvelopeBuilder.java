// From hmcts/cp-microservice-framework@release-17.104.0
// test-utils/test-utils-core/src/main/java/uk/gov/justice/services/test/utils/core/messaging/JsonEnvelopeBuilder.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.test.utils.core.messaging;

import uk.gov.justice.services.messaging.DefaultJsonObjectEnvelopeConverter;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.MetadataBuilder;

import jakarta.json.JsonArray;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObject;
import java.math.BigDecimal;
import java.util.UUID;

import static jakarta.json.JsonValue.NULL;
import static uk.gov.justice.services.messaging.JsonEnvelope.metadataFrom;
import static uk.gov.justice.services.messaging.JsonObjects.getJsonBuilderFactory;

/**
 * Implementation of the {@link JsonEnvelope} specifically for testing purposes that include useful
 * builder options. For production code the Enveloper should be used to create envelopes.
 */
public class JsonEnvelopeBuilder {

    private JsonObjectBuilderWrapper payload;
    private MetadataBuilder metadata;

    public static JsonEnvelopeBuilder envelope() {
        return new JsonEnvelopeBuilder();
    }

    private JsonEnvelopeBuilder() {
        payload = new JsonObjectBuilderWrapper();
    }

    public JsonEnvelopeBuilder(final JsonEnvelope envelope) {
        payload = new JsonObjectBuilderWrapper(envelope.payloadAsJsonObject());
        this.metadata = metadataFrom(envelope.metadata());
    }

    public JsonEnvelopeBuilder with(final MetadataBuilder metadata) {
        this.metadata = metadata;
        return this;
    }

    public JsonEnvelopeBuilder withPayloadOf(final String value, final String... name) {
        payload.add(value, name);
        return this;
    }

    public JsonEnvelopeBuilder withPayloadOf(final UUID value, final String... name) {
        payload.add(value.toString(), name);
        return this;
    }

    public JsonEnvelopeBuilder withPayloadOf(final BigDecimal value, final String... name) {
        payload.add(value, name);
        return this;
    }

    public JsonEnvelopeBuilder withPayloadOf(final Integer value, final String... name) {
        payload.add(value, name);
        return this;
    }

    public JsonEnvelopeBuilder withPayloadOf(final Boolean value, final String... name) {
        payload.add(value, name);
        return this;
    }

    public JsonEnvelopeBuilder withPayloadOf(final String[] values, final String name) {
        final JsonArrayBuilder jsonArray = getJsonBuilderFactory().createArrayBuilder();
        for (String value : values) {
            jsonArray.add(value);
        }
        payload.add(jsonArray, name);
        return this;
    }

    public JsonEnvelopeBuilder withPayloadOf(final JsonObject value, final String... name) {
        payload.add(value, name);
        return this;
    }

    public JsonEnvelopeBuilder withPayloadOf(final JsonArray value, final String... name) {
        payload.add(value, name);
        return this;
    }

    /**
     * Convenience method to create the envelope payload from the given {@link JsonObject} as root
     * element.  This is a destructive operations and will undo all earlier builder operations.  It
     * will continue to support additional builder operations
     *
     * @param rootObject the complete constructed payload to use
     */
    public JsonEnvelopeBuilder withPayloadFrom(final JsonObject rootObject) {
        payload = new JsonObjectBuilderWrapper(rootObject);
        return this;
    }

    public JsonEnvelopeBuilder withPayloadFrom(final JsonEnvelope envelope) {
        payload = new JsonObjectBuilderWrapper(envelope.payloadAsJsonObject());
        return this;
    }

    public JsonEnvelopeBuilder withNullPayload() {
        payload = null;
        return this;
    }

    public JsonEnvelope build() {
        return JsonEnvelope.envelopeFrom(metadata != null ? metadata.build() : null, payload != null ? payload.build() : NULL);
    }

    public String toJsonString() {
        return new DefaultJsonObjectEnvelopeConverter().fromEnvelope(build()).toString();
    }
}

