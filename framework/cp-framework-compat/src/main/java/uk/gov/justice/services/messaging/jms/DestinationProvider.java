// From hmcts/cp-microservice-framework@release-17.104.0
// messaging/messaging-jms/src/main/java/uk/gov/justice/services/messaging/jms/DestinationProvider.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.jms;

import static java.lang.String.format;

import uk.gov.justice.services.messaging.jms.exception.JmsEnvelopeSenderException;

import jakarta.inject.Inject;
import jakarta.jms.Destination;
import javax.naming.InitialContext;
import javax.naming.NamingException;

public class DestinationProvider {

    public Destination getDestination(final String destinationName) {

        try {
            // JNDI is gone: the destination comes from lookup(), which listing-service overrides with the
            // broker's queue/topic of that name. Same name, same exception when it cannot be resolved.
            return lookup(destinationName);
        } catch (final NamingException e) {
            throw new JmsEnvelopeSenderException(format("Exception while looking up JMS destination name '%s'", destinationName), e);
        }
    }

    protected Destination lookup(final String destinationName) throws NamingException {
        throw new NamingException("no JMS destination named " + destinationName);
    }
}
