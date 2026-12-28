package uk.gov.moj.cpp.listing.common.logging;

import org.apache.http.HttpRequest;

/**
 * Headers every outbound REST call from listing carries, so the receiving service can log the same
 * correlation id as listing did for the request that triggered the call.
 *
 * <ul>
 *   <li>{@code CJSCPPUID}: the user the call is made as.</li>
 *   <li>{@code CPPCLIENTCORRELATIONID}: the caller's correlation id, unchanged, when the request has one.</li>
 *   <li>{@code CPPCAUSATION}: the id of the request or event listing is handling, which caused the call.</li>
 * </ul>
 */
public final class OutboundHeaders {

    public static final String CJS_CPP_UID = "CJSCPPUID";
    public static final String CPP_CLIENT_CORRELATION_ID = "CPPCLIENTCORRELATIONID";
    public static final String CPP_CAUSATION = "CPPCAUSATION";

    private OutboundHeaders() {
    }

    public static void addTo(final HttpRequest request, final String userId) {
        addTo(request, userId, RequestCorrelation.current());
    }

    static void addTo(final HttpRequest request, final String userId, final RequestCorrelation correlation) {
        if (userId != null) {
            request.addHeader(CJS_CPP_UID, userId);
        }
        correlation.clientCorrelationId().ifPresent(id -> request.addHeader(CPP_CLIENT_CORRELATION_ID, id));
        correlation.requestId().ifPresent(id -> request.addHeader(CPP_CAUSATION, id));
    }

    /**
     * @return {@code correlationId=<id>} for log lines, or {@code correlationId=none}.
     */
    public static String correlationForLog() {
        return correlationForLog(RequestCorrelation.current());
    }

    static String correlationForLog(final RequestCorrelation correlation) {
        return "correlationId=" + correlation.clientCorrelationId().orElse("none");
    }
}
