// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/dispatcher/SystemUserUtil.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.dispatcher;


import static uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom;
import static uk.gov.justice.services.messaging.JsonEnvelope.metadataFrom;

import uk.gov.justice.services.messaging.JsonEnvelope;

import java.util.UUID;

import jakarta.inject.Inject;
public class SystemUserUtil {

    @Inject
    private SystemUserProvider systemUserProvider;

    /**
     * Replaces userId of the envelope with system userId
     *
     * @param envelope the JsonEnvelope with userId to be replaced
     * @return envelope with system user id
     */
    public JsonEnvelope asEnvelopeWithSystemUserId(final JsonEnvelope envelope) {
        final UUID sysUserId = systemUserProvider.getContextSystemUserId()
                .orElseThrow(() -> new IllegalStateException("System userId not found"));

        return envelopeFrom(
                metadataFrom(envelope.metadata())
                        .withUserId(sysUserId.toString()),
                envelope.payload());
    }
}