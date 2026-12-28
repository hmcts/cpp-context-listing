package uk.gov.moj.cpp.listing.command.api.service;

import static javax.ws.rs.core.HttpHeaders.ACCEPT;
import static uk.gov.moj.cpp.listing.common.logging.LogFormat.compact;
import static uk.gov.moj.cpp.listing.common.logging.LogFormat.params;
import static uk.gov.moj.cpp.listing.common.logging.OutboundHeaders.correlationForLog;

import uk.gov.justice.services.common.configuration.Value;
import uk.gov.justice.services.common.converter.JsonObjectToObjectConverter;
import uk.gov.justice.services.common.converter.ObjectToJsonObjectConverter;
import uk.gov.justice.services.common.converter.StringToJsonObjectConverter;
import uk.gov.justice.services.core.dispatcher.SystemUserProvider;
import uk.gov.moj.cpp.listing.common.logging.OutboundHeaders;
import uk.gov.moj.cpp.listing.common.service.ProvisionalBookingService;
import uk.gov.moj.cpp.listing.domain.CourtSchedule;
import uk.gov.moj.cpp.listing.domain.exception.DataValidationException;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.json.JsonArray;
import javax.json.JsonObject;
import javax.ws.rs.core.Response;

import org.apache.http.HttpResponse;
import org.apache.http.HttpStatus;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SuppressWarnings({"squid:S1312", "squid:S2629", "squid:S6813"})
@ApplicationScoped
public class CourtSchedulerService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CourtSchedulerService.class);
    private static final String COURTSCHEDULES_RESOURCE = "/courtschedule/search.court-schedules-by-id";
    private static final String COURTSCHEDULER_SEARCH_COURTSCHEDULES_BY_ID = "application/vnd.courtscheduler.search.courtschedules.by.id+json";

    @Inject
    @Value(key = "courtscheduler.base.url", defaultValue = "http://localhost:8080/listingcourtscheduler-api/rest/courtscheduler")
    protected String baseUri;
    @Inject
    SystemUserProvider systemUserProvider;
    @Inject
    StringToJsonObjectConverter stringToJsonObjectConverter;
    @Inject
    ProvisionalBookingService provisionalBookingService;
    @Inject
    private JsonObjectToObjectConverter jsonObjectConverter;

    @Inject
    private ObjectToJsonObjectConverter objectToJsonObjectConverter;


    public Response getCourtSchedulesById(final Map<String, String> params) {
        if (params == null) {
            throw new DataValidationException("Params for CourtSchedules by id are null ....");
        }
        final String action = "courtscheduler.search.court-schedules-by-id";
        if (LOGGER.isInfoEnabled()) {
            LOGGER.info("-> {} {} params={}", action, correlationForLog(), params(params));
        }

        try {
            final HttpGet httpGet = new HttpGet(new URL(baseUri + COURTSCHEDULES_RESOURCE).toString());
            httpGet.addHeader(ACCEPT, COURTSCHEDULER_SEARCH_COURTSCHEDULES_BY_ID);
            OutboundHeaders.addTo(httpGet, getUserId().toString());

            final URIBuilder uriBuilder = new URIBuilder(httpGet.getURI());
            params.forEach(uriBuilder::addParameter);
            httpGet.setURI(uriBuilder.build());

            final long start = System.nanoTime();
            final HttpResponse httpResponse = execute(httpGet);
            final int statusCode = httpResponse.getStatusLine().getStatusCode();
            final String body = EntityUtils.toString(httpResponse.getEntity());
            final long tookMs = (System.nanoTime() - start) / 1_000_000;

            if (isOk(httpResponse)) {
                if (LOGGER.isInfoEnabled()) {
                    LOGGER.info("<- {} status={} {} tookMs={} response={}", action, statusCode, correlationForLog(), tookMs, compact(body));
                }
                return Response
                        .status(Response.Status.fromStatusCode(statusCode))
                        .entity(stringToJsonObjectConverter.convert(body))
                        .build();
            } else {
                LOGGER.error("<- {} status={} {} tookMs={} response={}", action, statusCode, correlationForLog(), tookMs, compact(body));
                return Response
                        .status(Response.Status.fromStatusCode(statusCode))
                        .entity(body)
                        .build();
            }
        } catch (URISyntaxException | IOException ex) {
            LOGGER.error("<- {} {} failed: {}", action, correlationForLog(), ex.getMessage(), ex);
            return Response
                    .status(HttpStatus.SC_INTERNAL_SERVER_ERROR)
                    .entity(ex.getMessage())
                    .build();
        }
    }

    private UUID getUserId() {
        return systemUserProvider.getContextSystemUserId().orElseThrow(() -> new IllegalStateException("contextSystemUserId missing!!!"));
    }

    private boolean isOk(HttpResponse httpResponse) {
        return httpResponse.getStatusLine().getStatusCode() == Response.Status.OK.getStatusCode();
    }

    private static CloseableHttpResponse execute(final HttpRequestBase httpRequest) throws IOException {
        return HttpClientBuilder
                .create()
                .build()
                .execute(httpRequest);
    }

    /**
     * The sessions courtscheduler holds under this booking id. An empty list is courtscheduler's own
     * answer that it holds none: it answers an unknown booking id with 200 and no slots.
     *
     * @throws CourtSchedulerUnavailableException when courtscheduler gave no answer at all, so the
     *                                            listing fails and is retried instead of being treated
     *                                            as a booking that is gone
     */
    public List<CourtSchedule> getCourtSchedulesByProvisionalBookingId(final String bookingId) {
        final Map<String, String> paramsMap = new HashMap<>();
        paramsMap.put("bookingIds", bookingId);
        final Response slotsResponse = provisionalBookingService.getSlots(paramsMap);
        final List<CourtSchedule> courtScheduleList = new ArrayList<>();

        // Only a 200 is an answer. ProvisionalBookingService reports any other status, a timeout or
        // no connection as a 500, and none of those says the booking is gone. Reading them as "no
        // booking" logged [LISTING-LOST] during a courtscheduler outage, for hearings a retry would
        // have listed.
        if (slotsResponse == null || HttpStatus.SC_OK != slotsResponse.getStatus()) {
            final Object status = slotsResponse == null ? "no response" : slotsResponse.getStatus();
            LOGGER.error("courtscheduler did not answer the lookup of booking {} (status {}); failing so the listing is retried",
                    bookingId, status);
            throw new CourtSchedulerUnavailableException(
                    "courtscheduler did not answer the lookup of booking " + bookingId + " (status " + status + ")");
        }

        final JsonObject resultJson = objectToJsonObjectConverter.convert(slotsResponse.getEntity());
        if (resultJson == null) {
            return courtScheduleList;
        }

        final JsonArray provisionalSlots = resultJson.getJsonArray("provisionalSlots");
        if (provisionalSlots == null) {
            return courtScheduleList;
        }

        for (int i = 0; i < provisionalSlots.size(); i++) {
            courtScheduleList.add(jsonObjectConverter.convert(provisionalSlots.getJsonObject(i), CourtSchedule.class));
        }
        return courtScheduleList;
    }

}
