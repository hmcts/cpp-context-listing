package uk.gov.moj.cpp.listing.command.api.interceptor;

import static uk.gov.moj.cpp.listing.common.logging.OutboundHeaders.correlationForLog;

import uk.gov.justice.services.core.interceptor.Interceptor;
import uk.gov.justice.services.core.interceptor.InterceptorChain;
import uk.gov.justice.services.core.interceptor.InterceptorContext;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.moj.cpp.listing.common.logging.LogFormat;
import uk.gov.moj.cpp.listing.common.logging.RequestCorrelation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs around every command the command API handles.
 *
 * <ul>
 *   <li>Logs {@code <name> received correlationId=<id> metadata=<metadata>} on one line. The metadata
 *   carries the envelope id that the command handler keeps and every resulting event has as causation, so
 *   one search on that id returns this line, the handler's and the events'.</li>
 *   <li>Records the envelope with {@link RequestCorrelation#handling}, so courtscheduler calls made while
 *   handling it send its id as {@code CPPCAUSATION}, and forgets it afterwards, even when the command
 *   fails.</li>
 * </ul>
 */
public class CommandReceivedInterceptor implements Interceptor {

    private static final Logger LOGGER = LoggerFactory.getLogger(CommandReceivedInterceptor.class);

    @Override
    public InterceptorContext process(final InterceptorContext interceptorContext, final InterceptorChain interceptorChain) {
        final JsonEnvelope envelope = interceptorContext.inputEnvelope();
        RequestCorrelation.handling(envelope.metadata());
        try {
            if (LOGGER.isInfoEnabled()) {
                LOGGER.info("{} received {} metadata={}", envelope.metadata().name(), correlationForLog(), LogFormat.metadata(envelope));
            }
            return interceptorChain.processNext(interceptorContext);
        } finally {
            RequestCorrelation.clear();
        }
    }
}
