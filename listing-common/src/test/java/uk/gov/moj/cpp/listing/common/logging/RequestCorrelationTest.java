package uk.gov.moj.cpp.listing.common.logging;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static uk.gov.justice.services.messaging.JsonEnvelope.metadataBuilder;
import static uk.gov.moj.cpp.listing.common.logging.RequestCorrelation.FRAMEWORK_REQUEST_DATA;
import static uk.gov.moj.cpp.listing.common.logging.RequestCorrelation.fromRequestData;

import uk.gov.justice.services.messaging.Metadata;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.slf4j.MDC;

class RequestCorrelationTest {

    private static final String REQUEST_ID = "0b6d1f3a-6a8e-4d4b-9b0e-1c2d3e4f5a6b";
    private static final String CORRELATION_ID = "c0ffee00-1234-4abc-8def-0123456789ab";
    private static final UUID ENVELOPE_ID = UUID.fromString("8867ec3a-0000-4000-8000-000000000001");

    private final Map<String, String> mdcValues = new HashMap<>();
    private MockedStatic<MDC> mdc;

    /**
     * A working MDC: this module's test binding (slf4j-simple) has a no-op one.
     */
    @BeforeEach
    void mdcBackedByAMap() {
        mdc = Mockito.mockStatic(MDC.class);
        mdc.when(() -> MDC.get(ArgumentMatchers.anyString())).thenAnswer(call -> mdcValues.get(call.<String>getArgument(0)));
        mdc.when(() -> MDC.put(ArgumentMatchers.anyString(), ArgumentMatchers.anyString()))
                .thenAnswer(call -> mdcValues.put(call.getArgument(0), call.getArgument(1)));
        mdc.when(() -> MDC.remove(ArgumentMatchers.anyString())).thenAnswer(call -> mdcValues.remove(call.<String>getArgument(0)));
    }

    @AfterEach
    void closeMdc() {
        mdc.close();
    }

    @Test
    void readsIdsFromRestAdapterRequestData() {
        // shape written by rest-adapter-core LoggerRequestDataAdder for a command/query
        final RequestCorrelation correlation = fromRequestData("{\"serviceContext\":\"listing\",\"serviceComponent\":\"COMMAND_API\","
                + "\"Content-Type\":\"application/vnd.listing.command.update-hearing-for-listing+json\","
                + "\"metadata\":{\"id\":\"" + REQUEST_ID + "\",\"name\":\"listing.command.update-hearing-for-listing\","
                + "\"correlation\":{\"client\":\"" + CORRELATION_ID + "\"},\"context\":{\"user\":\"u1\"}}}");

        assertThat(correlation.clientCorrelationId(), is(Optional.of(CORRELATION_ID)));
        assertThat(correlation.requestId(), is(Optional.of(REQUEST_ID)));
    }

    @Test
    void readsIdsFromJmsAdapterRequestData() {
        // shape written by messaging-adapter-core JmsLoggerMetadataAdder: the event's full _metadata
        final RequestCorrelation correlation = fromRequestData("{\"serviceContext\":\"listing\",\"serviceComponent\":\"EVENT_PROCESSOR\","
                + "\"metadata\":{\"id\":\"" + REQUEST_ID + "\",\"name\":\"listing.events.hearing-listed\","
                + "\"correlation\":{\"client\":\"" + CORRELATION_ID + "\"},\"causation\":[\"a\",\"b\"],"
                + "\"stream\":{\"id\":\"s1\",\"version\":3}}}");

        assertThat(correlation.clientCorrelationId(), is(Optional.of(CORRELATION_ID)));
        assertThat(correlation.requestId(), is(Optional.of(REQUEST_ID)));
    }

    @Test
    void hasNoCorrelationWhenTheRequestCarriesNone() {
        final RequestCorrelation correlation = fromRequestData("{\"metadata\":{\"id\":\"" + REQUEST_ID + "\",\"name\":\"x\"}}");

        assertThat(correlation.clientCorrelationId(), is(Optional.empty()));
        assertThat(correlation.requestId(), is(Optional.of(REQUEST_ID)));
    }

    @Test
    void isEmptyWithoutRequestData() {
        assertEmpty(fromRequestData(null));
        assertEmpty(fromRequestData("  "));
    }

    @Test
    void isEmptyWhenTheRequestDataIsNotJson() {
        assertEmpty(fromRequestData("not json"));
    }

    @Test
    void isEmptyWhenTheRequestDataHasNoMetadata() {
        assertEmpty(fromRequestData("{\"serviceContext\":\"listing\"}"));
    }

    @Test
    void isEmptyWhenFieldsHaveUnexpectedTypes() {
        assertEmpty(fromRequestData("{\"metadata\":{\"id\":42,\"correlation\":\"flat\"}}"));
    }

    @Test
    void currentIsEmptyOutsideAFrameworkRequest() {
        assertEmpty(RequestCorrelation.current());
    }

    @Test
    void currentIsTheHandledEnvelopeWhenTheRestRequestHadNoCppid() {
        // the UI sends no CPPID, so the framework's request data has no metadata.id
        MDC.put(FRAMEWORK_REQUEST_DATA, "{\"serviceComponent\":\"COMMAND_API\",\"metadata\":{\"context\":{\"user\":\"u1\"}}}");

        RequestCorrelation.handling(metadataBuilder().withId(ENVELOPE_ID).withName("listing.command.list-court-hearing")
                .withClientCorrelationId(CORRELATION_ID).build());

        final RequestCorrelation correlation = RequestCorrelation.current();
        assertThat(correlation.requestId(), is(Optional.of(ENVELOPE_ID.toString())));
        assertThat(correlation.clientCorrelationId(), is(Optional.of(CORRELATION_ID)));
    }

    @Test
    void theHandledEnvelopeTakesPrecedenceOverTheFrameworkRequestData() {
        MDC.put(FRAMEWORK_REQUEST_DATA, "{\"metadata\":{\"id\":\"" + REQUEST_ID + "\",\"correlation\":{\"client\":\"other\"}}}");

        RequestCorrelation.handling(metadataBuilder().withId(ENVELOPE_ID).withName("x").build());

        final RequestCorrelation correlation = RequestCorrelation.current();
        assertThat(correlation.requestId(), is(Optional.of(ENVELOPE_ID.toString())));
        assertThat(correlation.clientCorrelationId(), is(Optional.empty()));
    }

    @Test
    void handlingAnEnvelopeWithoutCorrelationDropsThePreviousOne() {
        RequestCorrelation.handling(metadataBuilder().withId(UUID.randomUUID()).withName("x").withClientCorrelationId(CORRELATION_ID).build());

        RequestCorrelation.handling(metadataBuilder().withId(ENVELOPE_ID).withName("y").build());

        assertThat(RequestCorrelation.current().clientCorrelationId(), is(Optional.empty()));
        assertThat(RequestCorrelation.current().requestId(), is(Optional.of(ENVELOPE_ID.toString())));
    }

    @Test
    void currentFallsBackToTheFrameworkRequestDataWhenNoEnvelopeIsHandled() {
        MDC.put(FRAMEWORK_REQUEST_DATA, "{\"metadata\":{\"id\":\"" + REQUEST_ID + "\"}}");

        assertThat(RequestCorrelation.current().requestId(), is(Optional.of(REQUEST_ID)));
    }

    @Test
    void handlingNoMetadataRecordsNothing() {
        RequestCorrelation.handling(null);

        assertEmpty(RequestCorrelation.current());
    }

    @Test
    void handlingMetadataWithoutAnIdForgetsThePreviousEnvelope() {
        RequestCorrelation.handling(metadataBuilder().withId(ENVELOPE_ID).withName("x").withClientCorrelationId(CORRELATION_ID).build());
        final Metadata noId = mock(Metadata.class);

        RequestCorrelation.handling(noId);

        assertEmpty(RequestCorrelation.current());
    }

    @Test
    void clearForgetsTheEnvelopeAndLeavesTheFrameworkRequestData() {
        MDC.put(FRAMEWORK_REQUEST_DATA, "{\"metadata\":{\"id\":\"" + REQUEST_ID + "\"}}");
        RequestCorrelation.handling(metadataBuilder().withId(ENVELOPE_ID).withName("x").withClientCorrelationId(CORRELATION_ID).build());

        RequestCorrelation.clear();

        assertThat(RequestCorrelation.current().requestId(), is(Optional.of(REQUEST_ID)));
        assertThat(RequestCorrelation.current().clientCorrelationId(), is(Optional.empty()));
        assertThat(mdcValues.containsKey(RequestCorrelation.FRAMEWORK_REQUEST_DATA), is(true));
    }

    private static void assertEmpty(final RequestCorrelation correlation) {
        assertThat(correlation.clientCorrelationId(), is(Optional.empty()));
        assertThat(correlation.requestId(), is(Optional.empty()));
    }
}
