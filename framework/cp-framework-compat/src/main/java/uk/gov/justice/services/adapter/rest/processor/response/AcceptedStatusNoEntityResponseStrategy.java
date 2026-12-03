// From hmcts/cp-microservice-framework@release-17.104.0
// framework-generators/rest-adapter-core/src/main/java/uk/gov/justice/services/adapter/rest/processor/response/AcceptedStatusNoEntityResponseStrategy.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.adapter.rest.processor.response;

import static jakarta.ws.rs.core.Response.Status.ACCEPTED;
import static jakarta.ws.rs.core.Response.status;
import static uk.gov.justice.services.adapter.rest.processor.response.ResponseStrategies.ACCEPTED_STATUS_NO_ENTITY_RESPONSE_STRATEGY;

import uk.gov.justice.services.messaging.JsonEnvelope;

import java.util.Optional;

import jakarta.inject.Named;
import jakarta.ws.rs.core.Response;
@Named(ACCEPTED_STATUS_NO_ENTITY_RESPONSE_STRATEGY)
public class AcceptedStatusNoEntityResponseStrategy implements ResponseStrategy {

    /**
     * Create {@link Response} with Accepted status, with no entity payload.
     *
     * @param action the action being processed
     * @param result the resulting JsonEnvelope
     * @return the {@link Response} to return from the REST call
     */
    @Override
    public Response responseFor(final String action, final Optional<JsonEnvelope> result) {
        return status(ACCEPTED).build();
    }
}