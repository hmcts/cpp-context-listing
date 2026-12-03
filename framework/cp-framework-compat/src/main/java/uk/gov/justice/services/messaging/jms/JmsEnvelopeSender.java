// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-messaging-jms/src/main/java/uk/gov/justice/services/messaging/jms/JmsEnvelopeSender.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.jms;

import uk.gov.justice.services.messaging.JsonEnvelope;

/**
 * An envelope producer that sends or publishes an envelope to a queue or topic respectively
 * depending on the destination type.
 */
public interface JmsEnvelopeSender {

    /**
     * Sends envelope to the destination via JMS.
     *
     * @param envelope        envelope to be sent.
     * @param destinationName JNDI name of the JMS destination.
     */
    void send(JsonEnvelope envelope, String destinationName);
}
