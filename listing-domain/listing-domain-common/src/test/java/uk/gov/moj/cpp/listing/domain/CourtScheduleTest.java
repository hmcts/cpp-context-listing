package uk.gov.moj.cpp.listing.domain;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.CoreMatchers.is;

import uk.gov.justice.services.common.converter.jackson.ObjectMapperProducer;

import java.time.LocalDate;
import java.util.Date;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

class CourtScheduleTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapperProducer().objectMapper();

    @Test
    void isDraftShouldDefaultToFalse() {
        final CourtSchedule courtSchedule = new CourtSchedule();
        assertThat(courtSchedule.isDraft(), is(false));
    }

    @Test
    void shouldSetAndGetIsDraft() {
        final CourtSchedule courtSchedule = new CourtSchedule();
        courtSchedule.setDraft(true);
        assertThat(courtSchedule.isDraft(), is(true));
    }

    @Test
    void shouldReadTheWeekCommencingFlagFromTheCourtSchedulerSessionResponse() throws Exception {
        final CourtSchedule session = OBJECT_MAPPER.readValue(
                "{\"courtScheduleId\":\"5f0e8a50-3a4c-4d0a-9a51-0d7b7f0f2c11\",\"sessionDate\":\"2026-12-07\",\"draft\":true,\"isWeekCommencing\":true,\"overbookingAllowed\":false,\"jurisdiction\":\"CROWN\"}",
                CourtSchedule.class);

        assertThat(session.isWeekCommencing(), is(true));
        assertThat(session.isDraft(), is(true));
        assertThat(session.getSessionDate(), is(LocalDate.of(2026, 12, 7)));
    }

    @Test
    void shouldReadTheWeekCommencingFlagUnderItsBeanName() throws Exception {
        final CourtSchedule session = OBJECT_MAPPER.readValue("{\"weekCommencing\":true}", CourtSchedule.class);

        assertThat(session.isWeekCommencing(), is(true));
    }

    @Test
    void shouldTreatASessionWithoutTheFlagAsNotWeekCommencing() throws Exception {
        final CourtSchedule session = OBJECT_MAPPER.readValue("{\"draft\":true}", CourtSchedule.class);

        assertThat(session.isWeekCommencing(), is(false));
        assertThat(new CourtSchedule().isWeekCommencing(), is(false));
    }

    @Test
    void shouldWriteTheWeekCommencingFlagOnceUnderTheCourtSchedulerName() throws Exception {
        final CourtSchedule session = new CourtSchedule();
        session.setWeekCommencing(true);

        final JsonNode written = OBJECT_MAPPER.readTree(OBJECT_MAPPER.writeValueAsString(session));

        assertThat(written.get("isWeekCommencing").asBoolean(), is(true));
        assertThat(written.has("weekCommencing"), is(false));
    }

    @Test
    void shouldGetAndSetJudiciaries() {
        final CourtSchedule courtSchedule = new CourtSchedule();
        assertThat(courtSchedule.getJudiciaries().isEmpty(), is(true));

        final CourtScheduleJudiciary judiciary = new CourtScheduleJudiciary();
        judiciary.setJudiciaryId("judge-1");
        judiciary.setJudiciaryType("CIRCUIT_JUDGE");
        judiciary.setBenchChairman(true);
        courtSchedule.getJudiciaries().add(judiciary);

        assertThat(courtSchedule.getJudiciaries().size(), is(1));
        assertThat(courtSchedule.getJudiciaries().get(0).getJudiciaryType(), is("CIRCUIT_JUDGE"));
    }

    @Test
    void getTotalSessionDurationShouldReturnZeroWhenTimesAreNull() {
        final CourtSchedule courtSchedule = new CourtSchedule();
        assertThat(courtSchedule.getTotalSessionDurationInMinutes(), is(0));
    }

    @Test
    void getTotalSessionDurationShouldCalculateCorrectly() {
        final CourtSchedule courtSchedule = new CourtSchedule();
        courtSchedule.setSessionStartTime(new Date(0));
        courtSchedule.setSessionEndTime(new Date(2 * 60 * 60 * 1000));
        assertThat(courtSchedule.getTotalSessionDurationInMinutes(), is(120));
    }

    @Test
    void compareToShouldCompareBySessionDate() {
        final CourtSchedule cs1 = new CourtSchedule();
        cs1.setSessionDate(LocalDate.of(2026, 3, 1));
        final CourtSchedule cs2 = new CourtSchedule();
        cs2.setSessionDate(LocalDate.of(2026, 3, 5));
        assertThat(cs1.compareTo(cs2) < 0, is(true));
    }

    @Test
    void compareToShouldReturnZeroWhenSessionDateIsNull() {
        final CourtSchedule cs1 = new CourtSchedule();
        final CourtSchedule cs2 = new CourtSchedule();
        cs2.setSessionDate(LocalDate.now());
        assertThat(cs1.compareTo(cs2), is(0));
    }
}
