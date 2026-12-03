// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/interceptor/Interceptor.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.interceptor;

/**
 * Interface that all interceptors must implement.
 */
public interface Interceptor {

    /**
     * Process an interception with the given {@link InterceptorContext} and {@link
     * InterceptorChain}.
     *
     * @param interceptorContext the interceptor context
     * @param interceptorChain   the interceptor chain, call this with processNext after completion
     *                           of task
     * @return an interceptor context
     */
    InterceptorContext process(final InterceptorContext interceptorContext, final InterceptorChain interceptorChain);
}
