// From hmcts/cp-microservice-framework@release-17.104.0
// framework-generators/rest-client-core/src/main/java/uk/gov/justice/services/clients/core/webclient/ContextMatcher.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.clients.core.webclient;

import uk.gov.justice.services.clients.core.EndpointDefinition;
import uk.gov.justice.services.common.configuration.ServiceContextNameProvider;

import jakarta.inject.Inject;
public class ContextMatcher {

    public static final int SERVICE_NAME_POSITION = 0;
    public static final int WEB_CONTEXT_POSITION = 3;

    @Inject
    // was the JNDI-backed implementation; any ServiceContextNameProvider (its interface) gives the same value
    ServiceContextNameProvider contextNameProvider;

    public boolean isSameContext(final EndpointDefinition definition) {
        final String currentServiceName = extractServiceFromContext(contextNameProvider.getServiceContextName());
        final String remoteServiceName = extractServiceFromContext(extractContextFromUri(definition.getBaseUri()));
        return currentServiceName.equals(remoteServiceName);
    }

    private String extractServiceFromContext(final String contextName) {
        return contextName.split("-")[SERVICE_NAME_POSITION];
    }

    private String extractContextFromUri(final String baseUri) {
        return baseUri.split("/")[WEB_CONTEXT_POSITION];
    }

}
