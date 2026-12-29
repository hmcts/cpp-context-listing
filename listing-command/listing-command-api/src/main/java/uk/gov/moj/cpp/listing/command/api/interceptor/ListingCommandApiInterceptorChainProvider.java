package uk.gov.moj.cpp.listing.command.api.interceptor;

import static uk.gov.justice.services.core.annotation.Component.COMMAND_API;

import uk.gov.justice.services.core.interceptor.InterceptorChainEntry;
import uk.gov.justice.services.core.interceptor.InterceptorChainEntryProvider;

import java.util.List;

/**
 * Adds listing's interceptors to the framework's COMMAND_API chain. The framework merges every provider for
 * a component into one chain ordered by priority, and entries with the same priority collapse into one, so
 * the priority must not clash with the framework's own (1, 2, 100, 3000, 4000, 5000 in 17.104).
 */
public class ListingCommandApiInterceptorChainProvider implements InterceptorChainEntryProvider {

    /**
     * After the framework's debug logging (100), before audit (3000) and access control (4000): commands that
     * are then rejected still get a received line.
     */
    static final int COMMAND_RECEIVED_PRIORITY = 150;

    @Override
    public String component() {
        return COMMAND_API;
    }

    @Override
    public List<InterceptorChainEntry> interceptorChainTypes() {
        return List.of(new InterceptorChainEntry(COMMAND_RECEIVED_PRIORITY, CommandReceivedInterceptor.class));
    }
}
