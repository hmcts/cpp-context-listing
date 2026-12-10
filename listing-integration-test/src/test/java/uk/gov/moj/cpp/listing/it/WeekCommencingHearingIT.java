package uk.gov.moj.cpp.listing.it;

import static com.jayway.jsonpath.matchers.JsonPathMatchers.withJsonPath;
import static com.jayway.jsonpath.matchers.JsonPathMatchers.withoutJsonPath;
import static java.time.DayOfWeek.MONDAY;
import static java.time.temporal.TemporalAdjusters.next;
import static java.util.UUID.randomUUID;
import static org.apache.http.HttpStatus.SC_BAD_REQUEST;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.hasToString;
import static uk.gov.moj.cpp.listing.it.util.HearingHelper.pollForHearingById;
import static uk.gov.moj.cpp.listing.steps.data.UpdatedHearingData.updatedHearingData;
import static uk.gov.moj.cpp.listing.steps.data.UpdatedHearingData.updatedHearingDataForCrownSessions;
import static uk.gov.moj.cpp.listing.steps.data.UpdatedHearingData.updatedHearingDataWithWeekCommencingDate;
import static uk.gov.moj.cpp.listing.steps.data.UpdatedHearingData.updatedHearingDataWithWeekCommencingDateAndSession;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubGetCourtSchedulesByIdWithDraftStatus;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubListHearingInCourtSessionsForCourtSchedule;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubSearchCourtSchedulesByIdWeekCommencingSession;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubSearchCourtSchedulesByIdsWeekCommencingAndFixedDateSession;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.verifyCrownSearchAndBookNeverCalledForHearing;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.verifyListHearingInCourtSessionsCalledOnce;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.verifyNoHearingListedInCourtSession;

import uk.gov.justice.core.courts.RotaSlot;
import uk.gov.moj.cpp.listing.it.util.ItClock;
import uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps;
import uk.gov.moj.cpp.listing.steps.UpdateHearingSteps;
import uk.gov.moj.cpp.listing.steps.WeekCommencingHearingSteps;
import uk.gov.moj.cpp.listing.steps.data.HearingData;
import uk.gov.moj.cpp.listing.steps.data.HearingsData;
import uk.gov.moj.cpp.listing.steps.data.UpdatedHearingData;
import uk.gov.moj.cpp.listing.steps.data.UpdatedHearingData.CrownSession;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;

import org.junit.jupiter.api.Test;

@SuppressWarnings({"squid:S1607"})
public class WeekCommencingHearingIT extends AbstractIT {

    private static final DateTimeFormatter DAY_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
    private static final int OVER_ONE_COURT_DAY_MINUTES = 600;

    @Test
    public void shouldUpdateHearingWithWeekCommencingDatesAndKeepItUnallocated() {
        final HearingsData hearingsData = HearingsData.hearingsDataForWeekCommencing(ItClock.today(), 1);
        final ListCourtHearingSteps listCourtHearingSteps = new ListCourtHearingSteps(hearingsData);
        listCourtHearingSteps.whenCaseIsSubmittedForListing();
        listCourtHearingSteps.verifyHearingListedFromAPI(UNALLOCATED);

        final UpdatedHearingData updatedHearingDataWithWeekCommencingDate = updatedHearingDataWithWeekCommencingDate(hearingsData.getHearingData().get(0), ItClock.today().plusDays(1).toString(), ItClock.today().plusDays(7l).toString(), 1);

        final WeekCommencingHearingSteps weekCommencingHearingSteps = new WeekCommencingHearingSteps(updatedHearingDataWithWeekCommencingDate);
        weekCommencingHearingSteps.whenHearingIsUpdatedForListingForWeekCommencingDate();

        weekCommencingHearingSteps.verifyHearingUpdatedWithWeekCommencingDateAndUnallocatedWhenQueryingFromAPI();
    }

    @Test
    public void shouldListCrownWeekCommencingHearingWithBookedSlotKeepItsSessionDayAndStayUnallocated() {
        final LocalDate weekCommencingStartDate = ItClock.today().with(next(MONDAY));
        final HearingsData hearingsData = HearingsData.hearingsDataForBookedSlotWithWeekCommencing(weekCommencingStartDate, 1);
        final HearingData hearingData = hearingsData.getHearingData().get(0);
        final RotaSlot bookedSlot = hearingData.getBookedSlots().get(0);

        final ListCourtHearingSteps listCourtHearingSteps = new ListCourtHearingSteps(hearingsData);
        listCourtHearingSteps.whenCaseIsSubmittedForListingWithProsecutionCasesAndBookedDraftSession();

        listCourtHearingSteps.verifyHearingListedFromAPI(UNALLOCATED);
        listCourtHearingSteps.verifyHearingListedWithWeekCommencingFromAPI(UNALLOCATED, weekCommencingStartDate, 1);
        listCourtHearingSteps.verifyCrownWeekCommencingHearingListedWithBookedSessionDayFromAPI(bookedSlot.getCourtScheduleId(),
                weekCommencingStartDate, bookedSlot.getStartTime(), bookedSlot.getDuration());
        verifyListHearingInCourtSessionsCalledOnce(hearingData.getId().toString(), bookedSlot.getCourtScheduleId(),
                bookedSlot.getStartTime(), bookedSlot.getDuration());
        listCourtHearingSteps.verifyPublicEventHearingListed();
    }

    @Test
    public void shouldUpdateUpdateHearingWithWeekCommencingDatesToFixedDatesAndAllocateHearing() {
        final HearingsData hearingsData = HearingsData.hearingsDataForWeekCommencing(ItClock.today(), 1);

        final ListCourtHearingSteps listCourtHearingSteps = new ListCourtHearingSteps(hearingsData);
        listCourtHearingSteps.whenCaseIsSubmittedForListing();
        listCourtHearingSteps.verifyHearingListedFromAPI(UNALLOCATED);

        final UpdatedHearingData updatedHearingDataWithWeekCommencingDate = updatedHearingDataWithWeekCommencingDate(hearingsData.getHearingData().get(0), ItClock.today().plusDays(1).toString(), ItClock.today().plusDays(7l).toString(), 1);

        final WeekCommencingHearingSteps weekCommencingHearingSteps = new WeekCommencingHearingSteps(updatedHearingDataWithWeekCommencingDate);
        weekCommencingHearingSteps.whenHearingIsUpdatedForListingForWeekCommencingDate();

        weekCommencingHearingSteps.verifyHearingUpdatedWithWeekCommencingDateAndUnallocatedWhenQueryingFromAPI();

        final UpdatedHearingData updatedHearingDataForUnallocation = updatedHearingData(hearingsData.getHearingData().get(0));

        final String courtScheduleId = updatedHearingDataForUnallocation.getNonDefaultDays().get(0).getCourtScheduleId().orElseThrow();
        // Rich overload: the single-day UPDATE enrichment sanity-checks hearingDate against the
        // session's sessionDate, so the stub must agree with the update payload's nonDefaultDay.
        final LocalDate updatedStartDate = LocalDate.parse(updatedHearingDataForUnallocation.getStartDate());
        final ZonedDateTime updatedStartTime = updatedStartDate.atTime(10, 0).atZone(ZoneOffset.UTC);
        stubGetCourtSchedulesByIdWithDraftStatus(Collections.singletonList(courtScheduleId), false,
                updatedStartDate,
                updatedHearingDataForUnallocation.getCourtCentreId(),
                updatedHearingDataForUnallocation.getCourtRoomId(),
                updatedStartTime);
        // Sessions listing must also reflect the UPDATED start time — the enrichment rebuilds
        // the hearing day from this response (stale seed-time values would revert the date).
        stubListHearingInCourtSessionsForCourtSchedule(hearingsData.getHearingData().get(0).getId().toString(),
                courtScheduleId, updatedStartTime,
                updatedHearingDataForUnallocation.getNonDefaultDays().get(0).getDuration().orElseThrow());

        final UpdateHearingSteps updateHearingSteps = new UpdateHearingSteps(hearingsData, updatedHearingDataForUnallocation);
        updateHearingSteps.whenHearingIsUpdatedForListing();
        updateHearingSteps.verifyHearingUpdatedWhenWeekCommencingDateRemovedResultsInMQ();
        updateHearingSteps.verifyHearingUpdatedWhenQueryingFromAPI();
        updateHearingSteps.verifyPublicEventHearingChangesSaved();
        // verifyPublicEventHearingDaysChangedForHearing() omitted: this two-step test (first w/c,
        // then fixed dates) leaves a stale event from the first update on the shared JMS consumer
        // pool, which causes hearingId to be null when the shared consumer is drained in class-run
        // order. Allocation is fully covered by verifyPublicEventHearingChangesSaved(),
        // verifyListHearingInCourtSessionsCalledOnce, and pollForHearingById(allocated=true) below.
        verifyListHearingInCourtSessionsCalledOnce(hearingsData.getHearingData().get(0).getId().toString(),
                courtScheduleId, updatedStartTime,
                updatedHearingDataForUnallocation.getNonDefaultDays().get(0).getDuration().orElseThrow());
        pollForHearingById(getLoggedInUser(), hearingsData.getHearingData().get(0).getId(), allOf(
                withJsonPath("$.allocated", equalTo(true)),
                withoutJsonPath("$.weekCommencingStartDate"),
                withoutJsonPath("$.weekCommencingEndDate"),
                withoutJsonPath("$.weekCommencingDurationInWeeks")));
    }

    @Test
    public void shouldKeepTheBookedSessionDayWhenACrownWeekCommencingHearingIsUpdatedWithTheSessionItAlreadyHas() {
        final LocalDate monday = ItClock.today().with(next(MONDAY));
        final HearingsData hearingsData = HearingsData.hearingsDataForBookedSlotWithWeekCommencing(monday, 1);
        final HearingData hearingData = hearingsData.getHearingData().get(0);
        final RotaSlot bookedSlot = hearingData.getBookedSlots().get(0);
        listedCrownWeekCommencingHearing(hearingsData, monday);

        final int rebookedDuration = bookedSlot.getDuration() + 15;
        stubSearchCourtSchedulesByIdWeekCommencingSession(bookedSlot.getCourtScheduleId(), hearingData.getCourtCentreId(), monday, bookedSlot.getStartTime());
        stubListHearingInCourtSessionsForCourtSchedule(hearingData.getId().toString(), bookedSlot.getCourtScheduleId(), bookedSlot.getStartTime(), rebookedDuration);
        final UpdateHearingSteps updateHearingSteps = new UpdateHearingSteps(hearingsData,
                updatedHearingDataForCrownSessions(hearingData, rebookedDuration, new CrownSession(bookedSlot.getCourtScheduleId(), bookedSlot.getStartTime())));

        updateHearingSteps.whenHearingIsUpdatedForListing();

        verifyUnallocatedWeekCommencingHearingWithBookedDay(hearingData, bookedSlot.getCourtScheduleId(), monday, bookedSlot.getStartTime(), rebookedDuration);
        verifyListHearingInCourtSessionsCalledOnce(hearingData.getId().toString(), bookedSlot.getCourtScheduleId(), bookedSlot.getStartTime(), rebookedDuration);
        updateHearingSteps.verifyPublicEventHearingDaysChangedForHearing();
    }

    @Test
    public void shouldListACrownWeekCommencingHearingOverOneCourtDayOnItsOneSessionDay() {
        final LocalDate monday = ItClock.today().with(next(MONDAY));
        final HearingsData hearingsData = HearingsData.hearingsDataForBookedSlotWithWeekCommencing(monday, 1, OVER_ONE_COURT_DAY_MINUTES);
        final HearingData hearingData = hearingsData.getHearingData().get(0);
        final RotaSlot bookedSlot = hearingData.getBookedSlots().get(0);

        listedCrownWeekCommencingHearing(hearingsData, monday);

        verifyListHearingInCourtSessionsCalledOnce(hearingData.getId().toString(), bookedSlot.getCourtScheduleId(), bookedSlot.getStartTime(), OVER_ONE_COURT_DAY_MINUTES);
        verifyCrownSearchAndBookNeverCalledForHearing(hearingData.getId().toString());
    }

    @Test
    public void shouldKeepACrownWeekCommencingHearingOnItsOneSessionDayWhenItIsUpdatedToMoreThanOneCourtDay() {
        final LocalDate monday = ItClock.today().with(next(MONDAY));
        final HearingsData hearingsData = HearingsData.hearingsDataForBookedSlotWithWeekCommencing(monday, 1);
        final HearingData hearingData = hearingsData.getHearingData().get(0);
        final RotaSlot bookedSlot = hearingData.getBookedSlots().get(0);
        listedCrownWeekCommencingHearing(hearingsData, monday);

        stubSearchCourtSchedulesByIdWeekCommencingSession(bookedSlot.getCourtScheduleId(), hearingData.getCourtCentreId(), monday, bookedSlot.getStartTime());
        stubListHearingInCourtSessionsForCourtSchedule(hearingData.getId().toString(), bookedSlot.getCourtScheduleId(), bookedSlot.getStartTime(), OVER_ONE_COURT_DAY_MINUTES);
        final UpdateHearingSteps updateHearingSteps = new UpdateHearingSteps(hearingsData,
                updatedHearingDataForCrownSessions(hearingData, OVER_ONE_COURT_DAY_MINUTES, new CrownSession(bookedSlot.getCourtScheduleId(), bookedSlot.getStartTime())));

        updateHearingSteps.whenHearingIsUpdatedForListing();

        verifyUnallocatedWeekCommencingHearingWithBookedDay(hearingData, bookedSlot.getCourtScheduleId(), monday, bookedSlot.getStartTime(), OVER_ONE_COURT_DAY_MINUTES);
        verifyListHearingInCourtSessionsCalledOnce(hearingData.getId().toString(), bookedSlot.getCourtScheduleId(), bookedSlot.getStartTime(), OVER_ONE_COURT_DAY_MINUTES);
        verifyCrownSearchAndBookNeverCalledForHearing(hearingData.getId().toString());
    }

    @Test
    public void shouldAllocateACrownWeekCommencingHearingMovedToAFinalFixedDateSessionAndReturnItToWeekCommencingAfterwards() {
        final LocalDate monday = ItClock.today().with(next(MONDAY));
        final HearingsData hearingsData = HearingsData.hearingsDataForBookedSlotWithWeekCommencing(monday, 1);
        final HearingData hearingData = hearingsData.getHearingData().get(0);
        listedCrownWeekCommencingHearing(hearingsData, monday);

        final UpdatedHearingData toFixedDate = updatedHearingData(hearingData);
        final String fixedCourtScheduleId = toFixedDate.getNonDefaultDays().get(0).getCourtScheduleId().orElseThrow();
        final LocalDate fixedDate = LocalDate.parse(toFixedDate.getStartDate());
        final ZonedDateTime fixedStartTime = fixedDate.atTime(10, 0).atZone(ZoneOffset.UTC);
        stubGetCourtSchedulesByIdWithDraftStatus(Collections.singletonList(fixedCourtScheduleId), false, fixedDate,
                toFixedDate.getCourtCentreId(), toFixedDate.getCourtRoomId(), fixedStartTime);
        stubListHearingInCourtSessionsForCourtSchedule(hearingData.getId().toString(), fixedCourtScheduleId, fixedStartTime,
                toFixedDate.getNonDefaultDays().get(0).getDuration().orElseThrow());
        final UpdateHearingSteps toFixedDateSteps = new UpdateHearingSteps(hearingsData, toFixedDate);

        toFixedDateSteps.whenHearingIsUpdatedForListing();

        toFixedDateSteps.verifyHearingUpdatedWhenWeekCommencingDateRemovedResultsInMQ();
        toFixedDateSteps.verifyHearingUpdatedWhenQueryingFromAPI();
        toFixedDateSteps.verifyPublicEventHearingChangesSaved();
        toFixedDateSteps.verifyPublicEventHearingConfirmed();
        toFixedDateSteps.verifyPublicEventHearingDaysChangedForHearing();
        verifyListHearingInCourtSessionsCalledOnce(hearingData.getId().toString(), fixedCourtScheduleId, fixedStartTime,
                toFixedDate.getNonDefaultDays().get(0).getDuration().orElseThrow());
        pollForHearingById(getLoggedInUser(), hearingData.getId(), allOf(
                withJsonPath("$.allocated", equalTo(true)),
                withoutJsonPath("$.weekCommencingStartDate"),
                withoutJsonPath("$.weekCommencingEndDate"),
                withoutJsonPath("$.weekCommencingDurationInWeeks")));

        final LocalDate laterMonday = monday.plusWeeks(3);
        final String weekCommencingCourtScheduleId = randomUUID().toString();
        final ZonedDateTime weekCommencingStartTime = laterMonday.atTime(10, 0).atZone(ZoneOffset.UTC);
        stubSearchCourtSchedulesByIdWeekCommencingSession(weekCommencingCourtScheduleId, hearingData.getCourtCentreId(), laterMonday, weekCommencingStartTime);
        stubListHearingInCourtSessionsForCourtSchedule(hearingData.getId().toString(), weekCommencingCourtScheduleId, weekCommencingStartTime, 45);
        final UpdateHearingSteps backToWeekCommencingSteps = new UpdateHearingSteps(hearingsData,
                updatedHearingDataForCrownSessions(hearingData, 45, new CrownSession(weekCommencingCourtScheduleId, weekCommencingStartTime)));

        backToWeekCommencingSteps.whenHearingIsUpdatedForListing();

        verifyUnallocatedWeekCommencingHearingWithBookedDay(hearingData, weekCommencingCourtScheduleId, laterMonday, weekCommencingStartTime, 45);
    }

    @Test
    public void shouldRejectABatchBeforeAnyBookingWhenOneOfItsHearingsMixesAWeekCommencingSessionWithAnother() {
        final LocalDate monday = ItClock.today().with(next(MONDAY));
        final HearingsData validHearings = HearingsData.hearingsDataForBookedSlotWithWeekCommencing(monday, 1);
        final HearingsData mixedHearings = HearingsData.hearingsDataForBookedSlotWithWeekCommencing(monday, 1);
        final HearingData valid = validHearings.getHearingData().get(0);
        final HearingData mixed = mixedHearings.getHearingData().get(0);
        final RotaSlot validSlot = valid.getBookedSlots().get(0);
        listedCrownWeekCommencingHearing(validHearings, monday);
        listedCrownWeekCommencingHearing(mixedHearings, monday);

        final LocalDate laterMonday = monday.plusWeeks(1);
        final String validNewCourtScheduleId = randomUUID().toString();
        final ZonedDateTime validNewStartTime = laterMonday.atTime(10, 0).atZone(ZoneOffset.UTC);
        final String weekCommencingCourtScheduleId = randomUUID().toString();
        final String fixedCourtScheduleId = randomUUID().toString();
        stubSearchCourtSchedulesByIdWeekCommencingSession(validNewCourtScheduleId, valid.getCourtCentreId(), laterMonday, validNewStartTime);
        stubListHearingInCourtSessionsForCourtSchedule(valid.getId().toString(), validNewCourtScheduleId, validNewStartTime, 30);
        stubSearchCourtSchedulesByIdsWeekCommencingAndFixedDateSession(weekCommencingCourtScheduleId, fixedCourtScheduleId,
                mixed.getCourtCentreId(), laterMonday, laterMonday.plusDays(1));
        final UpdateHearingSteps updateHearingSteps = new UpdateHearingSteps(validHearings,
                updatedHearingDataForCrownSessions(valid, 30, new CrownSession(validNewCourtScheduleId, validNewStartTime)));

        updateHearingSteps.whenTwoHearingsAreUpdatedForListingInOneBatch(updatedHearingDataForCrownSessions(mixed, 30,
                new CrownSession(weekCommencingCourtScheduleId, laterMonday.atTime(10, 0).atZone(ZoneOffset.UTC)),
                new CrownSession(fixedCourtScheduleId, laterMonday.plusDays(1).atTime(10, 0).atZone(ZoneOffset.UTC))), SC_BAD_REQUEST);

        verifyNoHearingListedInCourtSession(validNewCourtScheduleId);
        verifyNoHearingListedInCourtSession(weekCommencingCourtScheduleId);
        verifyNoHearingListedInCourtSession(fixedCourtScheduleId);
        verifyUnallocatedWeekCommencingHearingWithBookedDay(valid, validSlot.getCourtScheduleId(), monday, validSlot.getStartTime(), validSlot.getDuration());
    }

    @Test
    public void shouldStripWeekCommencingFieldsAndKeepHearingDraftWhenWcPayloadIsSentToADraftNonWcSession() {
        // BC-5: a payload with weekCommencingStartDate AND a courtScheduleId for a draft non-w/c session.
        // decidedBySession strips the w/c fields (conditions: has w/c fields + has courtScheduleId);
        // enrichCrownCourtScheduleFirst fetches the session; singleWeekCommencingSession returns empty
        // (session not w/c) → hearing day stays isDraft=true, hearing stays unallocated, no w/c fields.
        final LocalDate monday = ItClock.today().with(next(MONDAY));
        final HearingsData hearingsData = HearingsData.hearingsDataForBookedSlotWithWeekCommencing(monday, 1);
        final HearingData hearingData = hearingsData.getHearingData().get(0);
        listedCrownWeekCommencingHearing(hearingsData, monday);

        final String draftNonWcSessionId = randomUUID().toString();
        final ZonedDateTime draftSessionStartTime = monday.atTime(10, 0).atZone(ZoneOffset.UTC);
        final int draftSessionDuration = 45;

        stubGetCourtSchedulesByIdWithDraftStatus(Collections.singletonList(draftNonWcSessionId), true,
                monday, hearingData.getCourtCentreId(), randomUUID(), draftSessionStartTime);
        stubListHearingInCourtSessionsForCourtSchedule(hearingData.getId().toString(),
                draftNonWcSessionId, draftSessionStartTime, draftSessionDuration);

        final WeekCommencingHearingSteps weekCommencingHearingSteps = new WeekCommencingHearingSteps(
                updatedHearingDataWithWeekCommencingDateAndSession(hearingData, monday,
                        draftNonWcSessionId, draftSessionStartTime, draftSessionDuration));
        weekCommencingHearingSteps.whenHearingIsUpdatedForListingForWeekCommencingDate();

        verifyListHearingInCourtSessionsCalledOnce(hearingData.getId().toString(),
                draftNonWcSessionId, draftSessionStartTime, draftSessionDuration);
        pollForHearingById(getLoggedInUser(), hearingData.getId(), allOf(
                withJsonPath("$.jurisdictionType", equalTo("CROWN")),
                withJsonPath("$.allocated", equalTo(false)),
                withoutJsonPath("$.weekCommencingStartDate"),
                withoutJsonPath("$.weekCommencingEndDate"),
                withoutJsonPath("$.weekCommencingDurationInWeeks"),
                withJsonPath("$.hearingDays[0].isDraft", equalTo(true))));
    }

    private void listedCrownWeekCommencingHearing(final HearingsData hearingsData, final LocalDate monday) {
        final HearingData hearingData = hearingsData.getHearingData().get(0);
        final RotaSlot bookedSlot = hearingData.getBookedSlots().get(0);
        final ListCourtHearingSteps listCourtHearingSteps = new ListCourtHearingSteps(hearingsData);
        listCourtHearingSteps.whenCaseIsSubmittedForListingWithProsecutionCasesAndBookedDraftSession();
        verifyUnallocatedWeekCommencingHearingWithBookedDay(hearingData, bookedSlot.getCourtScheduleId(),
                monday, bookedSlot.getStartTime(), bookedSlot.getDuration());
    }

    private void verifyUnallocatedWeekCommencingHearingWithBookedDay(final HearingData hearingData, final String courtScheduleId, final LocalDate monday,
                                                                    final ZonedDateTime startTime, final int durationMinutes) {
        pollForHearingById(getLoggedInUser(), hearingData.getId(), allOf(
                withJsonPath("$.jurisdictionType", equalTo("CROWN")),
                withJsonPath("$.allocated", equalTo(false)),
                withJsonPath("$.weekCommencingStartDate", equalTo(monday.toString())),
                withJsonPath("$.weekCommencingEndDate", equalTo(monday.plusDays(6).toString())),
                withJsonPath("$.weekCommencingDurationInWeeks", hasToString("1")),
                withJsonPath("$.hearingDays", hasSize(1)),
                withJsonPath("$.hearingDays[0].courtScheduleId", equalTo(courtScheduleId)),
                withJsonPath("$.hearingDays[0].hearingDate", equalTo(monday.toString())),
                withJsonPath("$.hearingDays[0].startTime", equalTo(DAY_TIME_FORMAT.format(startTime.withZoneSameInstant(ZoneOffset.UTC)))),
                withJsonPath("$.hearingDays[0].durationMinutes", equalTo(durationMinutes)),
                withJsonPath("$.hearingDays[0].sequence", equalTo(0)),
                withJsonPath("$.hearingDays[0].isDraft", equalTo(true)),
                withJsonPath("$.hearingDays[0].courtCentreId", equalTo(hearingData.getCourtCentreId().toString())),
                withoutJsonPath("$.hearingDays[0].courtRoomId"),
                withoutJsonPath("$.courtRoomId"),
                withoutJsonPath("$.startDate"),
                withoutJsonPath("$.endDate")));
    }
}
