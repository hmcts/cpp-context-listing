package uk.gov.moj.cpp.listing.common.service;

import static javax.ws.rs.core.HttpHeaders.ACCEPT;
import static javax.ws.rs.core.HttpHeaders.CONTENT_TYPE;
import static uk.gov.moj.cpp.listing.common.logging.LogFormat.compact;
import static uk.gov.moj.cpp.listing.common.logging.LogFormat.params;
import static uk.gov.moj.cpp.listing.common.logging.OutboundHeaders.correlationForLog;

import uk.gov.justice.services.common.configuration.Value;
import uk.gov.justice.services.common.converter.StringToJsonObjectConverter;
import uk.gov.justice.services.core.dispatcher.SystemUserProvider;
import uk.gov.moj.cpp.listing.common.logging.LogFormat;
import uk.gov.moj.cpp.listing.common.logging.OutboundHeaders;
import uk.gov.moj.cpp.listing.domain.exception.DataValidationException;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.json.Json;
import javax.json.JsonObject;
import javax.ws.rs.core.Response;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.http.HttpResponse;
import org.apache.http.HttpStatus;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SuppressWarnings({"squid:S1312", "squid:S2629", "squid:S6813"})
@ApplicationScoped
public class HearingSlotsService {
    private static final Logger LOGGER = LoggerFactory.getLogger(HearingSlotsService.class);

    public static final String HEARING_DATE = "hearingDate";
    private static final String HEARING_ID = "hearingId";

    private static final String HEARING_RESOURCE = "/hearingslots";
    private static final String SESSIONS_RESOURCE = "/sessions";
    private static final String HEARINGS_RESOURCE = "/hearings";
    private static final String VALIDATE_SESSION_AVAILABILITY_RESOURCE = "/validate-session-availability";
    private static final String COURTSCHEDULER_LIST_HEARING_IN_COURT_SESSIONS_RESOURCE = HEARINGS_RESOURCE;
    private static final String COURTSCHEDULER_LIST_HEARING_IN_COURT_SESSIONS = "application/vnd.courtscheduler.list.hearings-in-sessions+json";
    private static final String COURTSCHEDULER_GET_HEARING_SLOTS_TYPE = "application/vnd.courtscheduler.get.hearing.slots+json";
    private static final String COURTSCHEDULER_SEARCH_COURTSCHEDULES_BY_ID = "application/vnd.courtscheduler.search.court-schedules-by-id+json";
    private static final String COURTSCHEDULER_DELETE_HEARING_SLOTS_TYPE = "application/vnd.courtscheduler.release.sessions+json";
    private static final String COUTRT_SCHEDULER_HEARING_IDS = "application/vnd.courtscheduler.get.hearing.ids+json";
    private static final String COURTSCHEDULER_MAGS_SEARCH_BOOK = "application/vnd.courtscheduler.mags.search.and.book+json";
    private static final String COURTSCHEDULER_CROWN_SEARCH_BOOK = "application/vnd.courtscheduler.crown.search.and.book+json";
    private static final String COURTSCHEDULER_VALIDATE_SESSION_AVAILABILITY_TYPE = "application/vnd.courtscheduler.validate.session.availability+json";

    private static final String COURTSCHEDULER_MOVE_TO_PAST_DATE = "application/vnd.courtscheduler.move-hearing-to-past-date+json";

    public static final String COURTSCHEDULER_CHANGE_COURT_ROOM_MULTIDAY = "application/vnd.courtscheduler.change-court-room-for-multiday-hearing+json";

    /** Booking responses are small and are what an investigation needs: log them in full up to this size. */
    private static final int BOOKING_RESPONSE_MAX_LENGTH = 20_000;
    private static final String CPP_ACTION = "CPP-ACTION";
    private static final String CALL_FAILED = "<- {} {} failed: {}";
    private static final String CALL_FOR_HEARING_FAILED = "<- {} {} hearingId={} failed: {}";
    @Inject
    @Value(key = "courtscheduler.base.url", defaultValue = "http://localhost:8080/listingcourtscheduler-api/rest/courtscheduler")
    protected String baseUri;
    @Inject
    ObjectMapper objectMapper;
    @Inject
    SystemUserProvider systemUserProvider;
    @Inject
    StringToJsonObjectConverter stringToJsonObjectConverter;

    public Response search(final Map<String, String> params) {
        return query(HEARING_RESOURCE, COURTSCHEDULER_GET_HEARING_SLOTS_TYPE, params);
    }

    public Response validateSessionAvailability(final JsonObject payload) {
        return post(VALIDATE_SESSION_AVAILABILITY_RESOURCE, COURTSCHEDULER_VALIDATE_SESSION_AVAILABILITY_TYPE, payload, true);
    }

    public Response searchBookSlots(final Map<String, String> params) {
        return postSearchBook(COURTSCHEDULER_MAGS_SEARCH_BOOK, params);
    }

    public Response listHearingInCourtSessions(final Object payload) {
        final String action = toActionName(COURTSCHEDULER_LIST_HEARING_IN_COURT_SESSIONS);
        try {
            final String requestBody = this.objectMapper.writeValueAsString(payload);
            logRequest(action, null, requestBody);

            final HttpPost httpPost = new HttpPost(new URIBuilder(baseUri + COURTSCHEDULER_LIST_HEARING_IN_COURT_SESSIONS_RESOURCE).build());
            httpPost.addHeader(CONTENT_TYPE, COURTSCHEDULER_LIST_HEARING_IN_COURT_SESSIONS);
            OutboundHeaders.addTo(httpPost, getUserId().toString());
            httpPost.setEntity(new StringEntity(requestBody));

            final long start = System.nanoTime();
            final HttpResponse httpResponse = execute(httpPost);
            final int statusCode = httpResponse.getStatusLine().getStatusCode();
            final String entityBodyAsString = EntityUtils.toString(httpResponse.getEntity());
            logResponse(action, null, statusCode, isOk(httpResponse), start, entityBodyAsString, BOOKING_RESPONSE_MAX_LENGTH);

            if (isOk(httpResponse)) {
                return Response
                        .status(Response.Status.fromStatusCode(statusCode))
                        .entity(stringToJsonObjectConverter.convert(entityBodyAsString))
                        .build();
            } else {
                return Response
                        .status(Response.Status.fromStatusCode(statusCode))
                        .entity(entityBodyAsString)
                        .build();
            }
        } catch (URISyntaxException | IOException ex) {
            LOGGER.error(CALL_FAILED, action, correlationForLog(), ex.getMessage(), ex);
            return Response
                    .status(HttpStatus.SC_INTERNAL_SERVER_ERROR)
                    .entity(ex.getMessage())
                    .build();
        }
    }

    public Response getCourtSchedulesById(final Map<String, String> params) {
        return query(SESSIONS_RESOURCE, COURTSCHEDULER_SEARCH_COURTSCHEDULES_BY_ID, params);
    }

    public Response multiDaySearchAndBook(final Map<String, String> params) {
        return postSearchBook(COURTSCHEDULER_CROWN_SEARCH_BOOK, params);
    }

    public Response crownFallbackSearchAndBook(final Map<String, String> params) {
        return postSearchBook(COURTSCHEDULER_CROWN_SEARCH_BOOK, params);
    }

    public Response moveHearingToPastDate(final UUID hearingId, final JsonObject payload) {
        final String action = toActionName(COURTSCHEDULER_MOVE_TO_PAST_DATE);
        logRequest(action, hearingId, payload);

        try {
            final HttpPost httpPost = new HttpPost(new URL(baseUri + HEARINGS_RESOURCE + "/" + hearingId).toString());
            httpPost.addHeader(CONTENT_TYPE, COURTSCHEDULER_MOVE_TO_PAST_DATE);
            OutboundHeaders.addTo(httpPost, getUserId().toString());

            final StringEntity requestEntity = new StringEntity(payload.toString());
            httpPost.setEntity(requestEntity);

            final long start = System.nanoTime();
            final HttpResponse httpResponse = execute(httpPost);
            final int statusCode = httpResponse.getStatusLine().getStatusCode();
            final String entityBodyAsString = httpResponse.getEntity() == null ? "" : EntityUtils.toString(httpResponse.getEntity());
            logResponse(action, hearingId, statusCode, isOk(httpResponse), start, entityBodyAsString, BOOKING_RESPONSE_MAX_LENGTH);

            return Response
                    .status(statusCode)
                    .entity(entityBodyAsString.isBlank() ? null : stringToJsonObjectConverter.convert(entityBodyAsString))
                    .build();
        } catch (IOException ex) {
            LOGGER.error(CALL_FOR_HEARING_FAILED, action, correlationForLog(), hearingId, ex.getMessage(), ex);
            return Response
                    .status(HttpStatus.SC_INTERNAL_SERVER_ERROR)
                    .entity(ex.getMessage())
                    .build();
        }
    }

    public Response changeCourtRoomForMultidayHearing(final UUID hearingId, final JsonObject payload) {
        final String action = toActionName(COURTSCHEDULER_CHANGE_COURT_ROOM_MULTIDAY);
        logRequest(action, hearingId, payload);

        try {
            final HttpPost httpPost = new HttpPost(new URL(baseUri + HEARINGS_RESOURCE + "/" + hearingId).toString());
            httpPost.addHeader(CONTENT_TYPE, COURTSCHEDULER_CHANGE_COURT_ROOM_MULTIDAY);
            OutboundHeaders.addTo(httpPost, getUserId().toString());

            final StringEntity requestEntity = new StringEntity(payload.toString());
            httpPost.setEntity(requestEntity);

            final long start = System.nanoTime();
            final HttpResponse httpResponse = execute(httpPost);
            final int statusCode = httpResponse.getStatusLine().getStatusCode();
            final String entityBodyAsString = httpResponse.getEntity() == null ? "" : EntityUtils.toString(httpResponse.getEntity());
            logResponse(action, hearingId, statusCode, isOk(httpResponse), start, entityBodyAsString, BOOKING_RESPONSE_MAX_LENGTH);

            return Response
                    .status(statusCode)
                    .entity(entityBodyAsString.isBlank() ? null : stringToJsonObjectConverter.convert(entityBodyAsString))
                    .build();
        } catch (IOException ex) {
            LOGGER.error(CALL_FOR_HEARING_FAILED, action, correlationForLog(), hearingId, ex.getMessage(), ex);
            return Response
                    .status(HttpStatus.SC_INTERNAL_SERVER_ERROR)
                    .entity(ex.getMessage())
                    .build();
        }
    }

    public void delete(final UUID hearingId) {
        final String action = toActionName(COURTSCHEDULER_DELETE_HEARING_SLOTS_TYPE);
        logRequest(action, hearingId, null);

        try {
            final HttpDelete httpDelete = new HttpDelete(new URIBuilder(baseUri + SESSIONS_RESOURCE + "/" + hearingId).build());
            httpDelete.addHeader(CONTENT_TYPE, COURTSCHEDULER_DELETE_HEARING_SLOTS_TYPE);
            OutboundHeaders.addTo(httpDelete, getUserId().toString());

            final long start = System.nanoTime();
            final HttpResponse httpResponse = execute(httpDelete);
            logResponse(action, hearingId, httpResponse.getStatusLine().getStatusCode(), isAccepted(httpResponse), start, null, 0);

        } catch (URISyntaxException | IOException ex) {
            LOGGER.error(CALL_FOR_HEARING_FAILED, action, correlationForLog(), hearingId, ex.getMessage(), ex);
        }
    }

    public Response getCourtSchedulerHearingIds(final Map<String, String> params) {
        return query(HEARING_RESOURCE, COUTRT_SCHEDULER_HEARING_IDS, params);
    }

    private UUID getUserId() {
        return systemUserProvider.getContextSystemUserId().orElseThrow(() -> new IllegalStateException("contextSystemUserId missing!!!"));
    }

    static boolean isOk(HttpResponse httpResponse) {
        return httpResponse.getStatusLine().getStatusCode() == Response.Status.OK.getStatusCode();
    }

    private boolean isAccepted(HttpResponse httpResponse) {
        return httpResponse.getStatusLine().getStatusCode() == Response.Status.ACCEPTED.getStatusCode();
    }

    private static CloseableHttpResponse execute(final HttpRequestBase httpRequest) throws IOException {
        return HttpClientBuilder
                .create()
                .build()
                .execute(httpRequest);
    }

    private Response query(final String urlPath, final String acceptHeader, final Map<String, String> params) {
        if (params == null) {
            throw new DataValidationException("Params for search %s is null ....".formatted(acceptHeader));
        }

        final String action = toActionName(acceptHeader);
        if (LOGGER.isInfoEnabled()) {
            LOGGER.info("-> {} {} params={}", action, correlationForLog(), params(params));
        }

        try {
            final HttpGet httpGet = new HttpGet(new URL(baseUri + urlPath).toString());
            httpGet.addHeader(ACCEPT, acceptHeader);
            OutboundHeaders.addTo(httpGet, getUserId().toString());
            httpGet.addHeader(CPP_ACTION, action);

            final URIBuilder uriBuilder = new URIBuilder(httpGet.getURI());
            params.forEach(uriBuilder::addParameter);
            httpGet.setURI(uriBuilder.build());

            final long start = System.nanoTime();
            final HttpResponse httpResponse = execute(httpGet);
            final int statusCode = httpResponse.getStatusLine().getStatusCode();
            final String entityBodyAsString = EntityUtils.toString(httpResponse.getEntity());
            logResponse(action, params.get(HEARING_ID), statusCode, isOk(httpResponse), start, entityBodyAsString, LogFormat.DEFAULT_MAX_LENGTH);

            if (isOk(httpResponse)) {
                return Response
                        .status(Response.Status.fromStatusCode(statusCode))
                        .entity(stringToJsonObjectConverter.convert(entityBodyAsString))
                        .build();
            } else {
                return Response
                        .status(Response.Status.fromStatusCode(statusCode))
                        .entity(entityBodyAsString)
                        .build();
            }
        } catch (URISyntaxException | IOException ex) {
            LOGGER.error(CALL_FAILED, action, correlationForLog(), ex.getMessage(), ex);
            return Response
                    .status(HttpStatus.SC_INTERNAL_SERVER_ERROR)
                    .entity(ex.getMessage())
                    .build();
        }
    }

    private static String toActionName(final String mediaType) {
        return mediaType.replaceFirst("^application/vnd\\.", "").replaceFirst("\\+json$", "");
    }

    private Response post(final String urlPath, final String contentTypeHeader, final JsonObject payload, final boolean addAcceptJson) {
        if (payload == null || payload.isEmpty()) {
            throw new DataValidationException("Payload for %s is null or empty ....".formatted(contentTypeHeader));
        }
        final String action = toActionName(contentTypeHeader);
        logRequest(action, null, payload);
        try {
            final HttpPost httpPost = new HttpPost(new URIBuilder(baseUri + urlPath).build());
            httpPost.addHeader(CONTENT_TYPE, contentTypeHeader);
            if (addAcceptJson) {
                httpPost.addHeader(ACCEPT, "application/json");
            }
            OutboundHeaders.addTo(httpPost, getUserId().toString());
            httpPost.setEntity(new StringEntity(payload.toString()));
            return executeAndBuildResponse(httpPost, action, null);
        } catch (URISyntaxException | IOException ex) {
            LOGGER.error(CALL_FAILED, action, correlationForLog(), ex.getMessage(), ex);
            return Response
                    .status(HttpStatus.SC_INTERNAL_SERVER_ERROR)
                    .entity(ex.getMessage())
                    .build();
        }
    }


    /**
     * Posts a search-and-book request to /hearings/{hearingId} with a typed JSON body.
     * Extracts "hearingId" from params map for the path; builds the remaining params as a JSON body,
     * converting numeric fields (durationInMinutes) to numbers and boolean fields (isPolice) to booleans.
     *
     * <p>hearingId travels ONLY in the {@code /hearings/{hearingId}} path — the courtscheduler
     * crown/mags search-and-book request schemas are {@code additionalProperties:false} and no longer
     * carry hearingId, so it MUST be excluded from the body (courtscheduler's REST adapter injects it
     * from the path). Leaving it in the body triggers a 400 schema-validation rejection. This mirrors
     * {@link #moveHearingToPastDate} and {@link CourtSchedulerServiceAdapter#moveHearingToPastDate}.</p>
     */
    private Response postSearchBook(final String contentTypeHeader, final Map<String, String> params) {
        if (params == null) {
            throw new DataValidationException("Params for %s is null ....".formatted(contentTypeHeader));
        }
        final String hearingId = params.get(HEARING_ID);
        if (hearingId == null || hearingId.isBlank()) {
            throw new DataValidationException("hearingId missing from params for %s".formatted(contentTypeHeader));
        }

        final Map<String, String> bodyParams = new HashMap<>(params);
        bodyParams.remove(HEARING_ID);
        final JsonObject payload = buildTypedJsonBody(bodyParams);

        final String action = toActionName(contentTypeHeader);
        logRequest(action, hearingId, payload);

        try {
            final HttpPost httpPost = new HttpPost(new URIBuilder(baseUri + HEARINGS_RESOURCE + "/" + hearingId).build());
            httpPost.addHeader(CONTENT_TYPE, contentTypeHeader);
            OutboundHeaders.addTo(httpPost, getUserId().toString());
            httpPost.setEntity(new StringEntity(payload.toString()));
            return executeAndBuildResponse(httpPost, action, hearingId);
        } catch (URISyntaxException | IOException ex) {
            LOGGER.error(CALL_FOR_HEARING_FAILED, action, correlationForLog(), hearingId, ex.getMessage(), ex);
            return Response
                    .status(HttpStatus.SC_INTERNAL_SERVER_ERROR)
                    .entity(ex.getMessage())
                    .build();
        }
    }

    /**
     * Builds a typed JSON body from a params map. Converts "durationInMinutes" values to JSON numbers
     * and "isPolice" values to JSON booleans; all other entries are added as strings.
     * Null values are silently omitted.
     */
    static JsonObject buildTypedJsonBody(final Map<String, String> params) {
        final javax.json.JsonObjectBuilder bodyBuilder = Json.createObjectBuilder();
        params.forEach((key, value) -> {
            if (value == null) {
                return;
            }
            if ("durationInMinutes".equals(key)) {
                try {
                    bodyBuilder.add(key, Integer.parseInt(value));
                } catch (NumberFormatException e) {
                    bodyBuilder.add(key, value);
                }
            } else if ("isPolice".equals(key)) {
                bodyBuilder.add(key, Boolean.parseBoolean(value));
            } else {
                bodyBuilder.add(key, value);
            }
        });
        return bodyBuilder.build();
    }

    /**
     * Executes an already-configured HTTP request and builds a JAX-RS Response from the outcome.
     * Logs the response on one line: INFO on success, ERROR otherwise. On IOException or URISyntaxException
     * the caller's catch block handles the 500 — this method only handles the execute + response
     * building path (no try/catch here).
     */
    private Response executeAndBuildResponse(final HttpRequestBase request, final String action, final Object hearingId)
            throws IOException {
        final long start = System.nanoTime();
        final HttpResponse httpResponse = execute(request);
        final String responseBody = httpResponse.getEntity() == null ? "" : EntityUtils.toString(httpResponse.getEntity());
        final Object entity = responseBody == null || responseBody.isBlank()
                ? Json.createObjectBuilder().build()
                : stringToJsonObjectConverter.convert(responseBody);

        final int statusCode = httpResponse.getStatusLine().getStatusCode();
        logResponse(action, hearingId, statusCode, isOk(httpResponse), start, responseBody, BOOKING_RESPONSE_MAX_LENGTH);
        return Response
                .status(statusCode)
                .entity(entity)
                .build();
    }

    /**
     * {@code -> <action> correlationId=<id> [hearingId=<id>] request=<compact json>}
     */
    private static void logRequest(final String action, final Object hearingId, final Object request) {
        if (LOGGER.isInfoEnabled()) {
            LOGGER.info("-> {} {}{} request={}", action, correlationForLog(), hearingIdForLog(hearingId), compact(request, BOOKING_RESPONSE_MAX_LENGTH));
        }
    }

    /**
     * {@code <- <action> status=<n> correlationId=<id> [hearingId=<id>] tookMs=<n> response=<compact json>},
     * at INFO when the call succeeded and ERROR when it did not.
     */
    private static void logResponse(final String action, final Object hearingId, final int statusCode, final boolean succeeded,
                                    final long startNanos, final String responseBody, final int maxLength) {
        final long tookMs = (System.nanoTime() - startNanos) / 1_000_000;
        if (succeeded) {
            if (LOGGER.isInfoEnabled()) {
                LOGGER.info("<- {} status={} {}{} tookMs={} response={}", action, statusCode, correlationForLog(), hearingIdForLog(hearingId), tookMs,
                        responseForLog(responseBody, maxLength));
            }
        } else {
            LOGGER.error("<- {} status={} {}{} tookMs={} response={}", action, statusCode, correlationForLog(), hearingIdForLog(hearingId), tookMs,
                    responseForLog(responseBody, maxLength));
        }
    }

    private static String responseForLog(final String responseBody, final int maxLength) {
        return maxLength > 0 ? compact(responseBody, maxLength) : "-";
    }

    private static String hearingIdForLog(final Object hearingId) {
        return hearingId == null ? "" : " hearingId=" + hearingId;
    }
}
