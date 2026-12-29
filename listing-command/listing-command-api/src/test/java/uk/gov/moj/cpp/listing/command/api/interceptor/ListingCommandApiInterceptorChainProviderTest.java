package uk.gov.moj.cpp.listing.command.api.interceptor;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.oneOf;

import uk.gov.justice.services.core.interceptor.InterceptorChainEntry;

import java.util.List;

import org.junit.jupiter.api.Test;

class ListingCommandApiInterceptorChainProviderTest {

    private final ListingCommandApiInterceptorChainProvider provider = new ListingCommandApiInterceptorChainProvider();

    @Test
    void addsTheReceivedInterceptorToTheCommandApiChain() {
        assertThat(provider.component(), is("COMMAND_API"));
        assertThat(provider.interceptorChainTypes(), contains(new InterceptorChainEntry(150, CommandReceivedInterceptor.class)));
    }

    @Test
    void itsPriorityDoesNotClashWithTheFrameworksCommandApiInterceptors() {
        // the framework merges providers by priority alone: a clash would silently drop one interceptor
        final List<Integer> frameworkPriorities = List.of(1, 2, 100, 3000, 4000, 5000);

        assertThat(ListingCommandApiInterceptorChainProvider.COMMAND_RECEIVED_PRIORITY, is(not(oneOf(frameworkPriorities.toArray()))));
    }
}
