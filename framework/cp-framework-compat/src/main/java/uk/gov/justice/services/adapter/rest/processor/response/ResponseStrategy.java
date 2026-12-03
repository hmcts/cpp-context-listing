// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-rest-adapter/src/main/java/uk/gov/justice/services/adapter/rest/processor/response/ResponseStrategy.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.adapter.rest.processor.response;

import uk.gov.justice.services.messaging.JsonEnvelope;

import java.util.Optional;

import jakarta.ws.rs.core.Response;

@FunctionalInterface
public interface ResponseStrategy {

    Response responseFor(final String action, final Optional<JsonEnvelope> result);
}
