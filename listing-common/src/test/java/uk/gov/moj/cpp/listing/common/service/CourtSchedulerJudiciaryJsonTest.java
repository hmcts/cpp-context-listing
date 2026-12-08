package uk.gov.moj.cpp.listing.common.service;

import static javax.json.Json.createObjectBuilder;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.util.Optional;

import javax.json.JsonObject;

import org.junit.jupiter.api.Test;

class CourtSchedulerJudiciaryJsonTest {

    private static final String JUDICIARY_ID = "89202350-af98-3d0e-b93e-a79697accf55";
    private static final String OTHER_ID = "11111111-1111-1111-1111-111111111111";

    @Test
    void shouldReadJudiciaryIdKey() {
        final JsonObject judiciary = createObjectBuilder().add("judiciaryId", JUDICIARY_ID).build();

        assertThat(CourtSchedulerJudiciaryJson.judiciaryId(judiciary), is(Optional.of(JUDICIARY_ID)));
    }

    @Test
    void shouldFallBackToIdKeyWhenJudiciaryIdAbsent() {
        final JsonObject judiciary = createObjectBuilder().add("id", JUDICIARY_ID).build();

        assertThat(CourtSchedulerJudiciaryJson.judiciaryId(judiciary), is(Optional.of(JUDICIARY_ID)));
    }

    @Test
    void shouldPreferJudiciaryIdOverIdWhenBothPresent() {
        final JsonObject judiciary = createObjectBuilder().add("judiciaryId", JUDICIARY_ID).add("id", OTHER_ID).build();

        assertThat(CourtSchedulerJudiciaryJson.judiciaryId(judiciary), is(Optional.of(JUDICIARY_ID)));
    }

    @Test
    void shouldReturnEmptyWhenNoIdKeyPresentOrBlankOrNull() {
        assertThat(CourtSchedulerJudiciaryJson.judiciaryId(createObjectBuilder().add("rotaJudiciaryId", "MA1").build()), is(Optional.empty()));
        assertThat(CourtSchedulerJudiciaryJson.judiciaryId(createObjectBuilder().add("judiciaryId", " ").build()), is(Optional.empty()));
        assertThat(CourtSchedulerJudiciaryJson.judiciaryId(createObjectBuilder().addNull("judiciaryId").addNull("id").build()), is(Optional.empty()));
    }

    @Test
    void shouldReadIsPrefixedFlags() {
        final JsonObject judiciary = createObjectBuilder().add("isBenchChairman", true).add("isDeputy", true).build();

        assertThat(CourtSchedulerJudiciaryJson.isBenchChairman(judiciary), is(true));
        assertThat(CourtSchedulerJudiciaryJson.isDeputy(judiciary), is(true));
    }

    @Test
    void shouldReadLegacyUnprefixedFlags() {
        final JsonObject judiciary = createObjectBuilder().add("benchChairman", true).add("deputy", true).build();

        assertThat(CourtSchedulerJudiciaryJson.isBenchChairman(judiciary), is(true));
        assertThat(CourtSchedulerJudiciaryJson.isDeputy(judiciary), is(true));
    }

    @Test
    void shouldPreferIsPrefixedFlagOverLegacyFlag() {
        final JsonObject judiciary = createObjectBuilder().add("isBenchChairman", false).add("benchChairman", true).build();

        assertThat(CourtSchedulerJudiciaryJson.isBenchChairman(judiciary), is(false));
    }

    @Test
    void shouldDefaultFlagsToFalseWhenAbsentOrNull() {
        final JsonObject judiciary = createObjectBuilder().addNull("isDeputy").build();

        assertThat(CourtSchedulerJudiciaryJson.isBenchChairman(judiciary), is(false));
        assertThat(CourtSchedulerJudiciaryJson.isDeputy(judiciary), is(false));
    }
}
