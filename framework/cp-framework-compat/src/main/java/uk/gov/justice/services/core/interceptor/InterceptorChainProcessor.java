// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/interceptor/InterceptorChainProcessor.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.interceptor;

import uk.gov.justice.services.messaging.JsonEnvelope;

import java.util.Optional;

/**
 * Interface to start processing an InterceptorContext or JsonEnvelope.
 */
public interface InterceptorChainProcessor {

    /**
     * Start the Interceptor Chain process with the given {@link InterceptorContext}.  Can return
     * either the JsonEnvelope response from the dispatched target or {@link Optional#empty()}.
     *
     * @param interceptorContext the {@link InterceptorContext} to be processed
     * @return Optional JsonEnvelope returned from the dispatched target
     */
    Optional<JsonEnvelope> process(final InterceptorContext interceptorContext);
}
