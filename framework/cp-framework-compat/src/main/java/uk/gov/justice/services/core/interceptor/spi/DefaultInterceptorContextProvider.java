// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/interceptor/spi/DefaultInterceptorContextProvider.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.interceptor.spi;

import static uk.gov.justice.services.core.interceptor.DefaultContextPayload.contextPayloadWith;
import static uk.gov.justice.services.core.interceptor.DefaultContextPayload.contextPayloadWithNoEnvelope;

import uk.gov.justice.services.core.interceptor.DefaultInterceptorContext;
import uk.gov.justice.services.core.interceptor.InterceptorContext;
import uk.gov.justice.services.messaging.JsonEnvelope;


public class DefaultInterceptorContextProvider implements InterceptorContextProvider {

    @Override
    public InterceptorContext interceptorContextWithInput(final JsonEnvelope inputEnvelope) {
        return new DefaultInterceptorContext(contextPayloadWith(inputEnvelope), contextPayloadWithNoEnvelope());
    }

}
