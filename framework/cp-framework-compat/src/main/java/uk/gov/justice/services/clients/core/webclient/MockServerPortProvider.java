// From hmcts/cp-microservice-framework@release-17.104.0
// framework-generators/rest-client-core/src/main/java/uk/gov/justice/services/clients/core/webclient/MockServerPortProvider.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.clients.core.webclient;

import static java.util.Optional.empty;
import static java.util.Optional.ofNullable;

import uk.gov.justice.services.clients.core.EndpointDefinition;

import java.util.Optional;

import jakarta.inject.Inject;
public class MockServerPortProvider {

    static final String MOCK_SERVER_PORT = "mock.server.port";

    @Inject
    ContextMatcher contextMatcher;

    public Optional<String> getMockServerPort(EndpointDefinition endpointDefinition) {

        final Optional<String> mockServerPort = ofNullable(System.getProperty(MOCK_SERVER_PORT));

        if (mockServerPort.isPresent() && contextMatcher.isSameContext(endpointDefinition)) {
            return empty();
        }

        return mockServerPort;
    }
}
