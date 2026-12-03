// From hmcts/cp-microservice-framework@release-17.104.0
// messaging/messaging-jms/src/main/java/uk/gov/justice/services/messaging/jms/EnvelopeSender.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.jms;

import uk.gov.justice.services.messaging.JsonEnvelope;

public interface EnvelopeSender {
    void send(final JsonEnvelope command, final String destinationName);
}
