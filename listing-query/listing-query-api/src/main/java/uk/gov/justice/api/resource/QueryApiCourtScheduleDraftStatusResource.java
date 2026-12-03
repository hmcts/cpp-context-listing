package uk.gov.justice.api.resource;

import jakarta.json.JsonObject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;

@Path("courtScheduleDraftStatus")
public interface QueryApiCourtScheduleDraftStatusResource {

    @POST
    @Consumes("application/vnd.listing.query.court.schedule.draft.status+json")
    @Produces({
            "application/vnd.listing.query.court.schedule.draft.status.response+json",
            "application/json"
    })
    Response checkDraftStatus(JsonObject requestPayload);
}
