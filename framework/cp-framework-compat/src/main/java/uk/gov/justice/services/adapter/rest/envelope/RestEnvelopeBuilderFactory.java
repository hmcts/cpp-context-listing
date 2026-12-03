// From hmcts/cp-microservice-framework@release-17.104.0
// framework-generators/rest-adapter-core/src/main/java/uk/gov/justice/services/adapter/rest/envelope/RestEnvelopeBuilderFactory.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.adapter.rest.envelope;

import java.util.UUID;

/**
 * Factory for generating {@link RestEnvelopeBuilder} objects.
 */
public class RestEnvelopeBuilderFactory {

    public RestEnvelopeBuilder builder() {
        return new RestEnvelopeBuilder(UUID.randomUUID());
    }
}
