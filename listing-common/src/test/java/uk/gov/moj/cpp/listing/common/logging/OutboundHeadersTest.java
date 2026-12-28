package uk.gov.moj.cpp.listing.common.logging;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static uk.gov.moj.cpp.listing.common.logging.OutboundHeaders.CJS_CPP_UID;
import static uk.gov.moj.cpp.listing.common.logging.OutboundHeaders.CPP_CAUSATION;
import static uk.gov.moj.cpp.listing.common.logging.OutboundHeaders.CPP_CLIENT_CORRELATION_ID;
import static uk.gov.moj.cpp.listing.common.logging.RequestCorrelation.fromRequestData;

import org.apache.http.client.methods.HttpPost;
import org.junit.jupiter.api.Test;

class OutboundHeadersTest {

    private static final RequestCorrelation IN_REQUEST =
            fromRequestData("{\"metadata\":{\"id\":\"req-1\",\"correlation\":{\"client\":\"corr-1\"}}}");

    @Test
    void addsUserCorrelationAndCausationHeaders() {
        final HttpPost post = new HttpPost("http://courtscheduler");

        OutboundHeaders.addTo(post, "user-1", IN_REQUEST);

        assertThat(post.getFirstHeader(CJS_CPP_UID).getValue(), is("user-1"));
        assertThat(post.getFirstHeader(CPP_CLIENT_CORRELATION_ID).getValue(), is("corr-1"));
        assertThat(post.getFirstHeader(CPP_CAUSATION).getValue(), is("req-1"));
        assertThat(OutboundHeaders.correlationForLog(IN_REQUEST), is("correlationId=corr-1"));
    }

    @Test
    void addsOnlyTheUserOutsideAFrameworkRequest() {
        final HttpPost post = new HttpPost("http://courtscheduler");

        OutboundHeaders.addTo(post, "user-1");

        assertThat(post.getFirstHeader(CJS_CPP_UID).getValue(), is("user-1"));
        assertThat(post.getFirstHeader(CPP_CLIENT_CORRELATION_ID), is(nullValue()));
        assertThat(post.getFirstHeader(CPP_CAUSATION), is(nullValue()));
        assertThat(OutboundHeaders.correlationForLog(), is("correlationId=none"));
    }

    @Test
    void skipsTheUserHeaderWhenThereIsNoUser() {
        final HttpPost post = new HttpPost("http://courtscheduler");

        OutboundHeaders.addTo(post, null, IN_REQUEST);

        assertThat(post.getFirstHeader(CJS_CPP_UID), is(nullValue()));
        assertThat(post.getFirstHeader(CPP_CLIENT_CORRELATION_ID).getValue(), is("corr-1"));
    }
}
