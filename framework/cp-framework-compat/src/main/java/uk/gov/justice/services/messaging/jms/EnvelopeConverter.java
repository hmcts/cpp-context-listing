// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-messaging-jms/src/main/java/uk/gov/justice/services/messaging/jms/EnvelopeConverter.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.jms;

import uk.gov.justice.services.messaging.JsonEnvelope;

import jakarta.jms.TextMessage;

public interface EnvelopeConverter extends MessageConverter<JsonEnvelope, TextMessage> {
}