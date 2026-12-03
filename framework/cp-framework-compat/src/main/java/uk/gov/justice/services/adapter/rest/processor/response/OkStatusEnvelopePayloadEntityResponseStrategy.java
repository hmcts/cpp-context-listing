// From hmcts/cp-microservice-framework@release-17.104.0
// framework-generators/rest-adapter-core/src/main/java/uk/gov/justice/services/adapter/rest/processor/response/OkStatusEnvelopePayloadEntityResponseStrategy.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.adapter.rest.processor.response;

import static jakarta.ws.rs.core.Response.Status.OK;
import static jakarta.ws.rs.core.Response.status;
import static uk.gov.justice.services.adapter.rest.processor.response.ResponseStrategies.OK_STATUS_ENVELOPE_PAYLOAD_ENTITY_RESPONSE_STRATEGY;
import static uk.gov.justice.services.common.http.HeaderConstants.ID;

import uk.gov.justice.services.messaging.JsonEnvelope;

import java.util.Optional;

import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.core.Response;
@Named(OK_STATUS_ENVELOPE_PAYLOAD_ENTITY_RESPONSE_STRATEGY)
public class OkStatusEnvelopePayloadEntityResponseStrategy implements ResponseStrategy {

    @Inject
    ResponseStrategyHelper responseStrategyHelper;

    /**
     * Uses the {@link ResponseStrategyHelper} to process the result JsonEnvelope into the
     * appropriate Http {@link Response}.  On OK status response, creates {@link Response} with a
     * status of OK, adds the metadata id of the result JsonEnvelope to the header as CCPID and adds
     * the payload of the result JsonEnvelope as the response entity.
     *
     * @param action the action being processed
     * @param result the resulting JsonEnvelope
     * @return the {@link Response} to return from the REST call
     */
    @Override
    public Response responseFor(final String action, final Optional<JsonEnvelope> result) {
        return responseStrategyHelper.responseFor(action, result,
                jsonEnvelope -> status(OK)
                        .header(ID, jsonEnvelope.metadata().id())
                        .entity(jsonEnvelope.payloadAsJsonObject())
                        .build());
    }
}