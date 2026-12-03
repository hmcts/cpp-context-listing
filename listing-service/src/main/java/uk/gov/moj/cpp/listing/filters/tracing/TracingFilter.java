package uk.gov.moj.cpp.listing.filters.tracing;

import jakarta.annotation.Nonnull;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Copied from the HMCTS template (service-hmcts-crime-springboot-template
 * {@code uk.gov.hmcts.cp.filters.tracing.TracingFilter}), the master source for the logging standard's
 * correlation id; only the package changed and Lombok's unused {@code @Slf4j} dropped (listing has no Lombok).
 * Added: {@code requestId}, a new id for every request (the logging standard's required MDC fields; the template
 * sets only the correlation id, which a caller may share across many requests).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TracingFilter extends OncePerRequestFilter {

    public static final String CORRELATION_ID_KEY = "X-Correlation-Id";
    public static final String REQUEST_ID_KEY = "requestId";

    @Override
    protected boolean shouldNotFilter(@Nonnull final HttpServletRequest request) {
        return false;
    }

    @Override
    protected void doFilterInternal(@Nonnull final HttpServletRequest request,
                                    @Nonnull final HttpServletResponse response,
                                    @Nonnull final FilterChain filterChain) throws ServletException, IOException {
        try {
            final String correlationId = getCorrelationId(request);
            MDC.put(CORRELATION_ID_KEY, getCorrelationId(request));
            MDC.put(REQUEST_ID_KEY, UUID.randomUUID().toString());
            response.setHeader(CORRELATION_ID_KEY, correlationId);
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(CORRELATION_ID_KEY);
            MDC.remove(REQUEST_ID_KEY);
        }
    }

    private String getCorrelationId(final HttpServletRequest request) {
        return request.getHeader(CORRELATION_ID_KEY) == null
                ? UUID.randomUUID().toString()
                : request.getHeader(CORRELATION_ID_KEY);
    }
}
