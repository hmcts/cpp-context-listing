package uk.gov.justice.api.resource;

import jakarta.json.JsonObject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;

@Path("sessionAvailabilityValidation")
public interface QueryApiSessionAvailabilityValidationResource {

    @POST
    @Consumes("application/vnd.listing.validate.session.availability+json")
    @Produces({
            "application/vnd.listing.validate.session.availability.response+json",
            "application/json"
    })
    Response validateSessionAvailability(JsonObject requestPayload);
}
