package uk.gov.moj.cpp.listing.common.service;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import uk.gov.justice.services.common.converter.StringToJsonObjectConverter;
import uk.gov.justice.services.core.dispatcher.SystemUserProvider;
import uk.gov.moj.cpp.listing.domain.exception.DataValidationException;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.ws.rs.core.Response;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.http.StatusLine;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPatch;
import org.apache.http.client.methods.HttpPost;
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
class HearingSlotsServiceTest {

    private static final String BASE_URI = "http://test-uri";
    private static final UUID TEST_USER_ID = UUID.randomUUID();
    private static final UUID TEST_HEARING_ID = UUID.randomUUID();
    private static final String FRAMEWORK_REQUEST_DATA = "frameworkRequestData";
    private static final String CLIENT_CORRELATION_ID = "c0ffee00-1234-4abc-8def-0123456789ab";
    private static final String REQUEST_ID = "0b6d1f3a-6a8e-4d4b-9b0e-1c2d3e4f5a6b";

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
    @Captor
    private ArgumentCaptor<HttpGet> httpGetCaptor;
    @Captor
    private ArgumentCaptor<HttpDelete> httpDeleteCaptor;
    @Captor
    private ArgumentCaptor<HttpPatch> httpPatchCaptor;
    @Captor
    private ArgumentCaptor<HttpPost> httpPostCaptor;

    @InjectMocks
    private HearingSlotsService hearingSlotsService;

    @BeforeEach
    void setUp() {
        hearingSlotsService.baseUri = BASE_URI;
    }

    /**
     * Stands in for the framework, which puts the incoming request's metadata in the MDC before any
     * handler runs. Mocked because this module's tests have no SLF4J binding, so a real MDC.put is a no-op.
     */
    private static MockedStatic<MDC> handlingRequestWithClientCorrelationId() {
        final MockedStatic<MDC> mdc = Mockito.mockStatic(MDC.class);
        mdc.when(() -> MDC.get(FRAMEWORK_REQUEST_DATA)).thenReturn("{\"metadata\":{\"id\":\"" + REQUEST_ID
                + "\",\"name\":\"listing.command.update-hearing-for-listing\",\"correlation\":{\"client\":\""
                + CLIENT_CORRELATION_ID + "\"}}}");
        return mdc;
    }

    @Test
    void getCourtSchedulesByIdSendsTheIncomingRequestsCorrelationHeaders() throws Exception {
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<MDC> mdc = handlingRequestWithClientCorrelationId();
             MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(mock(org.apache.http.HttpEntity.class));
            when(stringToJsonObjectConverter.convert(any())).thenReturn(mock(javax.json.JsonObject.class));

            hearingSlotsService.getCourtSchedulesById(Map.of("courtScheduleIds", "cs-1"));

            verify(httpClient).execute(httpGetCaptor.capture());
            final HttpGet sent = httpGetCaptor.getValue();
            assertThat(sent.getFirstHeader("CPPCLIENTCORRELATIONID").getValue(), is(CLIENT_CORRELATION_ID));
            assertThat(sent.getFirstHeader("CPPCAUSATION").getValue(), is(REQUEST_ID));
            assertThat(sent.getFirstHeader("CJSCPPUID").getValue(), is(TEST_USER_ID.toString()));
        }
    }

    @Test
    void crownSearchAndBookSendsTheIncomingRequestsCorrelationHeaders() throws Exception {
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<MDC> mdc = handlingRequestWithClientCorrelationId();
             MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(null);

            hearingSlotsService.multiDaySearchAndBook(Map.of("hearingId", TEST_HEARING_ID.toString(), "durationInMinutes", "720"));

            verify(httpClient).execute(httpPostCaptor.capture());
            final HttpPost sent = httpPostCaptor.getValue();
            assertThat(sent.getFirstHeader("CPPCLIENTCORRELATIONID").getValue(), is(CLIENT_CORRELATION_ID));
            assertThat(sent.getFirstHeader("CPPCAUSATION").getValue(), is(REQUEST_ID));
        }
    }

    @Test
    void crownFallbackSearchAndBookReturns500WhenCourtschedulerCannotBeReached() throws Exception {
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenThrow(new IOException("Connection refused"));

            final Response response = hearingSlotsService.crownFallbackSearchAndBook(
                    Map.of("hearingId", TEST_HEARING_ID.toString(), "durationInMinutes", "60"));

            assertThat(response.getStatus(), is(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode()));
            assertThat(response.getEntity(), is("Connection refused"));
        }
    }

    @Test
    void noCorrelationHeadersAreSentWhenTheRequestHasNone() throws Exception {
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(null);

            hearingSlotsService.multiDaySearchAndBook(Map.of("hearingId", TEST_HEARING_ID.toString(), "durationInMinutes", "720"));

            verify(httpClient).execute(httpPostCaptor.capture());
            final HttpPost sent = httpPostCaptor.getValue();
            assertThat(sent.getFirstHeader("CPPCLIENTCORRELATIONID"), is(nullValue()));
            assertThat(sent.getFirstHeader("CPPCAUSATION"), is(nullValue()));
            assertThat(sent.getFirstHeader("CJSCPPUID").getValue(), is(TEST_USER_ID.toString()));
        }
    }

    @Test
    void shouldSearchSuccessfully() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("key", "value");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(mock(org.apache.http.HttpEntity.class));
            when(stringToJsonObjectConverter.convert(any())).thenReturn(mock(javax.json.JsonObject.class));

            // When
            Response response = hearingSlotsService.search(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpGetCaptor.capture());
            HttpGet capturedGet = httpGetCaptor.getValue();
            assertThat(capturedGet.getURI().toString(), is(BASE_URI + "/hearingslots?key=value"));
        }
    }

    @Test
    void shouldDeleteSuccessfully() throws Exception {
        // Given
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpDelete.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.ACCEPTED.getStatusCode());

            // When
            hearingSlotsService.delete(TEST_HEARING_ID);

            // Then
            verify(httpClient).execute(httpDeleteCaptor.capture());
            HttpDelete capturedDelete = httpDeleteCaptor.getValue();
            assertThat(capturedDelete.getURI().toString(), is(BASE_URI + "/sessions/" + TEST_HEARING_ID));
        }
    }

    @Test
    void shouldGetCourtSchedulerHearingIdsSuccessfully() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("key", "value");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(mock(org.apache.http.HttpEntity.class));
            when(stringToJsonObjectConverter.convert(any())).thenReturn(mock(javax.json.JsonObject.class));

            // When
            Response response = hearingSlotsService.getCourtSchedulerHearingIds(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpGetCaptor.capture());
            HttpGet capturedGet = httpGetCaptor.getValue();
            assertThat(capturedGet.getURI().toString(), is(BASE_URI + "/hearingslots?key=value"));
        }
    }

    @Test
    void shouldThrowExceptionWhenSearchParamsAreNull() {
        // Given
        Map<String, String> params = null;

        // When/Then
        try {
            hearingSlotsService.search(params);
        } catch (DataValidationException e) {
            assertThat(e.getMessage(), is("Params for search application/vnd.courtscheduler.get.hearing.slots+json is null ...."));
        }
    }

    @Test
    void shouldHandleHttpErrorResponse() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("key", "value");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.BAD_REQUEST.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(mock(org.apache.http.HttpEntity.class));

            // When
            Response response = hearingSlotsService.search(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.BAD_REQUEST.getStatusCode()));
            verify(httpClient).execute(httpGetCaptor.capture());
            HttpGet capturedGet = httpGetCaptor.getValue();
            assertThat(capturedGet.getURI().toString(), is(BASE_URI + "/hearingslots?key=value"));
        }
    }

    @Test
    void shouldHandleIOException() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("key", "value");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenThrow(new IOException("Test exception"));

            // When
            Response response = hearingSlotsService.search(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode()));
        }
    }

    @Test
    void shouldGetCourtSchedulesByIdSuccessfully() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("key", "value");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(mock(org.apache.http.HttpEntity.class));
            when(stringToJsonObjectConverter.convert(any())).thenReturn(mock(javax.json.JsonObject.class));

            // When
            Response response = hearingSlotsService.getCourtSchedulesById(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpGetCaptor.capture());
            HttpGet capturedGet = httpGetCaptor.getValue();
            assertThat(capturedGet.getURI().toString(), is(BASE_URI + "/sessions?key=value"));
        }
    }

    @Test
    void shouldThrowExceptionWhenGetCourtSchedulesByIdParamsAreNull() {
        // Given
        Map<String, String> params = null;

        // When/Then
        try {
            hearingSlotsService.getCourtSchedulesById(params);
        } catch (DataValidationException e) {
            assertThat(e.getMessage(), is("Params for search application/vnd.courtscheduler.search.court-schedules-by-id+json is null ...."));
        }
    }

    @Test
    void shouldHandleGetCourtSchedulesByIdError() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("key", "value");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.BAD_REQUEST.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(mock(org.apache.http.HttpEntity.class));

            // When
            Response response = hearingSlotsService.getCourtSchedulesById(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.BAD_REQUEST.getStatusCode()));
        }
    }

    @Test
    void shouldHandleDeleteError() throws Exception {
        // Given
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpDelete.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.BAD_REQUEST.getStatusCode());

            // When
            hearingSlotsService.delete(TEST_HEARING_ID);

            // Then
            verify(httpClient).execute(httpDeleteCaptor.capture());
            HttpDelete capturedDelete = httpDeleteCaptor.getValue();
            assertThat(capturedDelete.getURI().toString(), is(BASE_URI + "/sessions/" + TEST_HEARING_ID));
        }
    }

    @Test
    void shouldHandleDeleteIOException() throws Exception {
        // Given
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpDelete.class))).thenThrow(new IOException("Test exception"));

            // When
            hearingSlotsService.delete(TEST_HEARING_ID);

            // Then
            verify(httpClient).execute(httpDeleteCaptor.capture());
            HttpDelete capturedDelete = httpDeleteCaptor.getValue();
            assertThat(capturedDelete.getURI().toString(), is(BASE_URI + "/sessions/" + TEST_HEARING_ID));
        }
    }

    @Test
    void shouldHandleResponseEntityConversionError() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("key", "value");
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
                hearingSlotsService.search(params);
            } catch (RuntimeException e) {
                assertThat(e.getMessage(), is("Conversion error"));
            }
        }
    }

    @Test
    void shouldHandleMultipleQueryParameters() throws Exception {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("key1", "value1");
        params.put("key2", "value2");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpGet.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(mock(org.apache.http.HttpEntity.class));
            when(stringToJsonObjectConverter.convert(any())).thenReturn(mock(javax.json.JsonObject.class));

            // When
            Response response = hearingSlotsService.search(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpGetCaptor.capture());
            HttpGet capturedGet = httpGetCaptor.getValue();
            assertThat(capturedGet.getURI().toString(), is(BASE_URI + "/hearingslots?key1=value1&key2=value2"));
        }
    }

    @Test
    void shouldHandleSystemUserProviderError() {
        // Given
        Map<String, String> params = new HashMap<>();
        params.put("key", "value");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.empty());

        // When/Then
        try {
            hearingSlotsService.search(params);
        } catch (IllegalStateException e) {
            assertThat(e.getMessage(), is("contextSystemUserId missing!!!"));
        }
    }


    @Test
    void shouldSearchAndBookSlotsSuccessfully() throws Exception {
        // Given — hearingId is mandatory; other params become the JSON body
        Map<String, String> params = new HashMap<>();
        params.put("hearingId", TEST_HEARING_ID.toString());
        params.put("ouCode", "OU123");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(null);

            // When
            Response response = hearingSlotsService.searchBookSlots(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpPostCaptor.capture());
            HttpPost capturedPost = httpPostCaptor.getValue();
            assertThat(capturedPost.getURI().toString(), is(BASE_URI + "/hearings/" + TEST_HEARING_ID));
            assertThat(capturedPost.getFirstHeader("Content-Type").getValue(),
                    is("application/vnd.courtscheduler.mags.search.and.book+json"));
        }
    }

    @Test
    void shouldThrowExceptionWhenSearchAndBookParamsAreNull() {
        // Given
        Map<String, String> params = null;

        // When/Then
        try {
            hearingSlotsService.searchBookSlots(params);
        } catch (DataValidationException e) {
            assertThat(e.getMessage(), is("Params for application/vnd.courtscheduler.mags.search.and.book+json is null ...."));
        }
    }

    // ─── validateSessionAvailability tests ──────────────────────────────

    @Test
    void shouldValidateSessionAvailabilitySuccessfully() throws Exception {
        // Given
        javax.json.JsonObject params = javax.json.Json.createObjectBuilder()
                .add("courtScheduleIdList", javax.json.Json.createArrayBuilder()
                        .add(javax.json.Json.createObjectBuilder()
                                .add("courtScheduleId", "f8254db1-1683-483e-afb3-b87fde5a0a26")))
                .add("duration", 30)
                .build();
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(mock(org.apache.http.HttpEntity.class));

            // When
            Response response = hearingSlotsService.validateSessionAvailability(params);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpPostCaptor.capture());
            HttpPost capturedPost = httpPostCaptor.getValue();
            assertThat(capturedPost.getURI().toString(), is(BASE_URI + "/validate-session-availability"));
            assertThat(capturedPost.getFirstHeader("Accept").getValue(), is("application/json"));
        }
    }

    @Test
    void shouldThrowExceptionWhenValidateSessionAvailabilityParamsAreNull() {
        // Given
        javax.json.JsonObject params = null;

        // When/Then
        try {
            hearingSlotsService.validateSessionAvailability(params);
        } catch (DataValidationException e) {
            assertThat(e.getMessage(), is("Payload for application/vnd.courtscheduler.validate.session.availability+json is null or empty ...."));
        }
    }

    @Test
    void shouldThrowExceptionWhenValidateSessionAvailabilityPayloadIsEmpty() {
        // Given
        javax.json.JsonObject emptyPayload = javax.json.Json.createObjectBuilder().build();

        // When/Then
        try {
            hearingSlotsService.validateSessionAvailability(emptyPayload);
        } catch (DataValidationException e) {
            assertThat(e.getMessage(), is("Payload for application/vnd.courtscheduler.validate.session.availability+json is null or empty ...."));
        }
    }

    @Test
    void shouldHandlePostErrorResponse() throws Exception {
        // Given
        javax.json.JsonObject payload = javax.json.Json.createObjectBuilder()
                .add("courtScheduleIdList", javax.json.Json.createArrayBuilder()
                        .add(javax.json.Json.createObjectBuilder()
                                .add("courtScheduleId", "f8254db1-1683-483e-afb3-b87fde5a0a26")))
                .add("duration", 30)
                .build();
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.BAD_REQUEST.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(mock(org.apache.http.HttpEntity.class));

            // When
            Response response = hearingSlotsService.validateSessionAvailability(payload);

            // Then
            assertThat(response.getStatus(), is(Response.Status.BAD_REQUEST.getStatusCode()));
        }
    }

    @Test
    void shouldHandleIOExceptionWhenValidatingSessionAvailability() throws Exception {
        // Given
        javax.json.JsonObject payload = javax.json.Json.createObjectBuilder()
                .add("courtScheduleIdList", javax.json.Json.createArrayBuilder()
                        .add(javax.json.Json.createObjectBuilder()
                                .add("courtScheduleId", "f8254db1-1683-483e-afb3-b87fde5a0a26")))
                .add("duration", 30)
                .build();
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenThrow(new IOException("Connection refused"));

            // When
            Response response = hearingSlotsService.validateSessionAvailability(payload);

            // Then
            assertThat(response.getStatus(), is(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode()));
        }
    }

    @Test
    void shouldHandleNullEntityInPostResponse() throws Exception {
        // Given
        javax.json.JsonObject payload = javax.json.Json.createObjectBuilder()
                .add("courtScheduleIdList", javax.json.Json.createArrayBuilder()
                        .add(javax.json.Json.createObjectBuilder()
                                .add("courtScheduleId", "f8254db1-1683-483e-afb3-b87fde5a0a26")))
                .add("duration", 30)
                .build();
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(null);

            // When
            Response response = hearingSlotsService.validateSessionAvailability(payload);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
        }
    }

    @Test
    void shouldConvertNonBlankPostResponseBody() throws Exception {
        // Given
        javax.json.JsonObject payload = javax.json.Json.createObjectBuilder()
                .add("courtScheduleIdList", javax.json.Json.createArrayBuilder()
                        .add(javax.json.Json.createObjectBuilder()
                                .add("courtScheduleId", "f8254db1-1683-483e-afb3-b87fde5a0a26")))
                .add("duration", 30)
                .build();
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class);
             MockedStatic<EntityUtils> entityUtilsMockedStatic = Mockito.mockStatic(EntityUtils.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            org.apache.http.HttpEntity entity = mock(org.apache.http.HttpEntity.class);
            when(httpResponse.getEntity()).thenReturn(entity);
            entityUtilsMockedStatic.when(() -> EntityUtils.toString(entity)).thenReturn("{\"available\":true}");
            when(stringToJsonObjectConverter.convert("{\"available\":true}")).thenReturn(mock(javax.json.JsonObject.class));

            // When
            Response response = hearingSlotsService.validateSessionAvailability(payload);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(stringToJsonObjectConverter).convert("{\"available\":true}");
        }
    }

    // ─── listHearingInCourtSessions tests ────────────────────────────────

    @Test
    void shouldListHearingInCourtSessionsSuccessfully() throws Exception {
        // Given
        Object payload = Map.of("hearingSlots", "data");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));
        when(objectMapper.writeValueAsString(payload)).thenReturn("{\"hearingSlots\":\"data\"}");

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class);
             MockedStatic<EntityUtils> entityUtilsMockedStatic = Mockito.mockStatic(EntityUtils.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            org.apache.http.HttpEntity entity = mock(org.apache.http.HttpEntity.class);
            when(httpResponse.getEntity()).thenReturn(entity);
            entityUtilsMockedStatic.when(() -> EntityUtils.toString(entity)).thenReturn("{\"result\":\"success\"}");
            when(stringToJsonObjectConverter.convert("{\"result\":\"success\"}")).thenReturn(mock(javax.json.JsonObject.class));

            // When
            Response response = hearingSlotsService.listHearingInCourtSessions(payload);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpPostCaptor.capture());
            HttpPost capturedPost = httpPostCaptor.getValue();
            assertThat(capturedPost.getURI().toString(), is(BASE_URI + "/hearings"));
            assertThat(capturedPost.getFirstHeader("Content-Type").getValue(),
                    is("application/vnd.courtscheduler.list.hearings-in-sessions+json"));
        }
    }

    @Test
    void shouldHandleListHearingInCourtSessionsErrorResponse() throws Exception {
        // Given
        Object payload = Map.of("hearingSlots", "data");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));
        when(objectMapper.writeValueAsString(payload)).thenReturn("{\"hearingSlots\":\"data\"}");

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class);
             MockedStatic<EntityUtils> entityUtilsMockedStatic = Mockito.mockStatic(EntityUtils.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.BAD_REQUEST.getStatusCode());
            org.apache.http.HttpEntity entity = mock(org.apache.http.HttpEntity.class);
            when(httpResponse.getEntity()).thenReturn(entity);
            entityUtilsMockedStatic.when(() -> EntityUtils.toString(entity)).thenReturn("error message");

            // When
            Response response = hearingSlotsService.listHearingInCourtSessions(payload);

            // Then
            assertThat(response.getStatus(), is(Response.Status.BAD_REQUEST.getStatusCode()));
        }
    }

    @Test
    void shouldHandleListHearingInCourtSessionsIOException() throws Exception {
        // Given
        Object payload = Map.of("hearingSlots", "data");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));
        when(objectMapper.writeValueAsString(payload)).thenReturn("{\"hearingSlots\":\"data\"}");

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenThrow(new IOException("Connection refused"));

            // When
            Response response = hearingSlotsService.listHearingInCourtSessions(payload);

            // Then
            assertThat(response.getStatus(), is(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode()));
        }
    }

    // ─── postSearchBook typed-body tests ────────────────────────────────

    @Test
    void postSearchBookShouldSendDurationInMinutesAsJsonNumber() throws Exception {
        Map<String, String> params = new HashMap<>();
        params.put("hearingId", TEST_HEARING_ID.toString());
        params.put("durationInMinutes", "120");
        params.put("ouCode", "B01LY00");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class);
             MockedStatic<org.apache.http.util.EntityUtils> entityUtilsMock = Mockito.mockStatic(org.apache.http.util.EntityUtils.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(null);

            Response response = hearingSlotsService.searchBookSlots(params);

            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpPostCaptor.capture());
            HttpPost capturedPost = httpPostCaptor.getValue();
            // hearingId must appear in the path
            assertThat(capturedPost.getURI().toString(), is(BASE_URI + "/hearings/" + TEST_HEARING_ID));
            // Content-type must be mags search-and-book
            assertThat(capturedPost.getFirstHeader("Content-Type").getValue(),
                    is("application/vnd.courtscheduler.mags.search.and.book+json"));
        }
    }

    @Test
    void postSearchBookShouldSendIsPolicAsBooleanTrue() throws Exception {
        Map<String, String> params = new HashMap<>();
        params.put("hearingId", TEST_HEARING_ID.toString());
        params.put("isPolice", "true");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(null);

            hearingSlotsService.searchBookSlots(params);

            verify(httpClient).execute(httpPostCaptor.capture());
            // Verify the body contains boolean true (not the string "true")
            String body = org.apache.http.util.EntityUtils.toString(httpPostCaptor.getValue().getEntity());
            assertThat(body.contains("\"isPolice\":true"), is(true));
        }
    }

    @Test
    void postSearchBookCrownShouldUseHearingIdInPath() throws Exception {
        Map<String, String> params = new HashMap<>();
        params.put("hearingId", TEST_HEARING_ID.toString());
        params.put("durationInMinutes", "720");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(null);

            Response response = hearingSlotsService.multiDaySearchAndBook(params);

            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpPostCaptor.capture());
            HttpPost capturedPost = httpPostCaptor.getValue();
            assertThat(capturedPost.getURI().toString(), is(BASE_URI + "/hearings/" + TEST_HEARING_ID));
            assertThat(capturedPost.getFirstHeader("Content-Type").getValue(),
                    is("application/vnd.courtscheduler.crown.search.and.book+json"));
        }
    }

    @Test
    void postSearchBookShouldNotSendHearingIdInBody() throws Exception {
        // Regression guard: the courtscheduler crown/mags search-and-book schemas are
        // additionalProperties:false and no longer carry hearingId — it travels in the
        // /hearings/{hearingId} path only. Sending it in the body triggers a 400 schema
        // rejection that broke CrownScheduledListingIT (SPRDT-1011 vs SPRDT-1089 contract skew).
        Map<String, String> params = new HashMap<>();
        params.put("hearingId", TEST_HEARING_ID.toString());
        params.put("courtCentreId", "b21a7d44-3e0c-4f6a-8b2d-1c9e5f7a3d20");
        params.put("hearingDate", "2026-07-06");
        params.put("durationInMinutes", "720");
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(null);

            hearingSlotsService.multiDaySearchAndBook(params);

            verify(httpClient).execute(httpPostCaptor.capture());
            HttpPost capturedPost = httpPostCaptor.getValue();
            // hearingId identifies the hearing via the path...
            assertThat(capturedPost.getURI().toString(), is(BASE_URI + "/hearings/" + TEST_HEARING_ID));
            // ...and must NOT appear in the request body.
            final String body = org.apache.http.util.EntityUtils.toString(capturedPost.getEntity());
            assertThat("body must not carry hearingId", body.contains("hearingId"), is(false));
            assertThat("body still carries the booking fields", body.contains("courtCentreId"), is(true));
        }
    }

    @Test
    void buildTypedJsonBodyShouldConvertDurationToNumber() {
        Map<String, String> params = new HashMap<>();
        params.put("durationInMinutes", "90");
        params.put("ouCode", "B01LY00");

        javax.json.JsonObject result = HearingSlotsService.buildTypedJsonBody(params);

        assertThat(result.getInt("durationInMinutes"), is(90));
        assertThat(result.getString("ouCode"), is("B01LY00"));
    }

    @Test
    void buildTypedJsonBodyShouldConvertIsPoliceToBooleanFalse() {
        Map<String, String> params = new HashMap<>();
        params.put("isPolice", "false");

        javax.json.JsonObject result = HearingSlotsService.buildTypedJsonBody(params);

        assertThat(result.getBoolean("isPolice"), is(false));
    }

    @Test
    void buildTypedJsonBodyShouldSkipNullValues() {
        Map<String, String> params = new HashMap<>();
        params.put("ouCode", null);
        params.put("durationInMinutes", "30");

        javax.json.JsonObject result = HearingSlotsService.buildTypedJsonBody(params);

        assertThat(result.containsKey("ouCode"), is(false));
        assertThat(result.getInt("durationInMinutes"), is(30));
    }

    @Test
    void buildTypedJsonBodyShouldFallbackToStringWhenDurationIsNotANumber() {
        Map<String, String> params = new HashMap<>();
        params.put("durationInMinutes", "notANumber");

        javax.json.JsonObject result = HearingSlotsService.buildTypedJsonBody(params);

        assertThat(result.getString("durationInMinutes"), is("notANumber"));
    }

    @Test
    public void shouldPostMoveHearingToPastDateSuccessfully() throws Exception {
        // Given
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));
        final javax.json.JsonObject payload = javax.json.Json.createObjectBuilder()
                .add("hearingId", TEST_HEARING_ID.toString())
                .build();

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(null);

            // When
            final Response response = hearingSlotsService.moveHearingToPastDate(TEST_HEARING_ID, payload);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpPostCaptor.capture());
            final HttpPost capturedPost = httpPostCaptor.getValue();
            assertThat(capturedPost.getURI().toString(), is(BASE_URI + "/hearings/" + TEST_HEARING_ID));
            assertThat(capturedPost.getFirstHeader("Content-Type").getValue(),
                    is("application/vnd.courtscheduler.move-hearing-to-past-date+json"));
        }
    }

    @Test
    public void shouldHandleMoveHearingToPastDateErrorResponse() throws Exception {
        // Given
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));
        final javax.json.JsonObject payload = javax.json.Json.createObjectBuilder()
                .add("hearingId", TEST_HEARING_ID.toString())
                .build();

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(422);
            when(httpResponse.getEntity()).thenReturn(null);

            // When
            final Response response = hearingSlotsService.moveHearingToPastDate(TEST_HEARING_ID, payload);

            // Then
            assertThat(response.getStatus(), is(422));
        }
    }

    @Test
    public void shouldHandleMoveHearingToPastDateIOException() throws Exception {
        // Given
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));
        final javax.json.JsonObject payload = javax.json.Json.createObjectBuilder()
                .add("hearingId", TEST_HEARING_ID.toString())
                .build();

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenThrow(new IOException("Test exception"));

            // When
            final Response response = hearingSlotsService.moveHearingToPastDate(TEST_HEARING_ID, payload);

            // Then
            assertThat(response.getStatus(), is(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode()));
        }
    }

    @Test
    public void shouldPostChangeCourtRoomForMultidayHearingSuccessfully() throws Exception {
        // Given
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));
        final javax.json.JsonObject payload = javax.json.Json.createObjectBuilder()
                .add("days", javax.json.Json.createArrayBuilder())
                .build();

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(Response.Status.OK.getStatusCode());
            when(httpResponse.getEntity()).thenReturn(null);

            // When
            final Response response = hearingSlotsService.changeCourtRoomForMultidayHearing(TEST_HEARING_ID, payload);

            // Then
            assertThat(response.getStatus(), is(Response.Status.OK.getStatusCode()));
            verify(httpClient).execute(httpPostCaptor.capture());
            final HttpPost capturedPost = httpPostCaptor.getValue();
            assertThat(capturedPost.getURI().toString(), is(BASE_URI + "/hearings/" + TEST_HEARING_ID));
            assertThat(capturedPost.getFirstHeader("Content-Type").getValue(),
                    is("application/vnd.courtscheduler.change-court-room-for-multiday-hearing+json"));
        }
    }

    @Test
    public void shouldHandleChangeCourtRoomForMultidayHearingErrorResponse() throws Exception {
        // Given
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));
        final javax.json.JsonObject payload = javax.json.Json.createObjectBuilder()
                .add("days", javax.json.Json.createArrayBuilder())
                .build();

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenReturn(httpResponse);
            when(httpResponse.getStatusLine()).thenReturn(statusLine);
            when(statusLine.getStatusCode()).thenReturn(422);
            when(httpResponse.getEntity()).thenReturn(null);

            // When
            final Response response = hearingSlotsService.changeCourtRoomForMultidayHearing(TEST_HEARING_ID, payload);

            // Then
            assertThat(response.getStatus(), is(422));
        }
    }

    @Test
    public void shouldHandleChangeCourtRoomForMultidayHearingIOException() throws Exception {
        // Given
        when(systemUserProvider.getContextSystemUserId()).thenReturn(java.util.Optional.of(TEST_USER_ID));
        final javax.json.JsonObject payload = javax.json.Json.createObjectBuilder()
                .add("days", javax.json.Json.createArrayBuilder())
                .build();

        try (MockedStatic<HttpClientBuilder> mockedStatic = Mockito.mockStatic(HttpClientBuilder.class)) {
            mockedStatic.when(HttpClientBuilder::create).thenReturn(httpClientBuilder);
            when(httpClientBuilder.build()).thenReturn(httpClient);
            when(httpClient.execute(any(HttpPost.class))).thenThrow(new IOException("Test exception"));

            // When
            final Response response = hearingSlotsService.changeCourtRoomForMultidayHearing(TEST_HEARING_ID, payload);

            // Then
            assertThat(response.getStatus(), is(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode()));
        }
    }
}