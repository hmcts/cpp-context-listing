package uk.gov.moj.cpp.listing.command.api.service;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import uk.gov.justice.services.common.converter.JsonObjectToObjectConverter;
import uk.gov.justice.services.common.converter.ObjectToJsonObjectConverter;
import uk.gov.justice.services.common.converter.StringToJsonObjectConverter;
import uk.gov.justice.services.core.dispatcher.SystemUserProvider;
import uk.gov.moj.cpp.listing.common.service.ProvisionalBookingService;
import uk.gov.moj.cpp.listing.domain.CourtSchedule;
import uk.gov.moj.cpp.listing.domain.exception.DataValidationException;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.json.Json;
import javax.json.JsonObject;
import javax.ws.rs.core.Response;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.http.HttpStatus;
import org.apache.http.StatusLine;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.util.EntityUtils;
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
class CourtSchedulerServiceTest {

    private static final String BASE_URI = "http://test-uri";
    private static final String COURTSCHEDULES_RESOURCE = "/courtschedule/search.court-schedules-by-id";
    private static final UUID TEST_USER_ID = UUID.randomUUID();

    @Mock
    private ObjectMapper objectMapper;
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
    private ProvisionalBookingService provisionalBookingService;
    @Mock
    private ObjectToJsonObjectConverter objectToJsonObjectConverter;
    @Mock
    private JsonObjectToObjectConverter jsonObjectToObjectConverter;
    @Captor
    private ArgumentCaptor<HttpGet> httpGetCaptor;

    @InjectMocks
    private CourtSchedulerService courtSchedulerService;

    @BeforeEach
    void setUp() {
        courtSchedulerService.baseUri = BASE_URI;
    }

    @Test
    void getCourtSchedulesByIdSendsTheIncomingRequestsCorrelationHeaders() throws Exception {
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        // the framework puts the incoming request's metadata in the MDC; mocked as tests have no SLF4J binding
        try (MockedStatic<MDC> mdc = Mockito.mockStatic(MDC.class);
             MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class);
             MockedStatic<EntityUtils> entityUtilsMockedStatic = Mockito.mockStatic(EntityUtils.class)) {
            mdc.when(() -> MDC.get("frameworkRequestData")).thenReturn("{\"metadata\":{\"id\":\"0b6d1f3a-6a8e-4d4b-9b0e-1c2d3e4f5a6b\","
                    + "\"correlation\":{\"client\":\"c0ffee00-1234-4abc-8def-0123456789ab\"}}}");
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            final org.apache.http.HttpEntity entity = mock(org.apache.http.HttpEntity.class);
            when(httpResponse.getEntity()).thenReturn(entity);
            entityUtilsMockedStatic.when(() -> EntityUtils.toString(entity)).thenReturn("{}");
            when(stringToJsonObjectConverter.convert(any())).thenReturn(mock(javax.json.JsonObject.class));

            courtSchedulerService.getCourtSchedulesById(Map.of("courtScheduleIds", "id1"));

            verify(httpClient).execute(httpGetCaptor.capture());
            final HttpGet sent = httpGetCaptor.getValue();
            assertThat(sent.getFirstHeader("CPPCLIENTCORRELATIONID").getValue(), is("c0ffee00-1234-4abc-8def-0123456789ab"));
            assertThat(sent.getFirstHeader("CPPCAUSATION").getValue(), is("0b6d1f3a-6a8e-4d4b-9b0e-1c2d3e4f5a6b"));
        }
    }

    @Test
    public void shouldGetCourtSchedulesByIdSuccessfully() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("courtScheduleIds", "id1,id2");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class);
             MockedStatic<EntityUtils> entityUtilsMockedStatic = Mockito.mockStatic(EntityUtils.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            org.apache.http.HttpEntity entity = mock(org.apache.http.HttpEntity.class);
            when(httpResponse.getEntity()).thenReturn(entity);
            entityUtilsMockedStatic.when(() -> EntityUtils.toString(entity)).thenReturn("test response");
            when(stringToJsonObjectConverter.convert(any())).thenReturn(mock(javax.json.JsonObject.class));

            // When
            Response response = courtSchedulerService.getCourtSchedulesById(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpGetCaptor.capture());
            HttpGet capturedGet = httpGetCaptor.getValue();
            assertThat(capturedGet.getURI().toString(), is(BASE_URI + COURTSCHEDULES_RESOURCE + "?courtScheduleIds=id1%2Cid2"));
        }
    }

    @Test
    public void shouldThrowExceptionWhenParamsAreNull() {
        // Given
        Map<String, String> params = null;

        // When/Then
        try {
            courtSchedulerService.getCourtSchedulesById(params);
        } catch (DataValidationException e) {
            assertThat(e.getMessage(), is("Params for CourtSchedules by id are null ...."));
        }
    }

    @Test
    public void shouldHandleHttpErrorResponse() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("courtScheduleIds", "id1,id2");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class);
             MockedStatic<EntityUtils> entityUtilsMockedStatic = Mockito.mockStatic(EntityUtils.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.BAD_REQUEST.getStatusCode());
            org.apache.http.HttpEntity entity = mock(org.apache.http.HttpEntity.class);
            when(httpResponse.getEntity()).thenReturn(entity);
            entityUtilsMockedStatic.when(() -> EntityUtils.toString(entity)).thenReturn("error response");

            // When
            Response response = courtSchedulerService.getCourtSchedulesById(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.BAD_REQUEST.getStatusCode()));
            assertThat(response.getEntity(), is("error response"));
        }
    }

    @Test
    public void shouldHandleIOException() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("courtScheduleIds", "id1,id2");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenThrow(new IOException("Test exception"));

            // When
            Response response = courtSchedulerService.getCourtSchedulesById(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode()));
            assertThat(response.getEntity(), is("Test exception"));
        }
    }

    @Test
    public void shouldHandleSystemUserProviderError() {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("courtScheduleIds", "id1,id2");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.empty());

        // When/Then
        try {
            courtSchedulerService.getCourtSchedulesById(params);
        } catch (IllegalStateException e) {
            assertThat(e.getMessage(), is("contextSystemUserId missing!!!"));
        }
    }

    @Test
    public void shouldHandleResponseEntityConversionError() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("courtScheduleIds", "id1,id2");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class);
             MockedStatic<EntityUtils> entityUtilsMockedStatic = Mockito.mockStatic(EntityUtils.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            org.apache.http.HttpEntity entity = mock(org.apache.http.HttpEntity.class);
            when(httpResponse.getEntity()).thenReturn(entity);
            entityUtilsMockedStatic.when(() -> EntityUtils.toString(entity)).thenReturn("test response");
            when(stringToJsonObjectConverter.convert(any())).thenThrow(new RuntimeException("Conversion error"));

            // When/Then
            try {
                courtSchedulerService.getCourtSchedulesById(params);
            } catch (RuntimeException e) {
                assertThat(e.getMessage(), is("Conversion error"));
            }
        }
    }

    @Test
    public void shouldHandleMultipleQueryParameters() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("courtScheduleIds", "id1,id2");
        params.put("additionalParam", "value");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class);
             MockedStatic<EntityUtils> entityUtilsMockedStatic = Mockito.mockStatic(EntityUtils.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            org.apache.http.HttpEntity entity = mock(org.apache.http.HttpEntity.class);
            when(httpResponse.getEntity()).thenReturn(entity);
            entityUtilsMockedStatic.when(() -> EntityUtils.toString(entity)).thenReturn("test response");
            when(stringToJsonObjectConverter.convert(any())).thenReturn(mock(javax.json.JsonObject.class));

            // When
            Response response = courtSchedulerService.getCourtSchedulesById(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpGetCaptor.capture());
            HttpGet capturedGet = httpGetCaptor.getValue();
            assertThat(capturedGet.getURI().toString(), is(BASE_URI + COURTSCHEDULES_RESOURCE + "?additionalParam=value&courtScheduleIds=id1%2Cid2"));
        }
    }

    @Test
    public void shouldReturnTheSessionsCourtschedulerHoldsForTheBooking() {
        final JsonObject slot = Json.createObjectBuilder().add("courtScheduleId", UUID.randomUUID().toString()).build();
        final JsonObject body = Json.createObjectBuilder().add("provisionalSlots", Json.createArrayBuilder().add(slot)).build();
        final CourtSchedule session = new CourtSchedule();
        givenTheBookingLookupAnswers(body);
        when(jsonObjectToObjectConverter.convert(slot, CourtSchedule.class)).thenReturn(session);

        assertThat(courtSchedulerService.getCourtSchedulesByProvisionalBookingId("bk-1"), is(List.of(session)));
    }

    /** courtscheduler answers an unknown booking id with 200 and no slots: that is "no booking". */
    @Test
    public void shouldReturnNoSessionsWhenCourtschedulerHoldsNoneForTheBooking() {
        final JsonObject body = Json.createObjectBuilder().add("provisionalSlots", Json.createArrayBuilder()).build();
        givenTheBookingLookupAnswers(body);

        assertThat(courtSchedulerService.getCourtSchedulesByProvisionalBookingId("bk-1"), is(List.of()));
    }

    /**
     * ProvisionalBookingService reports an error status, a timeout or no connection as a 500. None
     * of those says the booking is gone, so the lookup must fail and be retried rather than answer
     * "no booking", which ends in [LISTING-LOST] for a hearing a retry would have listed.
     */
    @Test
    public void shouldFailRatherThanReportNoBookingWhenCourtschedulerDoesNotAnswer() {
        final Response failed = mock(Response.class);
        when(failed.getStatus()).thenReturn(HttpStatus.SC_INTERNAL_SERVER_ERROR);
        when(provisionalBookingService.getSlots(any())).thenReturn(failed);

        org.junit.jupiter.api.Assertions.assertThrows(CourtSchedulerUnavailableException.class,
                () -> courtSchedulerService.getCourtSchedulesByProvisionalBookingId("bk-1"));
    }

    @Test
    public void shouldFailRatherThanReportNoBookingWhenThereIsNoResponseAtAll() {
        when(provisionalBookingService.getSlots(any())).thenReturn(null);

        org.junit.jupiter.api.Assertions.assertThrows(CourtSchedulerUnavailableException.class,
                () -> courtSchedulerService.getCourtSchedulesByProvisionalBookingId("bk-1"));
    }

    private void givenTheBookingLookupAnswers(final JsonObject body) {
        final Response response = mock(Response.class);
        when(response.getStatus()).thenReturn(HttpStatus.SC_OK);
        when(response.getEntity()).thenReturn(body);
        when(provisionalBookingService.getSlots(any())).thenReturn(response);
        when(objectToJsonObjectConverter.convert(body)).thenReturn(body);
    }
}
