// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/enveloper/spi/DefaultEnveloperProvider.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.enveloper.spi;

import uk.gov.justice.services.common.converter.ObjectToJsonValueConverter;
import uk.gov.justice.services.common.converter.jackson.ObjectMapperProducer;
import uk.gov.justice.services.core.enveloper.DefaultEnveloper;
import uk.gov.justice.services.common.util.UtcClock;
import uk.gov.justice.services.core.enveloper.Enveloper;
import uk.gov.justice.services.messaging.Envelope;
import uk.gov.justice.services.messaging.JsonEnvelope;

import java.util.function.Function;

/**
 * The Default Enveloper Provider looks up the {@link DefaultEnveloper} using CDI if no CDI provider is
 * available then a new DefaultEnveloper is created.
 */
public class DefaultEnveloperProvider implements EnveloperProvider {

    @Override
    public <T> Enveloper.EnveloperBuilder<T> envelop(final T payload) {
        return getDefaultEnveloper().envelop(payload);
    }

    @Override
    public Function<Object, JsonEnvelope> toEnvelopeWithMetadataFrom(final Envelope<?> envelope) {
        return getDefaultEnveloper().toEnvelopeWithMetadataFrom(envelope);
    }

    private DefaultEnveloper getDefaultEnveloper() {

        // No CDI container: build the DefaultEnveloper the container built -- a UtcClock and the
        // ObjectMapperProducer mapper -- exactly as the framework's own EnveloperTestProvider does.
        // DefaultEnveloper's event registry is static, so registrations are shared by every instance.
        return new DefaultEnveloper(new UtcClock(), new ObjectToJsonValueConverter(new ObjectMapperProducer().objectMapper()));
    }
}
