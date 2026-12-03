// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/test/java/uk/gov/justice/services/core/interceptor/spi/DefaultInterceptorContextProviderTest.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.interceptor.spi;

import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.MatcherAssert.assertThat;

import uk.gov.justice.services.core.interceptor.DefaultInterceptorContext;
import uk.gov.justice.services.core.interceptor.InterceptorContext;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.Metadata;
import uk.gov.justice.services.messaging.spi.DefaultJsonEnvelopeProvider;

import jakarta.json.JsonValue;

import org.junit.jupiter.api.Test;
import org.mockito.Mock;

public class DefaultInterceptorContextProviderTest {

    @Mock
    private Metadata metadata;

    @Mock
    private JsonValue payload;

    @Test
    public void shouldProvideInterceptorContext() {
        final DefaultInterceptorContextProvider provider = new DefaultInterceptorContextProvider();

        final JsonEnvelope jsonEnvelope = new DefaultJsonEnvelopeProvider().envelopeFrom(metadata, payload);

        InterceptorContext interceptorContext = provider.interceptorContextWithInput(jsonEnvelope);
        assertThat(interceptorContext, instanceOf(DefaultInterceptorContext.class));

    }
}
