package uk.gov.moj.cpp.listing.common.service;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.justice.services.test.utils.core.reflection.ReflectionUtil.setField;

import uk.gov.justice.services.common.converter.StringToJsonObjectConverter;
import uk.gov.justice.services.core.dispatcher.SystemUserProvider;
import uk.gov.moj.cpp.listing.domain.exception.DataValidationException;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.json.JsonObject;
import javax.ws.rs.core.Response;

import org.apache.http.StatusLine;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;

@ExtendWith(MockitoExtension.class)
class ProvisionalBookingServiceTest {

    private static final String BASE_URI = "http://test-uri";
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String CLIENT_CORRELATION_ID = "c0ffee00-1234-4abc-8def-0123456789ab";
    private static final String REQUEST_ID = "0b6d1f3a-6a8e-4d4b-9b0e-1c2d3e4f5a6b";
    private static final Map<String, String> PARAMS = Map.of("bookingId", "booking-1");

    @Mock
    private SystemUserProvider systemUserProvider;
    @Mock
    private StringToJsonObjectConverter stringToJsonObjectConverter;
    @Mock
    private HttpClientBuilder httpClientBuilder;
    @Mock
    private CloseableHttpClient httpClient;
    @Mock
    private CloseableHttpResponse httpResponse;
    @Mock
    private StatusLine statusLine;
    @Mock
    private JsonObject converted;
    @Captor
    private ArgumentCaptor<HttpGet> httpGetCaptor;

    @InjectMocks
    private ProvisionalBookingService provisionalBookingService;

    @BeforeEach
    void setUp() {
        setField(provisionalBookingService, "baseUri", BASE_URI);
    }

    private static MockedStatic<MDC> handlingRequestWithClientCorrelationId() {
        final MockedStatic<MDC> mdc = Mockito.mockStatic(MDC.class);
        mdc.when(() -> MDC.get("frameworkRequestData")).thenReturn("{\"metadata\":{\"id\":\"" + REQUEST_ID
                + "\",\"correlation\":{\"client\":\"" + CLIENT_CORRELATION_ID + "\"}}}");
        return mdc;
    }

    private MockedStatic<HttpClientBuilder> courtschedulerResponds(final int statusCode) throws IOException {
        final MockedStatic<HttpClientBuilder> builder = Mockito.mockStatic(HttpClientBuilder.class);
        builder.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
        when(httpClientBuilder.build()).thenReturn(httpClient);
        when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
        when(httpResponse.getStatusLine()).thenReturn(statusLine);
        when(statusLine.getStatusCode()).thenReturn(statusCode);
        return builder;
    }

    @Test
    void rejectsMissingParams() {
        assertThrows(DataValidationException.class, () -> provisionalBookingService.getSlots(null));
    }

    @Test
    void returnsTheBookingAndSendsTheIncomingRequestsCorrelationHeaders() throws Exception {
        when(systemUserProvider.getContextSystemUserId()).thenReturn(Optional.of(USER_ID));
        try (MockedStatic<MDC> mdc = handlingRequestWithClientCorrelationId();
             MockedStatic<HttpClientBuilder> builder = courtschedulerResponds(200)) {
            when(httpResponse.getEntity()).thenReturn(new StringEntity("{\"bookingId\":\"booking-1\"}"));
            when(stringToJsonObjectConverter.convert("{\"bookingId\":\"booking-1\"}")).thenReturn(converted);

            final Response response = provisionalBookingService.getSlots(PARAMS);

            assertThat(response.getStatus(), is(200));
            assertThat(response.getEntity(), is(converted));
            verify(httpClient).execute(httpGetCaptor.capture());
            final HttpGet sent = httpGetCaptor.getValue();
            assertThat(sent.getURI().toString(), is(BASE_URI + "/unconfirmedBooking?bookingId=booking-1"));
            assertThat(sent.getFirstHeader("Accept").getValue(), is(ProvisionalBookingService.COURTSCHEDULER_GET_UNCONFIRMED_BOOKING_TYPE));
            assertThat(sent.getFirstHeader("CJSCPPUID").getValue(), is(USER_ID.toString()));
            assertThat(sent.getFirstHeader("CPPCLIENTCORRELATIONID").getValue(), is(CLIENT_CORRELATION_ID));
            assertThat(sent.getFirstHeader("CPPCAUSATION").getValue(), is(REQUEST_ID));
        }
    }

    @Test
    void returns500WhenCourtschedulerFails() throws Exception {
        when(systemUserProvider.getContextSystemUserId()).thenReturn(Optional.of(USER_ID));
        try (MockedStatic<HttpClientBuilder> builder = courtschedulerResponds(404)) {

            final Response response = provisionalBookingService.getSlots(PARAMS);

            assertThat(response.getStatus(), is(500));
        }
    }

    @Test
    void returns500WhenCourtschedulerCannotBeReached() throws Exception {
        when(systemUserProvider.getContextSystemUserId()).thenReturn(Optional.of(USER_ID));
        try (MockedStatic<HttpClientBuilder> builder = Mockito.mockStatic(HttpClientBuilder.class)) {
            builder.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenThrow(new IOException("Connection refused"));

            final Response response = provisionalBookingService.getSlots(PARAMS);

            assertThat(response.getStatus(), is(500));
            assertThat((String) response.getEntity(), containsString("Connection refused"));
        }
    }

    @Test
    void failsWhenThereIsNoSystemUser() {
        when(systemUserProvider.getContextSystemUserId()).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> provisionalBookingService.getSlots(PARAMS));
    }
}
