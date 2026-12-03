// From hmcts/cp-microservice-framework@release-17.104.0
// messaging/messaging-jms/src/main/java/uk/gov/justice/services/messaging/jms/DefaultJmsEnvelopeSender.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.jms;

import uk.gov.justice.services.messaging.JsonEnvelope;

/**
 * An JmsEnvelopeSender that sends or publishes an envelope to a queue or topic respectively
 * depending on the destination type.
 */
public class DefaultJmsEnvelopeSender implements JmsEnvelopeSender {

    private final JmsSender jmsSender;

    public DefaultJmsEnvelopeSender(final JmsSender jmsSender) {
        this.jmsSender = jmsSender;
    }

    /**
     * Sends envelope to the destination via JMS.
     *
     * @param envelope        envelope to be sent.
     * @param destinationName JNDI name of the JMS destination.
     */
    @Override
    public void send(final JsonEnvelope envelope, final String destinationName) {
        jmsSender.send(envelope, destinationName);
    }
}
