// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/messaging/logging/HttpTraceLoggerHelper.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.logging;

import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MultivaluedMap;

/**
 * Handles message logging for ReaderInterceptorContext headers.
 */
public interface HttpTraceLoggerHelper {

    /**
     * Converts {@link HttpHeaders} headers to a readable log trace message
     * @param headers
     * @return
     */
    String toHttpHeaderTrace(final HttpHeaders headers);

    /**
     * Converts {@link MultivaluedMap} headers to a readable log trace message
     * @param headers
     * @return
     */
    String toHttpHeaderTrace(final MultivaluedMap<String, String> headers);

}