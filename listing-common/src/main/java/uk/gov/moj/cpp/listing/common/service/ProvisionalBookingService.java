package uk.gov.moj.cpp.listing.common.service;

import static javax.ws.rs.core.HttpHeaders.ACCEPT;
import static uk.gov.moj.cpp.listing.common.logging.LogFormat.compact;
import static uk.gov.moj.cpp.listing.common.logging.LogFormat.params;
import static uk.gov.moj.cpp.listing.common.logging.OutboundHeaders.correlationForLog;

import uk.gov.justice.services.common.configuration.Value;
import uk.gov.justice.services.common.converter.StringToJsonObjectConverter;
import uk.gov.justice.services.core.dispatcher.SystemUserProvider;
import uk.gov.moj.cpp.listing.common.logging.OutboundHeaders;
import uk.gov.moj.cpp.listing.domain.exception.DataValidationException;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Map;
import java.util.UUID;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.ws.rs.core.Response;

import org.apache.http.HttpResponse;
import org.apache.http.HttpStatus;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ApplicationScoped
public class ProvisionalBookingService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProvisionalBookingService.class);
    private static final String UNCONFIRMED_RESOURCE = "/unconfirmedBooking";
    public static final String COURTSCHEDULER_GET_UNCONFIRMED_BOOKING_TYPE = "application/vnd.courtscheduler.get.unconfirmed.booking+json";
    @Inject
    @Value(key = "courtscheduler.base.url", defaultValue = "http://localhost:8080/listingcourtscheduler-api/rest/courtscheduler")
    private String baseUri;
    @Inject
    SystemUserProvider systemUserProvider;
    @Inject
    StringToJsonObjectConverter stringToJsonObjectConverter;

    public Response getSlots(final Map<String, String> params) {

        if(params == null) {
            throw new DataValidationException("Params for search ProvisionalSlots is null ....");
        }
        final String action = "courtscheduler.get.unconfirmed.booking";
        final String correlation = correlationForLog();
        if (LOGGER.isInfoEnabled()) {
            LOGGER.info("-> {} {} params={}", action, correlation, params(params));
        }

        try {
            final HttpGet httpGet = new HttpGet(new URL(baseUri + UNCONFIRMED_RESOURCE).toString());
            httpGet.addHeader(ACCEPT, COURTSCHEDULER_GET_UNCONFIRMED_BOOKING_TYPE);
            OutboundHeaders.addTo(httpGet, getUserId().toString());

            final URIBuilder uriBuilder = new URIBuilder(httpGet.getURI());
            params.forEach(uriBuilder::addParameter);
            httpGet.setURI(uriBuilder.build());

            final long start = System.nanoTime();
            final HttpResponse httpResponse =  HttpClientBuilder
                    .create()
                    .build()
                    .execute(httpGet);
            final int statusCode = httpResponse.getStatusLine().getStatusCode();
            final long tookMs = (System.nanoTime() - start) / 1_000_000;

            if (statusCode == Response.Status.OK.getStatusCode()) {
                final String body = EntityUtils.toString(httpResponse.getEntity());
                if (LOGGER.isInfoEnabled()) {
                    LOGGER.info("<- {} status={} {} tookMs={} response={}", action, statusCode, correlation, tookMs, compact(body));
                }
                return Response
                        .status(HttpStatus.SC_OK)
                        .entity(stringToJsonObjectConverter.convert(body))
                        .build();
            } else {
                LOGGER.error("<- {} status={} {} tookMs={}", action, statusCode, correlation, tookMs);
                return Response
                        .status(HttpStatus.SC_INTERNAL_SERVER_ERROR)
                        .entity(httpResponse.getEntity())
                        .build();
            }
        } catch (URISyntaxException | IOException ex) {
            LOGGER.error("<- {} {} failed", action, correlation, ex);
            return Response
                    .status(HttpStatus.SC_INTERNAL_SERVER_ERROR)
                    .entity(ex.getMessage())
                    .build();
        }
    }

    private UUID getUserId() {
        return systemUserProvider.getContextSystemUserId().orElseThrow(() -> new IllegalStateException("contextSystemUserId missing!!!"));
    }
}
