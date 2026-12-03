package uk.gov.moj.cpp.listing.eventstore;

import static uk.gov.moj.cpp.listing.config.JmsRuntimeConfiguration.PRIVATE_EVENT_TOPIC;
import static uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom;
import static uk.gov.justice.services.messaging.JsonEnvelope.metadataFrom;

import uk.gov.hmcts.cp.eventstore.relay.EventPublisher;
import uk.gov.hmcts.cp.eventstore.relay.RelayedEvent;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.jms.JmsEnvelopeSender;

import java.io.StringReader;

import jakarta.json.Json;
import jakarta.json.JsonObject;

/**
 * Publishes a relayed event on {@code listing.event} as WildFly's publisher did: the stored metadata plus
 * {@code eventNumber} and {@code previousEventNumber} ({@code LinkedJsonEnvelopeCreator},
 * {@code MetadataEventNumberUpdater}), with the stored payload.
 */
public class ListingEventPublisher implements EventPublisher {

    private final JmsEnvelopeSender jmsEnvelopeSender;

    public ListingEventPublisher(final JmsEnvelopeSender jmsEnvelopeSender) {
        this.jmsEnvelopeSender = jmsEnvelopeSender;
    }

    @Override
    public void publish(final RelayedEvent event) {
        jmsEnvelopeSender.send(envelope(event), PRIVATE_EVENT_TOPIC);
    }

    static JsonEnvelope envelope(final RelayedEvent event) {
        return envelopeFrom(metadataFrom(json(event.event().metadata()))
                        .withEventNumber(event.eventNumber())
                        .withPreviousEventNumber(event.previousEventNumber()),
                json(event.event().payload()));
    }

    static JsonObject json(final String text) {
        try (var reader = Json.createReader(new StringReader(text))) {
            return reader.readObject();
        }
    }
}
