package uk.gov.moj.cpp.listing.command.api.service;

import static java.util.Collections.emptyList;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.sameInstance;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static uk.gov.justice.services.messaging.JsonObjects.createArrayBuilder;
import static uk.gov.justice.services.messaging.JsonObjects.createObjectBuilder;

import uk.gov.justice.core.courts.JurisdictionType;
import uk.gov.justice.listing.commands.HearingDay;
import uk.gov.justice.listing.commands.NonDefaultDay;
import uk.gov.justice.listing.commands.UpdateHearingForListing;
import uk.gov.justice.listing.courts.SelectedCourtCentre;
import uk.gov.justice.services.adapter.rest.exception.BadRequestException;
import uk.gov.moj.cpp.listing.domain.CourtSchedule;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.json.JsonObject;
import javax.json.JsonObjectBuilder;

import org.junit.jupiter.api.Test;

class CrownWeekCommencingUpdateRulesTest {

    private static final UUID HEARING_ID = UUID.randomUUID();
    private static final UUID COURT_CENTRE_ID = UUID.randomUUID();
    private static final UUID SELECTED_COURT_CENTRE_ID = UUID.randomUUID();
    private static final UUID COURT_ROOM_ID = UUID.randomUUID();
    private static final UUID SESSION_ID = UUID.randomUUID();
    private static final UUID OTHER_SESSION_ID = UUID.randomUUID();
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    @Test
    void shouldCollectEachRequestedSessionOnceFromNonDefaultDaysAndHearingDays() {
        final UpdateHearingForListing hearing = request()
                .withNonDefaultDays(Arrays.asList(sessionDay(SESSION_ID, MONDAY, 25), sessionDay(OTHER_SESSION_ID, MONDAY, 25), dayWithoutSession(MONDAY)))
                .withHearingDays(Arrays.asList(hearingDay(SESSION_ID, MONDAY, 25), hearingDay(null, MONDAY, 25)))
                .build();

        assertThat(CrownWeekCommencingUpdateRules.requestedCourtScheduleIds(hearing), contains(SESSION_ID.toString(), OTHER_SESSION_ID.toString()));
        assertThat(CrownWeekCommencingUpdateRules.requestedCourtScheduleIds(request().build()), is(empty()));
    }

    @Test
    void shouldFindTheWeekCommencingSessionOfARequestThatNamesOnlyThatSession() {
        final CourtSchedule session = session(SESSION_ID, MONDAY, true);
        final UpdateHearingForListing hearing = request().withNonDefaultDays(List.of(sessionDay(SESSION_ID, MONDAY, 360))).build();

        assertThat(CrownWeekCommencingUpdateRules.singleWeekCommencingSession(hearing, List.of(session)), is(Optional.of(session)));
    }

    @Test
    void shouldFindNoWeekCommencingSessionWhenNoneOfTheSessionsIsWeekCommencing() {
        final UpdateHearingForListing twoFixedSessions = request()
                .withNonDefaultDays(Arrays.asList(sessionDay(SESSION_ID, MONDAY, 360), sessionDay(OTHER_SESSION_ID, MONDAY.plusDays(1), 360)))
                .build();

        assertThat(CrownWeekCommencingUpdateRules.singleWeekCommencingSession(twoFixedSessions,
                Arrays.asList(session(SESSION_ID, MONDAY, false), session(OTHER_SESSION_ID, MONDAY.plusDays(1), false))), is(Optional.empty()));
        assertThat(CrownWeekCommencingUpdateRules.singleWeekCommencingSession(twoFixedSessions, emptyList()), is(Optional.empty()));
    }

    @Test
    void shouldRejectAWeekCommencingSessionSentWithAnotherSession() {
        final UpdateHearingForListing mixed = request()
                .withNonDefaultDays(Arrays.asList(sessionDay(SESSION_ID, MONDAY, 25), sessionDay(OTHER_SESSION_ID, MONDAY.plusDays(1), 25)))
                .build();

        final BadRequestException rejected = assertThrows(BadRequestException.class, () -> CrownWeekCommencingUpdateRules.singleWeekCommencingSession(mixed,
                Arrays.asList(session(SESSION_ID, MONDAY, true), session(OTHER_SESSION_ID, MONDAY.plusDays(1), false))));

        assertThat(rejected.getMessage(), containsString("a week commencing session cannot be combined with another session for hearingId " + HEARING_ID));
    }

    @Test
    void shouldRejectTwoSessionsOnTheSameDateWhenOneIsWeekCommencing() {
        final UpdateHearingForListing sameDate = request()
                .withNonDefaultDays(Arrays.asList(sessionDay(SESSION_ID, MONDAY, 25), sessionDay(OTHER_SESSION_ID, MONDAY, 25)))
                .build();

        assertThrows(BadRequestException.class, () -> CrownWeekCommencingUpdateRules.singleWeekCommencingSession(sameDate,
                Arrays.asList(session(SESSION_ID, MONDAY, true), session(OTHER_SESSION_ID, MONDAY, true))));
    }

    @Test
    void shouldRejectAWeekCommencingSessionWhenAnotherRequestedSessionWasNotReturned() {
        final UpdateHearingForListing twoRequested = request()
                .withNonDefaultDays(Arrays.asList(sessionDay(SESSION_ID, MONDAY, 25), sessionDay(OTHER_SESSION_ID, MONDAY.plusDays(1), 25)))
                .build();

        assertThrows(BadRequestException.class,
                () -> CrownWeekCommencingUpdateRules.singleWeekCommencingSession(twoRequested, List.of(session(SESSION_ID, MONDAY, true))));
    }

    @Test
    void shouldRejectAWeekCommencingSessionSentWithADayThatHasNoSession() {
        final UpdateHearingForListing withBareNonDefaultDay = request()
                .withNonDefaultDays(Arrays.asList(sessionDay(SESSION_ID, MONDAY, 25), dayWithoutSession(MONDAY.plusDays(1))))
                .build();
        final UpdateHearingForListing withBareHearingDay = request()
                .withNonDefaultDays(List.of(sessionDay(SESSION_ID, MONDAY, 25)))
                .withHearingDays(Arrays.asList(hearingDay(SESSION_ID, MONDAY, 25), hearingDay(null, MONDAY.plusDays(1), 25)))
                .build();
        final List<CourtSchedule> sessions = List.of(session(SESSION_ID, MONDAY, true));

        final BadRequestException rejected = assertThrows(BadRequestException.class,
                () -> CrownWeekCommencingUpdateRules.singleWeekCommencingSession(withBareNonDefaultDay, sessions));
        assertThat(rejected.getMessage(), containsString("a week commencing hearing has exactly one session day"));
        assertThrows(BadRequestException.class, () -> CrownWeekCommencingUpdateRules.singleWeekCommencingSession(withBareHearingDay, sessions));
    }

    @Test
    void shouldRejectTheSameWeekCommencingSessionSentOnTwoDays() {
        final UpdateHearingForListing twoNonDefaultDays = request()
                .withNonDefaultDays(Arrays.asList(sessionDay(SESSION_ID, MONDAY, 25), sessionDay(SESSION_ID, MONDAY.plusDays(1), 25)))
                .build();
        final UpdateHearingForListing twoHearingDays = request()
                .withHearingDays(Arrays.asList(hearingDay(SESSION_ID, MONDAY, 25), hearingDay(SESSION_ID, MONDAY.plusDays(1), 25)))
                .build();
        final List<CourtSchedule> sessions = List.of(session(SESSION_ID, MONDAY, true));

        assertThrows(BadRequestException.class, () -> CrownWeekCommencingUpdateRules.singleWeekCommencingSession(twoNonDefaultDays, sessions));
        assertThrows(BadRequestException.class, () -> CrownWeekCommencingUpdateRules.singleWeekCommencingSession(twoHearingDays, sessions));
    }

    @Test
    void shouldAcceptAWeekCommencingSessionAskedForMoreThanOneCourtDay() {
        final CourtSchedule session = session(SESSION_ID, MONDAY, true);

        for (final int minutes : new int[]{360, 361, 600, 1800}) {
            final UpdateHearingForListing longNonDefaultDay = request().withNonDefaultDays(List.of(sessionDay(SESSION_ID, MONDAY, minutes))).build();
            final UpdateHearingForListing longHearingDay = request().withHearingDays(List.of(hearingDay(SESSION_ID, MONDAY, minutes))).build();

            assertThat(CrownWeekCommencingUpdateRules.singleWeekCommencingSession(longNonDefaultDay, List.of(session)), is(Optional.of(session)));
            assertThat(CrownWeekCommencingUpdateRules.singleWeekCommencingSession(longHearingDay, List.of(session)), is(Optional.of(session)));
        }
    }

    @Test
    void shouldStillRejectALongWeekCommencingSessionThatIsNotTheOnlySessionOrTheOnlyDay() {
        final UpdateHearingForListing withAnotherSession = request()
                .withNonDefaultDays(Arrays.asList(sessionDay(SESSION_ID, MONDAY, 600), sessionDay(OTHER_SESSION_ID, MONDAY.plusDays(1), 25)))
                .build();
        final UpdateHearingForListing onTwoDays = request()
                .withHearingDays(Arrays.asList(hearingDay(SESSION_ID, MONDAY, 600), hearingDay(SESSION_ID, MONDAY.plusDays(1), 600)))
                .build();

        final BadRequestException combined = assertThrows(BadRequestException.class, () -> CrownWeekCommencingUpdateRules.singleWeekCommencingSession(withAnotherSession,
                Arrays.asList(session(SESSION_ID, MONDAY, true), session(OTHER_SESSION_ID, MONDAY.plusDays(1), false))));
        final BadRequestException twoDays = assertThrows(BadRequestException.class,
                () -> CrownWeekCommencingUpdateRules.singleWeekCommencingSession(onTwoDays, List.of(session(SESSION_ID, MONDAY, true))));

        assertThat(combined.getMessage(), containsString("a week commencing session cannot be combined with another session"));
        assertThat(twoDays.getMessage(), containsString("a week commencing hearing has exactly one session day"));
    }

    @Test
    void shouldAcceptAWeekCommencingSessionCarriedByOneNonDefaultDayAndTheSameHearingDay() {
        final CourtSchedule session = session(SESSION_ID, MONDAY, true);
        final UpdateHearingForListing hearing = request()
                .withNonDefaultDays(List.of(sessionDay(SESSION_ID, MONDAY, null)))
                .withHearingDays(List.of(hearingDay(SESSION_ID, MONDAY, null)))
                .build();

        assertThat(CrownWeekCommencingUpdateRules.singleWeekCommencingSession(hearing, List.of(session)), is(Optional.of(session)));
    }

    @Test
    void shouldTakeTheWeekFromTheSessionAndRemoveFixedDatesAndRoomWhenTheSessionChanged() {
        final UpdateHearingForListing enriched = request()
                .withStartDate(MONDAY)
                .withEndDate(MONDAY)
                .withCourtRoomId(COURT_ROOM_ID)
                .withSelectedCourtCentre(SelectedCourtCentre.selectedCourtCentre().withId(SELECTED_COURT_CENTRE_ID).withCourtRoomId(COURT_ROOM_ID).build())
                .withNonDefaultDays(List.of(sessionDay(SESSION_ID, MONDAY, 25)))
                .withNonSittingDays(List.of(MONDAY.plusDays(1)))
                .withHearingDays(List.of(HearingDay.hearingDay().withValuesFrom(hearingDay(SESSION_ID, MONDAY, 25)).withCourtRoomId(COURT_ROOM_ID).withIsDraft(true).build()))
                .build();
        final JsonObject storedOnAnotherSession = storedHearing(OTHER_SESSION_ID, "2026-11-30", "2026-12-13", createObjectBuilder().add("weekCommencingDurationInWeeks", 2));

        final UpdateHearingForListing reshaped = CrownWeekCommencingUpdateRules.asUnallocatedWeekCommencing(
                enriched, session(SESSION_ID, MONDAY, true), Optional.of(storedOnAnotherSession));

        assertThat(reshaped.getWeekCommencingStartDate(), is(MONDAY));
        assertThat(reshaped.getWeekCommencingEndDate(), is(MONDAY.plusDays(6)));
        assertThat(reshaped.getWeekCommencingDurationInWeeks(), is(1));
        assertThat(reshaped.getStartDate(), is(nullValue()));
        assertThat(reshaped.getEndDate(), is(nullValue()));
        assertThat(reshaped.getCourtRoomId(), is(nullValue()));
        assertThat(reshaped.getSelectedCourtCentre(), is(nullValue()));
        assertThat(reshaped.getCourtCentreId(), is(SELECTED_COURT_CENTRE_ID));
        assertThat(reshaped.getNonDefaultDays(), is(empty()));
        assertThat(reshaped.getNonSittingDays(), is(empty()));
        assertThat(reshaped.getHearingDays().size(), is(1));
        assertThat(reshaped.getHearingDays().get(0).getCourtScheduleId(), is(SESSION_ID));
        assertThat(reshaped.getHearingDays().get(0).getHearingDate(), is(MONDAY));
        assertThat(reshaped.getHearingDays().get(0).getDurationMinutes(), is(25));
        assertThat(reshaped.getHearingDays().get(0).getIsDraft(), is(true));
        assertThat(reshaped.getHearingDays().get(0).getCourtRoomId(), is(nullValue()));
        assertThat(reshaped.getHearingId(), is(HEARING_ID));
        assertThat(reshaped.getJurisdictionType(), is(JurisdictionType.CROWN));
    }

    @Test
    void shouldKeepTheCourtCentreOfARequestThatHasNoSelectedCourtCentre() {
        final UpdateHearingForListing reshaped = CrownWeekCommencingUpdateRules.asUnallocatedWeekCommencing(
                request().withHearingDays(List.of(hearingDay(SESSION_ID, MONDAY, 25))).build(), session(SESSION_ID, MONDAY, true), Optional.empty());

        assertThat(reshaped.getCourtCentreId(), is(COURT_CENTRE_ID));
        assertThat(reshaped.getWeekCommencingStartDate(), is(MONDAY));
        assertThat(reshaped.getWeekCommencingDurationInWeeks(), is(1));
        assertThat(reshaped.getWeekCommencingEndDate(), is(MONDAY.plusDays(6)));
    }

    @Test
    void shouldKeepTheStoredWeekAndAlwaysLastOneWeekWhenTheSessionHasNotChanged() {
        final UpdateHearingForListing enriched = request().withHearingDays(List.of(hearingDay(SESSION_ID, MONDAY, 25))).build();
        final JsonObject storedWithNumber = storedHearing(SESSION_ID, "2026-12-08", "2026-12-21", createObjectBuilder().add("weekCommencingDurationInWeeks", 2));
        final JsonObject storedWithText = storedHearing(SESSION_ID, "2026-12-08", "2026-12-21", createObjectBuilder().add("weekCommencingDurationInWeeks", "2"));
        final JsonObject storedWithUnreadableDuration = storedHearing(SESSION_ID, "2026-12-08", "2026-12-21", createObjectBuilder().add("weekCommencingDurationInWeeks", "two"));

        for (final JsonObject stored : Arrays.asList(storedWithNumber, storedWithText, storedWithUnreadableDuration)) {
            final UpdateHearingForListing reshaped = CrownWeekCommencingUpdateRules.asUnallocatedWeekCommencing(enriched, session(SESSION_ID, MONDAY, true), Optional.of(stored));

            assertThat(reshaped.getWeekCommencingStartDate(), is(LocalDate.of(2026, 12, 8)));
            assertThat(reshaped.getWeekCommencingEndDate(), is(LocalDate.of(2026, 12, 14)));
            assertThat(reshaped.getWeekCommencingDurationInWeeks(), is(1));
        }
    }

    @Test
    void shouldTakeTheWeekFromTheSessionWhenTheStoredHearingHasNoWeekOrIsNotOnThatSession() {
        final UpdateHearingForListing enriched = request().withHearingDays(List.of(hearingDay(SESSION_ID, MONDAY, 25))).build();
        final JsonObject storedOnTheSessionWithoutWeek = createObjectBuilder()
                .add("hearingDays", createArrayBuilder().add(createObjectBuilder().add("courtScheduleId", SESSION_ID.toString())))
                .add("weekCommencingDurationInWeeks", "2")
                .build();
        final JsonObject storedWithoutDays = createObjectBuilder().add("weekCommencingStartDate", "2026-11-30").add("weekCommencingDurationInWeeks", 2).build();
        final JsonObject storedWithDayWithoutSession = createObjectBuilder()
                .add("hearingDays", createArrayBuilder().add(createObjectBuilder().add("hearingDate", "2026-11-30")))
                .add("weekCommencingStartDate", "2026-11-30").add("weekCommencingDurationInWeeks", 2).build();

        for (final JsonObject stored : Arrays.asList(storedOnTheSessionWithoutWeek, storedWithoutDays, storedWithDayWithoutSession)) {
            final UpdateHearingForListing reshaped = CrownWeekCommencingUpdateRules.asUnallocatedWeekCommencing(enriched, session(SESSION_ID, MONDAY, true), Optional.of(stored));

            assertThat(reshaped.getWeekCommencingStartDate(), is(MONDAY));
            assertThat(reshaped.getWeekCommencingDurationInWeeks(), is(1));
            assertThat(reshaped.getWeekCommencingEndDate(), is(MONDAY.plusDays(6)));
        }
    }

    @Test
    void shouldLeaveARequestWithNoDaysWithNoDays() {
        final UpdateHearingForListing reshaped = CrownWeekCommencingUpdateRules.asUnallocatedWeekCommencing(request().build(), session(SESSION_ID, MONDAY, true), Optional.empty());

        assertThat(reshaped.getHearingDays(), is(empty()));
    }

    @Test
    void shouldDropWeekCommencingFieldsSentWithASessionAndKeepTheFixedDates() {
        final UpdateHearingForListing hearing = request()
                .withStartDate(MONDAY).withEndDate(MONDAY.plusDays(1)).withNonSittingDays(List.of(MONDAY.plusDays(1)))
                .withWeekCommencingStartDate(MONDAY.minusWeeks(1))
                .withNonDefaultDays(List.of(sessionDay(SESSION_ID, MONDAY, 25)))
                .build();

        final UpdateHearingForListing decided = CrownWeekCommencingUpdateRules.decidedBySession(hearing);

        assertThat(CrownWeekCommencingUpdateRules.hasWeekCommencingFields(decided), is(false));
        assertThat(decided.getStartDate(), is(MONDAY));
        assertThat(decided.getEndDate(), is(MONDAY.plusDays(1)));
        assertThat(decided.getNonSittingDays(), contains(MONDAY.plusDays(1)));
        assertThat(decided.getNonDefaultDays().size(), is(1));
    }

    @Test
    void shouldTakeMissingFixedDatesFromTheDayThatCarriesTheSession() {
        final UpdateHearingForListing fromNonDefaultDay = request()
                .withWeekCommencingStartDate(MONDAY.minusWeeks(1)).withWeekCommencingEndDate(MONDAY.minusDays(1)).withWeekCommencingDurationInWeeks(1)
                .withNonDefaultDays(Arrays.asList(dayWithoutSession(MONDAY.minusDays(3)), sessionDay(SESSION_ID, MONDAY, 25)))
                .build();
        final UpdateHearingForListing fromHearingDay = request()
                .withWeekCommencingEndDate(MONDAY.minusDays(1)).withWeekCommencingDurationInWeeks(2)
                .withHearingDays(Arrays.asList(hearingDay(null, MONDAY.minusDays(3), 25), hearingDay(SESSION_ID, MONDAY.plusDays(2), 25)))
                .build();

        final UpdateHearingForListing decidedFromNonDefaultDay = CrownWeekCommencingUpdateRules.decidedBySession(fromNonDefaultDay);
        final UpdateHearingForListing decidedFromHearingDay = CrownWeekCommencingUpdateRules.decidedBySession(fromHearingDay);

        assertThat(CrownWeekCommencingUpdateRules.hasWeekCommencingFields(decidedFromNonDefaultDay), is(false));
        assertThat(decidedFromNonDefaultDay.getStartDate(), is(MONDAY));
        assertThat(decidedFromNonDefaultDay.getEndDate(), is(MONDAY));
        assertThat(decidedFromNonDefaultDay.getNonSittingDays(), is(empty()));
        assertThat(CrownWeekCommencingUpdateRules.hasWeekCommencingFields(decidedFromHearingDay), is(false));
        assertThat(decidedFromHearingDay.getWeekCommencingDurationInWeeks(), is(nullValue()));
        assertThat(decidedFromHearingDay.getStartDate(), is(MONDAY.plusDays(2)));
        assertThat(decidedFromHearingDay.getEndDate(), is(MONDAY.plusDays(2)));
    }

    @Test
    void shouldLeaveARequestUntouchedWhenItHasNoSessionOrNoWeekCommencingFields() {
        final UpdateHearingForListing legacyWeekCommencing = request()
                .withWeekCommencingStartDate(MONDAY).withWeekCommencingEndDate(MONDAY.plusDays(6)).withWeekCommencingDurationInWeeks(1)
                .withNonDefaultDays(emptyList())
                .build();
        final UpdateHearingForListing fixedDateWithSession = request()
                .withStartDate(MONDAY).withEndDate(MONDAY).withNonDefaultDays(List.of(sessionDay(SESSION_ID, MONDAY, 25)))
                .build();

        assertThat(CrownWeekCommencingUpdateRules.decidedBySession(legacyWeekCommencing), is(sameInstance(legacyWeekCommencing)));
        assertThat(CrownWeekCommencingUpdateRules.decidedBySession(fixedDateWithSession), is(sameInstance(fixedDateWithSession)));
        assertThat(CrownWeekCommencingUpdateRules.hasWeekCommencingFields(legacyWeekCommencing), is(true));
        assertThat(CrownWeekCommencingUpdateRules.hasWeekCommencingFields(fixedDateWithSession), is(false));
    }

    @Test
    void shouldTellWhetherTheStoredHearingIsWeekCommencing() {
        assertThat(CrownWeekCommencingUpdateRules.isStoredAsWeekCommencing(Optional.of(storedHearing(SESSION_ID, "2026-12-07", "2026-12-13", createObjectBuilder()))), is(true));
        assertThat(CrownWeekCommencingUpdateRules.isStoredAsWeekCommencing(Optional.of(createObjectBuilder().add("startDate", "2026-12-07").build())), is(false));
        assertThat(CrownWeekCommencingUpdateRules.isStoredAsWeekCommencing(Optional.of(createObjectBuilder().addNull("weekCommencingStartDate").build())), is(false));
        assertThat(CrownWeekCommencingUpdateRules.isStoredAsWeekCommencing(Optional.empty()), is(false));
    }

    private static UpdateHearingForListing.Builder request() {
        return UpdateHearingForListing.updateHearingForListing()
                .withHearingId(HEARING_ID)
                .withJurisdictionType(JurisdictionType.CROWN)
                .withCourtCentreId(COURT_CENTRE_ID);
    }

    private static NonDefaultDay sessionDay(final UUID courtScheduleId, final LocalDate date, final Integer duration) {
        return NonDefaultDay.nonDefaultDay()
                .withCourtScheduleId(courtScheduleId.toString())
                .withStartTime(ZonedDateTime.of(date.atTime(10, 0), ZoneOffset.UTC))
                .withDuration(duration)
                .withVirtual(true)
                .build();
    }

    private static NonDefaultDay dayWithoutSession(final LocalDate date) {
        return NonDefaultDay.nonDefaultDay()
                .withStartTime(ZonedDateTime.of(date.atTime(10, 0), ZoneOffset.UTC))
                .withDuration(25)
                .build();
    }

    private static HearingDay hearingDay(final UUID courtScheduleId, final LocalDate date, final Integer durationMinutes) {
        return HearingDay.hearingDay()
                .withCourtScheduleId(courtScheduleId)
                .withHearingDate(date)
                .withDurationMinutes(durationMinutes)
                .build();
    }

    private static CourtSchedule session(final UUID courtScheduleId, final LocalDate sessionDate, final boolean weekCommencing) {
        final CourtSchedule session = new CourtSchedule();
        session.setCourtScheduleId(courtScheduleId.toString());
        session.setSessionDate(sessionDate);
        session.setDraft(true);
        session.setWeekCommencing(weekCommencing);
        return session;
    }

    private static JsonObject storedHearing(final UUID courtScheduleId, final String weekStart, final String weekEnd, final JsonObjectBuilder builder) {
        return builder
                .add("hearingDays", createArrayBuilder().add(createObjectBuilder().add("courtScheduleId", courtScheduleId.toString())))
                .add("weekCommencingStartDate", weekStart)
                .add("weekCommencingEndDate", weekEnd)
                .build();
    }
}
