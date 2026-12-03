// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/sender/Sender.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.sender;

import uk.gov.justice.services.messaging.Envelope;
import uk.gov.justice.services.messaging.JsonEnvelope;

/**
 * Sends an action to the next layer.
 */
public interface Sender {

    /**
     * Sends envelope to the next component.  The correct sender is injected by the framework.
     *
     * @param envelope with payload T that needs to be sent.
     */
    void send(final Envelope<?> envelope);

    /**
     * Sends envelope to the next component setting system user id.
     *
     * @deprecated use Sender.sendAsAdmin(Envelope<?> envelope) instead.
     *
     * @param envelope JsonEnvelope that needs to be sent.
     */
    @Deprecated
    void sendAsAdmin(final JsonEnvelope envelope);

    /**
     * Sends envelope to the next component setting system user id.
     *
     * @param envelope with payload T that needs to be sent.
     */
    void sendAsAdmin(final Envelope<?> envelope);
}
