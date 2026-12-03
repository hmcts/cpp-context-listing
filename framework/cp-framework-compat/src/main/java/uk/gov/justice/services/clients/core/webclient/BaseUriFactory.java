// From hmcts/cp-microservice-framework@release-17.104.0
// framework-generators/rest-client-core/src/main/java/uk/gov/justice/services/clients/core/webclient/BaseUriFactory.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.clients.core.webclient;

import uk.gov.justice.services.clients.core.EndpointDefinition;
import uk.gov.justice.services.common.rest.ServerPortProvider;

import java.util.Optional;

import jakarta.inject.Inject;
public class BaseUriFactory {

    @Inject
    MockServerPortProvider mockServerPortProvider;

    @Inject
    ServerPortProvider serverPortProvider;


    public String createBaseUri(final EndpointDefinition definition) {
        return definition.getBaseUri().replace(":8080", ":" + getPort(definition));
    }

    private String getPort(final EndpointDefinition definition) {

        final Optional<String> mockServerPort = mockServerPortProvider.getMockServerPort(definition);

        if (mockServerPort.isPresent()) {
            return mockServerPort.get();
        }

        return serverPortProvider.getDefaultPort();
    }
}
