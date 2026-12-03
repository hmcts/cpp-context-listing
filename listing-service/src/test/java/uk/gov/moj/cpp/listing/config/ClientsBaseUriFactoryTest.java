package uk.gov.moj.cpp.listing.config;

import static java.util.Collections.emptySet;
import static java.util.Optional.empty;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.util.ReflectionTestUtils.setField;

import uk.gov.justice.services.clients.core.EndpointDefinition;
import uk.gov.justice.services.clients.core.webclient.MockServerPortProvider;
import uk.gov.justice.services.common.rest.ServerPortProvider;

import org.junit.jupiter.api.Test;

/**
 * Where the generated clients send their calls: {@code listing.clients.host} replaces {@code localhost} in the
 * generated base URI, after the framework has swapped the port (doc/DESIGN.md §8).
 */
class ClientsBaseUriFactoryTest {

    private static final EndpointDefinition REFERENCEDATA = new EndpointDefinition(
            "http://localhost:8080/referencedata-query-api/query/api/rest/referencedata",
            "/organisation-units/{id}", emptySet(), emptySet(), "application/vnd.referencedata.query.organisation-unit+json");

    @Test
    void localhostByDefaultAsOnWildFly() {
        assertThat(factory("localhost", "8080").createBaseUri(REFERENCEDATA),
                is("http://localhost:8080/referencedata-query-api/query/api/rest/referencedata"));
    }

    @Test
    void theConfiguredHostAndPortReplaceLocalhost8080() {
        assertThat(factory("steccm46-internal.ingress01.ste.nl.cjscp.org.uk", "8080").createBaseUri(REFERENCEDATA),
                is("http://steccm46-internal.ingress01.ste.nl.cjscp.org.uk:8080/referencedata-query-api/query/api/rest/referencedata"));
        assertThat(factory("127.0.0.1", "18080").createBaseUri(REFERENCEDATA),
                is("http://127.0.0.1:18080/referencedata-query-api/query/api/rest/referencedata"));
    }

    private static FrameworkRuntimeConfiguration.ClientsBaseUriFactory factory(final String host, final String port) {
        final MockServerPortProvider mockServerPortProvider = mock(MockServerPortProvider.class);
        when(mockServerPortProvider.getMockServerPort(REFERENCEDATA)).thenReturn(empty());
        final ServerPortProvider serverPortProvider = () -> port;
        final FrameworkRuntimeConfiguration.ClientsBaseUriFactory factory = new FrameworkRuntimeConfiguration.ClientsBaseUriFactory(host);
        setField(factory, "mockServerPortProvider", mockServerPortProvider);
        setField(factory, "serverPortProvider", serverPortProvider);
        return factory;
    }
}
