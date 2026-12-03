// From hmcts/cp-microservice-framework@release-17.104.0
// messaging/messaging-jms/src/main/java/uk/gov/justice/services/messaging/jms/JmsSender.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.jms;

import static java.lang.String.format;
import static jakarta.jms.Session.AUTO_ACKNOWLEDGE;

import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.jms.exception.JmsEnvelopeSenderException;

import jakarta.inject.Inject;
import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.Destination;
import jakarta.jms.JMSException;
import jakarta.jms.MessageProducer;
import jakarta.jms.Session;

public class JmsSender implements EnvelopeSender {

    @Inject
    private ConnectionFactory connectionFactory;

    @Inject
    private DestinationProvider destinationProvider;

    @Inject
    private EnvelopeConverter envelopeConverter;

    @Override
    public void send(final JsonEnvelope jsonEnvelope, final String destinationName) {

        final Destination destination = destinationProvider.getDestination(destinationName);

        try (final Connection connection = connectionFactory.createConnection();
             final Session session = connection.createSession(false, AUTO_ACKNOWLEDGE);
             final MessageProducer producer = session.createProducer(destination)) {

            producer.send(envelopeConverter.toMessage(jsonEnvelope, session));

        } catch (final JMSException e) {
            throw new JmsEnvelopeSenderException(format("Exception while sending envelope with name %s", jsonEnvelope.metadata().name()), e);
        }
    }
}
