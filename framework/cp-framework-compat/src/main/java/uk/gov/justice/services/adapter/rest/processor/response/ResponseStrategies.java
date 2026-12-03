// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-rest-adapter/src/main/java/uk/gov/justice/services/adapter/rest/processor/response/ResponseStrategies.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.adapter.rest.processor.response;

import jakarta.ws.rs.core.Response;

/**
 * Named response strategies for REST generator
 */
final public class ResponseStrategies {

    /**
     * Strategy to return a {@link Response} with Accepted status, with no entity payload.
     */
    public static final String ACCEPTED_STATUS_NO_ENTITY_RESPONSE_STRATEGY = "AcceptedStatusNoEntityResponseStrategy";

    /**
     * Strategy to return a {@link Response} with Accepted status, with resulting JsonEnvelope
     * payload as the returned entity.
     */
    public static final String ACCEPTED_STATUS_ENVELOPE_ENTITY_RESPONSE_STRATEGY = "AcceptedStatusEnvelopeEntityResponseStrategy";

    /**
     * Strategy to return a {@link Response} with OK status, with resulting JsonEnvelope as the
     * returned entity.
     */
    public static final String OK_STATUS_ENVELOPE_ENTITY_RESPONSE_STRATEGY = "OkStatusEnvelopeEntityResponseStrategy";

    /**
     * Strategy to return a {@link Response} with OK status, with resulting JsonEnvelope
     * payload as the returned entity.
     */
    public static final String OK_STATUS_ENVELOPE_PAYLOAD_ENTITY_RESPONSE_STRATEGY = "OkStatusEnvelopePayloadEntityResponseStrategy";

    /**
     * Strategy to return a {@link Response} with OK status, with resulting InputStream
     * payload, containing file content fetched from file service, as the returned entity.
     */
    public static final String FILE_STREAM_RETURNING_RESPONSE_STRATEGY = "FileStreamReturningResponseStrategy";

    private ResponseStrategies() {
    }
}