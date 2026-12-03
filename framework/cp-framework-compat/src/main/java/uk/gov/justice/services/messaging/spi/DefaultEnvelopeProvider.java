// From hmcts/cp-microservice-framework@release-17.104.0
// messaging/messaging-core/src/main/java/uk/gov/justice/services/messaging/spi/DefaultEnvelopeProvider.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.spi;

import uk.gov.justice.services.messaging.Envelope;
import uk.gov.justice.services.messaging.Metadata;
import uk.gov.justice.services.messaging.MetadataBuilder;

import jakarta.json.JsonObject;

public class DefaultEnvelopeProvider implements EnvelopeProvider {

    @SuppressWarnings("unchecked")
    @Override
    public <T> Envelope<T> envelopeFrom(final Metadata metadata, final T payload) {
        return new DefaultEnvelope(metadata, payload);
    }

    @Override
    public <T> Envelope<T> envelopeFrom(final MetadataBuilder metadataBuilder, final T payload) {
        return envelopeFrom(metadataBuilder.build(), payload);
    }

    @Override
    public MetadataBuilder metadataBuilder() {
        return DefaultJsonMetadata.metadataBuilder();
    }

    @Override
    public MetadataBuilder metadataFrom(final Metadata metadata) {
        return DefaultJsonMetadata.metadataBuilderFrom(metadata);
    }

    @Override
    public MetadataBuilder metadataFrom(final JsonObject jsonObject) {
        return DefaultJsonMetadata.metadataBuilderFrom(jsonObject);
    }
}
