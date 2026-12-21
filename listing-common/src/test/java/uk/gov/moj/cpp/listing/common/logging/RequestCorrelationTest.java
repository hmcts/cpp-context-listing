package uk.gov.moj.cpp.listing.common.logging;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static uk.gov.moj.cpp.listing.common.logging.RequestCorrelation.fromRequestData;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class RequestCorrelationTest {

    private static final String REQUEST_ID = "0b6d1f3a-6a8e-4d4b-9b0e-1c2d3e4f5a6b";
    private static final String CORRELATION_ID = "c0ffee00-1234-4abc-8def-0123456789ab";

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

    private static void assertEmpty(final RequestCorrelation correlation) {
        assertThat(correlation.clientCorrelationId(), is(Optional.empty()));
        assertThat(correlation.requestId(), is(Optional.empty()));
    }
}
