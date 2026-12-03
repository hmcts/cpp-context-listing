package uk.gov.moj.cpp.listing.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static java.util.UUID.randomUUID;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import uk.gov.moj.cpp.listing.common.splithearing.SplitHearingRejectedException;
import jakarta.json.Json;
import org.springframework.http.ResponseEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * The query API end to end in the real application: HTTP → controller → the ported framework REST adapter
 * (action from the {@code Accept} media type by the generated action mapper, typed parameters, envelope)
 * → dispatcher → listing's {@code HearingQueryApi} → {@code HearingQueryView} → the viewstore on PostgreSQL
 * with the production Liquibase schema → the framework's response strategy (200 + payload + {@code CPPID}
 * header, 404 from the view's JAX-RS {@code NotFoundException}). Same URLs as WildFly, under
 * {@code /listing-service}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class QueryApiControllerTest {

    private static final String CONTEXT = "/listing-service";
    private static final String QUERY = CONTEXT + "/query/api/rest/listing";
    private static final String UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RestAdapter restAdapter;

    @Test
    void searchByCaseReturnsThePayloadWithTheEnvelopeIdAsCppid() throws Exception {
        mockMvc.perform(get(QUERY + "/hearings/allocated-and-unallocated").contextPath(CONTEXT)
                        .param("caseId", randomUUID().toString())
                        .accept("application/vnd.listing.search.hearings+json")
                        .header("CJSCPPUID", randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/vnd.listing.search.hearings+json"))
                .andExpect(header().string("CPPID", matchesPattern(UUID_PATTERN)))
                .andExpect(content().json("{\"hearings\":[]}", true));
    }

    @Test
    void unknownHearingIsNotFound() throws Exception {
        mockMvc.perform(get(QUERY + "/hearings/" + randomUUID()).contextPath(CONTEXT)
                        .accept("application/vnd.listing.search.hearing+json")
                        .header("CJSCPPUID", randomUUID().toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    void requiredParameterMissingIsBadRequest() throws Exception {
        mockMvc.perform(get(QUERY + "/hearings/cotr-search").contextPath(CONTEXT)
                        .param("courtCentreId", randomUUID().toString())
                        .accept("application/vnd.listing.search.hearings+json")
                        .header("CJSCPPUID", randomUUID().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("{\"error\":\"The required parameter startDate has no value.\"}", true));
    }

    @Test
    void booleanParameterWithANonBooleanValueGetsTheFrameworksBadRequest() throws Exception {
        mockMvc.perform(get(QUERY + "/hearings").contextPath(CONTEXT)
                        .param("allocated", "maybe").param("searchDate", "2026-12-01")
                        .accept("application/vnd.listing.search.hearings+json")
                        .header("CJSCPPUID", randomUUID().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("{\"error\":\"Invalid parameter value.\"}", true));
    }

    /**
     * A formerly hand-written resource, called unchanged: the body is schema-validated as the framework's
     * reader interceptor did ({@code minItems: 1}, a {@code $ref} into the core-domain schemas), read as JSON-P,
     * and the response {@code Content-Type} negotiated from {@code @Produces}. Courtscheduler is not running
     * here, so the adapter's documented fail-safe answers {@code anyDraft: true}.
     */
    @Test
    void courtScheduleDraftStatusIsValidatedAndAnswered() throws Exception {
        mockMvc.perform(post(QUERY + "/courtScheduleDraftStatus").contextPath(CONTEXT)
                        .contentType("application/vnd.listing.query.court.schedule.draft.status+json")
                        .accept("application/vnd.listing.query.court.schedule.draft.status.response+json")
                        .header("CJSCPPUID", randomUUID().toString())
                        .content("{\"courtScheduleIdList\":[]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post(QUERY + "/courtScheduleDraftStatus").contextPath(CONTEXT)
                        .contentType("application/vnd.listing.query.court.schedule.draft.status+json")
                        .accept("application/vnd.listing.query.court.schedule.draft.status.response+json")
                        .header("CJSCPPUID", randomUUID().toString())
                        .content("{\"courtScheduleIdList\":[\"" + randomUUID() + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/vnd.listing.query.court.schedule.draft.status.response+json"))
                .andExpect(content().json("{\"anyDraft\":true}", true));
    }

    /**
     * The listing JAX-RS mapper for the thrown type answers, as JAX-RS chose it: progression's 409 becomes the
     * mapper's 422 (its own rule) with its JSON body.
     */
    @Test
    void listingExceptionMapperIsChosenByTheThrownType() throws Exception {
        final ResponseEntity<Object> response = restAdapter.mappedException(new SplitHearingRejectedException(409,
                Json.createObjectBuilder().add("message", "hearing has a single defendant").build(), "rejected"));

        assertThat(response.getStatusCode().value(), is(422));
        assertThat(String.valueOf(response.getBody()),
                containsString("\"message\":\"hearing has a single defendant\""));
    }
}
