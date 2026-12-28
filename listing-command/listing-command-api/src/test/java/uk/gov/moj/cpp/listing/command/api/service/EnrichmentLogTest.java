package uk.gov.moj.cpp.listing.command.api.service;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static uk.gov.justice.listing.commands.HearingDay.hearingDay;
import static uk.gov.justice.listing.commands.HearingListingNeeds.hearingListingNeeds;
import static uk.gov.justice.listing.commands.NonDefaultDay.nonDefaultDay;
import static uk.gov.justice.listing.commands.UpdateHearingForListing.updateHearingForListing;

import uk.gov.justice.core.courts.JurisdictionType;
import uk.gov.justice.listing.commands.HearingListingNeeds;
import uk.gov.justice.listing.commands.UpdateHearingForListing;

import java.time.LocalDate;
import java.util.ArrayList;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class EnrichmentLogTest {

    private static final UUID HEARING_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID COURT_SCHEDULE_ID = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final UUID ROOM_ID = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static final UUID COURT_CENTRE_ID = UUID.fromString("44444444-4444-4444-8444-444444444444");

    @Test
    void updateSummaryIsOneLineOfSchedulingFields() {
        final UpdateHearingForListing hearing = updateHearingForListing()
                .withHearingId(HEARING_ID)
                .withJurisdictionType(JurisdictionType.CROWN)
                .withCourtRoomId(ROOM_ID)
                .withStartDate(LocalDate.of(2027, 1, 11))
                .withEndDate(LocalDate.of(2027, 1, 12))
                .withHearingDays(List.of(hearingDay()
                        .withHearingDate(LocalDate.of(2027, 1, 11))
                        .withCourtScheduleId(COURT_SCHEDULE_ID)
                        .withCourtRoomId(ROOM_ID)
                        .withDurationMinutes(360)
                        .withIsDraft(false)
                        .build()))
                .withNonDefaultDays(List.of(nonDefaultDay().withCourtScheduleId("cs-1").withDuration(30).build()))
                .withNonSittingDays(List.of(LocalDate.of(2027, 1, 12)))
                .withPublicListNote("a note about a person")
                .withSpecialRequirements(List.of("a requirement"))
                .build();

        final String summary = EnrichmentLog.summary(hearing);

        assertThat(summary, not(containsString("\n")));
        assertThat(summary, containsString("\"hearingId\":\"" + HEARING_ID + "\""));
        assertThat(summary, containsString("\"jurisdictionType\":\"CROWN\""));
        assertThat(summary, containsString("\"startDate\":\"2027-01-11\""));
        assertThat(summary, containsString("\"hearingDays\":1"));
        assertThat(summary, containsString("\"courtScheduleId\":\"" + COURT_SCHEDULE_ID + "\""));
        assertThat(summary, containsString("\"durationMinutes\":360"));
        assertThat(summary, containsString("\"isDraft\":false"));
        assertThat(summary, containsString("\"courtScheduleId\":\"cs-1\""));
        assertThat(summary, containsString("\"nonSittingDays\":[\"2027-01-12\"]"));
        assertThat(summary, not(containsString("a note about a person")));
        assertThat(summary, not(containsString("a requirement")));
    }

    @Test
    void listSummaryIsOneLineOfSchedulingFields() {
        final HearingListingNeeds hearing = hearingListingNeeds()
                .withId(HEARING_ID)
                .withJurisdictionType(JurisdictionType.MAGISTRATES)
                .withEstimatedMinutes(30)
                .withHearingDays(List.of(hearingDay()
                        .withHearingDate(LocalDate.of(2027, 1, 11))
                        .withSequence(1)
                        .withStartTime(ZonedDateTime.of(2027, 1, 11, 10, 0, 0, 0, ZoneOffset.UTC))
                        .withEndTime(ZonedDateTime.of(2027, 1, 11, 10, 30, 0, 0, ZoneOffset.UTC))
                        .withCourtCentreId(COURT_CENTRE_ID)
                        .build()))
                .withNonSittingDays(List.of("2027-01-12"))
                .withSpecialRequirements(List.of("a requirement"))
                .build();

        final String summary = EnrichmentLog.summary(hearing);

        assertThat(summary, not(containsString("\n")));
        assertThat(summary, containsString("\"hearingId\":\"" + HEARING_ID + "\""));
        assertThat(summary, containsString("\"estimatedMinutes\":30"));
        assertThat(summary, containsString("\"hearingDays\":1"));
        assertThat(summary, containsString("\"sequence\":1"));
        assertThat(summary, containsString("\"startTime\":\"2027-01-11T10:00Z\""));
        assertThat(summary, containsString("\"endTime\":\"2027-01-11T10:30Z\""));
        assertThat(summary, containsString("\"courtCentreId\":\"" + COURT_CENTRE_ID + "\""));
        assertThat(summary, containsString("\"nonSittingDays\":[\"2027-01-12\"]"));
        assertThat(summary, not(containsString("a requirement")));
    }

    @Test
    void summariesCopeWithAnEmptyHearing() {
        assertThat(EnrichmentLog.summary(updateHearingForListing().build()), containsString("{"));
        assertThat(EnrichmentLog.summary(hearingListingNeeds().build()), containsString("{"));
    }

    @Test
    void resultPathAndDetailAcceptNulls() {
        assertDoesNotThrow(() -> EnrichmentLog.result((UpdateHearingForListing) null));
        assertDoesNotThrow(() -> EnrichmentLog.result((HearingListingNeeds) null));
        assertDoesNotThrow(() -> EnrichmentLog.path(EnrichmentPath.CROWN_UPDATE_DEFAULT, null));
        assertDoesNotThrow(() -> EnrichmentLog.path(EnrichmentPath.CROWN_UPDATE_DEFAULT, null, null));
        assertDoesNotThrow(() -> EnrichmentLog.detail("CROWN_UPDATE_NO_COURT_SCHEDULE_ID", null, null));
        assertThat(EnrichmentLog.summary((UpdateHearingForListing) null), is("none"));
        assertThat(EnrichmentLog.summary((HearingListingNeeds) null), is("none"));
    }

    @Test
    void summarySkipsNullDaysInsteadOfFailingTheRequest() {
        final UpdateHearingForListing hearing = updateHearingForListing()
                .withHearingId(HEARING_ID)
                .withHearingDays(new ArrayList<>(Arrays.asList(null, hearingDay().withHearingDate(LocalDate.of(2027, 1, 11)).build())))
                .withNonDefaultDays(new ArrayList<>(Arrays.asList(null, nonDefaultDay().withCourtScheduleId("cs-1").build())))
                .build();

        final String summary = assertDoesNotThrow(() -> EnrichmentLog.summary(hearing));

        assertThat(summary, containsString("\"date\":\"2027-01-11\""));
        assertThat(summary, containsString("\"courtScheduleId\":\"cs-1\""));
    }

    @Test
    void summaryOfALongTrialIsCappedOnOneLine() {
        final UpdateHearingForListing hearing = updateHearingForListing()
                .withHearingId(HEARING_ID)
                .withHearingDays(IntStream.range(0, 200)
                        .mapToObj(i -> hearingDay()
                                .withHearingDate(LocalDate.of(2027, 1, 11).plusDays(i))
                                .withCourtScheduleId(COURT_SCHEDULE_ID)
                                .withCourtRoomId(ROOM_ID)
                                .withCourtCentreId(COURT_CENTRE_ID)
                                .withDurationMinutes(360)
                                .build())
                        .toList())
                .build();

        final String summary = EnrichmentLog.summary(hearing);

        assertThat(summary, not(containsString("\n")));
        assertThat(summary, containsString("\"hearingDays\":200"));
        assertThat(summary, containsString("(truncated, "));
        assertThat(summary.length(), lessThanOrEqualTo(EnrichmentLog.SUMMARY_MAX_LENGTH + 40));
    }

    @Test
    void everyPathHasAReason() {
        for (final EnrichmentPath path : EnrichmentPath.values()) {
            assertThat(path.name(), path.reason().isBlank(), is(false));
        }
    }
}
