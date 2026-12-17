package uk.gov.moj.cpp.listing.it;

import com.jayway.jsonpath.ReadContext;
import org.hamcrest.Matcher;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import uk.gov.moj.cpp.listing.steps.PayloadBasedListCourtHearingSteps;
import uk.gov.moj.cpp.listing.steps.PayloadBasedListNextHearingSteps;
import uk.gov.moj.cpp.listing.steps.PayloadBasedUpdateHearingSteps;
import uk.gov.moj.cpp.listing.steps.PayloadGenerator;
import uk.gov.moj.cpp.listing.steps.VacatingTrialSteps;
import uk.gov.moj.cpp.listing.it.util.ItClock;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.jayway.jsonpath.matchers.JsonPathMatchers.withJsonPath;
import static org.hamcrest.Matchers.hasSize;
import static uk.gov.moj.cpp.listing.endpoint.UnscheduledHearingsEndpoint.pollForUnscheduledHearings;
import static uk.gov.moj.cpp.listing.utils.ReferenceDataStub.getRandomCourtRoomId;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubCrownFallbackSearchAndBookForHearing;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubDeleteAvailableHearingSlotsServiceForAnyHearing;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubListHearingInCourtSessions;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubProvisionalBookingWithCustomParams;

/**
 * Example integration test demonstrating the new payload-based approach
 * using JSON files from test-data folder instead of nested classes
 */
class PayloadBasedListNextHearingIT extends AbstractIT {

    // fixed date, start time, session and judiciary in test-data/MAGS/update-hearing-for-listing/update-hearing-for-listing-unallocated-to-allocated.json
    private static final String JUDICIARY_SEARCH_DATE = "2025-05-27";
    private static final String JUDICIARY_SEARCH_START_TIME = "T13:00:00.000Z";
    private static final String JUDICIARY_SEARCH_SESSION = "PM";
    // JudiciarySessionRepository puts a hearing day starting at or after 13:00 UK time in PM
    private static final LocalTime PM_START_UK = LocalTime.of(13, 0);
    private static final List<String> UNALLOCATED_TO_ALLOCATED_JUDICIAL_IDS = List.of(
            "96d362ac-5b2f-4aa3-a4de-9d2969fa3404", "5ad14972-4584-48b4-ab1b-cef786093c2b", "5818a055-35da-4c62-b0aa-a98c85698378");

    private static final Logger LOGGER = LoggerFactory.getLogger(PayloadBasedListNextHearingIT.class);

    @Test
     void shouldListNextHearingsUsingAdhocHearingCreation() {
        // First, create an initial hearing using adhoc hearing creation scenario
        PayloadBasedListCourtHearingSteps listCourtHearingSteps = new PayloadBasedListCourtHearingSteps();
        PayloadGenerator.PayloadValues firstHearingValues = listCourtHearingSteps.whenListCourtHearingSubmittedWithAdhocHearingCreation();

        // Verify the first hearing was listed
        listCourtHearingSteps.verifyHearingListedFromAPI(AbstractIT.ALLOCATED);

        // Now create next hearings using adjournment crown fixed date scenario
        PayloadBasedListNextHearingSteps listNextHearingSteps = new PayloadBasedListNextHearingSteps(firstHearingValues.hearingId);
        PayloadGenerator.PayloadValues nextHearingValues = listNextHearingSteps.whenListNextHearingSubmittedWithAdjournmentCrownFixedDate();

        // Verify the next hearing was listed
        listNextHearingSteps.verifyNextHearingListedFromAPI(AbstractIT.ALLOCATED,2);

        PayloadBasedListNextHearingIT.LOGGER.info("Test completed successfully with first hearing: {} and next hearing: {}",
                   firstHearingValues.hearingId, nextHearingValues.hearingId);
    }

    @Test
    void shouldUpdateHearingFromUnallocatedToAllocated() {
        // First, create an unallocated hearing using SPI unallocated scenario
        PayloadBasedListCourtHearingSteps listCourtHearingSteps = new PayloadBasedListCourtHearingSteps();
        PayloadGenerator.PayloadValues hearingValues = listCourtHearingSteps.whenListCourtHearingSubmittedWithSpiUnallocated();

        // Verify the hearing was listed as unallocated
        listCourtHearingSteps.verifyHearingListedFromAPI(AbstractIT.UNALLOCATED);

        // Now update the hearing from unallocated to allocated
        PayloadBasedUpdateHearingSteps updateHearingSteps = new PayloadBasedUpdateHearingSteps(hearingValues.hearingId, hearingValues);
        PayloadGenerator.PayloadValues updatedValues = updateHearingSteps.whenUpdateHearingSubmittedWithUnallocatedToAllocated();

        // Verify the hearing was updated to allocated
        updateHearingSteps.verifyHearingUpdatedFromAPI(AbstractIT.ALLOCATED);
        updateHearingSteps.verifyHearingAllocationStatusChanged(true);

        PayloadBasedListNextHearingIT.LOGGER.info("Test completed successfully - hearing {} updated from unallocated to allocated",
                   hearingValues.hearingId);
    }

    @Test
    void shouldAssignJudiciaryToHearing() {
        // First, create an allocated hearing using SPI allocated scenario
        PayloadBasedListCourtHearingSteps listCourtHearingSteps = new PayloadBasedListCourtHearingSteps();
        PayloadGenerator.PayloadValues hearingValues = listCourtHearingSteps.whenListCourtHearingSubmittedWithSpiAllocated();

        // Verify the hearing was listed as allocated
        listCourtHearingSteps.verifyHearingListedFromAPI(AbstractIT.ALLOCATED);

        // Now assign judiciary to the hearing
        PayloadBasedUpdateHearingSteps updateHearingSteps = new PayloadBasedUpdateHearingSteps(hearingValues.hearingId, hearingValues);

        PayloadGenerator.PayloadValues updatedValues = updateHearingSteps.whenUpdateHearingSubmittedWithAssignJudiciary();

        // Verify judiciary was assigned
        updateHearingSteps.verifyJudiciaryAssignedToHearing();
        updateHearingSteps.verifyHearingUpdatedFromAPI(AbstractIT.ALLOCATED);
        updateHearingSteps.verifyJudiciarySearch(updatedValues);

        PayloadBasedListNextHearingIT.LOGGER.info("Test completed successfully - judiciary assigned to hearing {}",
                   hearingValues.hearingId);
    }

    @Test
    void shouldSearchJudiciaryWithoutVacatedTrial() {
        // TS-1a: an allocated hearing with judiciary contributes to its session (10:00 UK in AM, 13:00 UK in PM)
        // until its trial is vacated. A BST date, so UK time differs from UTC.
        final String searchDate = "2025-06-03";
        final String courtRoomId = getRandomCourtRoomId().toString();
        final PayloadGenerator.PayloadValues amHearing = givenMagistratesHearingAllocatedAt(searchDate, LocalTime.of(10, 0), null, courtRoomId);
        final PayloadBasedUpdateHearingSteps searchSteps = new PayloadBasedUpdateHearingSteps(amHearing.hearingId, amHearing);
        // the steps' allocated check reads hearings[0], so it holds only while this is the one allocated hearing
        searchSteps.verifyHearingUpdatedFromAPI(AbstractIT.ALLOCATED);
        final PayloadGenerator.PayloadValues pmHearing = givenMagistratesHearingAllocatedAt(searchDate, PM_START_UK,
                amHearing.courtCentreId, courtRoomId);
        // the search counts allocated hearings only, so polling it until both sessions are filled also waits
        // for the PM hearing's allocation
        searchSteps.verifyJudiciarySearchCourtSessions(amHearing.courtCentreId, courtRoomId, searchDate,
                UNALLOCATED_TO_ALLOCATED_JUDICIAL_IDS, UNALLOCATED_TO_ALLOCATED_JUDICIAL_IDS);

        stubDeleteAvailableHearingSlotsServiceForAnyHearing();
        final VacatingTrialSteps vacatingTrialSteps = new VacatingTrialSteps(amHearing.hearingId);
        vacatingTrialSteps.whenHearingIsVacatedFromWithinListing();
        vacatingTrialSteps.verifyVacatedTrialWhenQueryingFromAPI();

        searchSteps.verifyJudiciarySearchCourtSessions(pmHearing.courtCentreId, courtRoomId, searchDate,
                List.of(), UNALLOCATED_TO_ALLOCATED_JUDICIAL_IDS);
    }

    @Test
    void shouldSearchJudiciaryForCrownCourtRoom() {
        // TS-2: a Crown court room returns its judiciary, placed by the 10:00 UK start time in AM
        final PayloadBasedListCourtHearingSteps listCourtHearingSteps = new PayloadBasedListCourtHearingSteps();
        final PayloadGenerator.PayloadValues hearingValues = listCourtHearingSteps.whenListCourtHearingSubmittedWithScenario(
                "list-court-hearing", "spi_allocated", new HashMap<>(Map.of("%%JURISDICTION_TYPE%%", "CROWN")));
        listCourtHearingSteps.verifyHearingListedFromAPI(AbstractIT.ALLOCATED);

        // a CROWN update without a courtScheduleId is rejected at a weekend, so update onto a working day
        // (the payload default, today + 30, is a Saturday or Sunday two days a week)
        final LocalDate hearingDate = ItClock.nextWorkingDay(ItClock.today().plusDays(30));
        final ZonedDateTime hearingStartTime = hearingDate.atTime(10, 0).atZone(ZoneOffset.UTC);
        hearingValues.hearingDate = hearingDate.toString();
        hearingValues.hearingStartTime = hearingStartTime;
        stubCrownFallbackSearchAndBookForHearing(hearingValues.hearingId, hearingValues.courtScheduleId,
                UUID.fromString(hearingValues.courtRoomId), hearingDate, hearingStartTime);

        final PayloadBasedUpdateHearingSteps updateHearingSteps = new PayloadBasedUpdateHearingSteps(hearingValues.hearingId, hearingValues);
        // keep the hearing in its listed room: the update template otherwise picks a different random room
        final PayloadGenerator.PayloadValues updatedValues = updateHearingSteps.whenUpdateHearingSubmittedWithScenario(
                "update-hearing-for-listing", "update-hearing-for-listing-assign-judiciary",
                new HashMap<>(Map.of("MAGISTRATES", "CROWN", "%%COURT_ROOM_ID%%", hearingValues.courtRoomId,
                        "%%HEARING_START_DATE%%", hearingValues.hearingDate,
                        "%%HEARING_END_DATE%%", hearingValues.hearingDate,
                        "%%LISTED_START_DATE_TIME%%", hearingStartTime.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))));
        updateHearingSteps.verifyJudiciaryAssignedToHearing();
        updateHearingSteps.verifyJudiciarySearch(updatedValues);
    }

    /**
     * Lists an unallocated magistrates hearing, then allocates it with the template's three magistrates into
     * {@code courtRoomId} (an unallocated hearing has no room yet, so the caller picks one the reference data
     * stubs know) on {@code searchDate} at {@code ukStartTime}. {@code courtCentreId} puts it in another
     * hearing's court centre; null keeps the random one it was listed in.
     */
    private PayloadGenerator.PayloadValues givenMagistratesHearingAllocatedAt(final String searchDate, final LocalTime ukStartTime,
                                                                            final String courtCentreId, final String courtRoomId) {
        final PayloadBasedListCourtHearingSteps listCourtHearingSteps = new PayloadBasedListCourtHearingSteps();
        final PayloadGenerator.PayloadValues hearingValues = listCourtHearingSteps.whenListCourtHearingSubmittedWithSpiUnallocated();
        listCourtHearingSteps.verifyHearingListedFromAPI(AbstractIT.UNALLOCATED);
        if (courtCentreId != null) {
            hearingValues.courtCentreId = courtCentreId;
        }

        // the template carries a courtScheduleId, so enrichWithCourtSchedules takes the day's start time from
        // Court Scheduler's list.hearings-in-sessions answer, not from the payload; the listing step stubbed that
        // at today + 30, so re-register it on the search date at the UK start time
        final ZonedDateTime startTime = LocalDate.parse(searchDate).atTime(ukStartTime).atZone(ItClock.LONDON)
                .withZoneSameInstant(ZoneOffset.UTC);
        stubListHearingInCourtSessions(hearingValues.hearingId, hearingValues.courtScheduleId, startTime);

        // keep the payload in step with that answer: date, start time and session
        hearingValues.courtRoomId = courtRoomId;
        final Map<String, String> customValues = new HashMap<>(Map.of(
                JUDICIARY_SEARCH_DATE, searchDate,
                JUDICIARY_SEARCH_START_TIME, "T" + startTime.format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")) + "Z",
                JUDICIARY_SEARCH_SESSION, ukStartTime.isBefore(PM_START_UK) ? "AM" : "PM",
                "%%COURT_ROOM_ID%%", courtRoomId));
        final PayloadBasedUpdateHearingSteps updateHearingSteps = new PayloadBasedUpdateHearingSteps(hearingValues.hearingId, hearingValues);
        updateHearingSteps.whenUpdateHearingSubmittedWithScenario("update-hearing-for-listing",
                "update-hearing-for-listing-unallocated-to-allocated", customValues);
        return hearingValues;
    }

    @Test
    void shouldCreateNextHearingForMagistratesJurisdiction() {
        // First, create an initial hearing using MCC without court schedule allocated scenario

        PayloadBasedListCourtHearingSteps listCourtHearingSteps = new PayloadBasedListCourtHearingSteps();
        PayloadGenerator.PayloadValues firstHearingValues = listCourtHearingSteps.whenListCourtHearingSubmittedWithMccWithoutCourtScheduleAllocated();

        // Verify the first hearing was listed
        listCourtHearingSteps.verifyHearingListedFromAPI(AbstractIT.ALLOCATED);

        // Now create next hearings for magistrates using adjournment mags scenario
        PayloadBasedListNextHearingSteps listNextHearingSteps = new PayloadBasedListNextHearingSteps(firstHearingValues.hearingId,firstHearingValues);

        stubListHearingInCourtSessions(firstHearingValues.hearingId,
                "8e837de0-743a-4a2c-9db3-b2e678c48729",
                ItClock.nowUtc()
                        .withHour(9)
                        .withMinute(0)
                        .withSecond(0)
                        .withNano(0)
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")));
        final ZonedDateTime hearingStartTime = listNextHearingSteps.getPayloadValues().hearingStartTime;
        final LocalDate hearingDate = LocalDate.parse(listNextHearingSteps.getPayloadValues().hearingDate);
        final String courtCentreId = listNextHearingSteps.getPayloadValues().courtCentreId;
        final String courtroomId = listNextHearingSteps.getPayloadValues().courtRoomId;

        final String courtScheduleId = "8e837de0-743a-4a2c-9db3-b2e678c48729";
        final String bookingId = "20576fdd-4415-4bac-8948-07aa3b8d9b08";

        Map<String, String> stubParams = new HashMap<>();
        stubParams.put("SESSION_DATE", hearingDate.toString());
        stubParams.put("COURT_CENTRE_ID", courtCentreId);
        stubParams.put("COURT_SCHEDULE_ID", courtScheduleId);
        stubParams.put("COURT_ROOM_ID", courtroomId);
        stubParams.put("BOOKING_ID", bookingId);
        stubParams.put("HEARING_START_TIME", hearingStartTime.toString());
        stubProvisionalBookingWithCustomParams(stubParams);

        PayloadGenerator.PayloadValues nextHearingValues = listNextHearingSteps.whenListNextHearingSubmittedWithAdjournmentMagistrates();

        // Verify the next hearing was listed
        listNextHearingSteps.verifyNextHearingListedFromAPI(AbstractIT.ALLOCATED,2);

        PayloadBasedListNextHearingIT.LOGGER.info("Test completed successfully with magistrates hearing: {} and next hearing: {}",
                   firstHearingValues.hearingId, nextHearingValues.hearingId);
    }

    @Test

    void shouldCreateUnscheduledNextHearing() {
        // First, create an initial hearing using SPI two defendants unallocated scenario
        PayloadBasedListCourtHearingSteps listCourtHearingSteps = new PayloadBasedListCourtHearingSteps();
        PayloadGenerator.PayloadValues firstHearingValues = listCourtHearingSteps.whenListCourtHearingSubmittedWithSpiTwoDefendantsUnallocated();

        // Verify the first hearing was listed
        listCourtHearingSteps.verifyHearingListedFromAPI(AbstractIT.UNALLOCATED);

        // Now create unscheduled next hearings using adjournment crown unscheduled scenario
        PayloadBasedListNextHearingSteps listNextHearingSteps = new PayloadBasedListNextHearingSteps(firstHearingValues.hearingId,firstHearingValues);
        PayloadGenerator.PayloadValues nextHearingValues = listNextHearingSteps.whenListNextHearingSubmittedWithAdjournmentCrownUnscheduled();

        // Verify the unscheduled next hearing was listed
        listNextHearingSteps.verifyNextHearingListedFromAPI(AbstractIT.UNALLOCATED,1);
        final Matcher<? super ReadContext> oneHearingPresentMatcher = withJsonPath("hearings", hasSize(1));
        pollForUnscheduledHearings(getLoggedInUser(), UUID.fromString(nextHearingValues.courtCentreId), oneHearingPresentMatcher);

        PayloadBasedListNextHearingIT.LOGGER.info("Test completed successfully with unscheduled next hearing for initial hearing: {}",
                   firstHearingValues.hearingId);
    }

    @Test
    void shouldUpdateHearingRoomAllocation() {
        // First, create an allocated hearing using SPI allocated scenario
        PayloadBasedListCourtHearingSteps listCourtHearingSteps = new PayloadBasedListCourtHearingSteps();
        PayloadGenerator.PayloadValues hearingValues = listCourtHearingSteps.whenListCourtHearingSubmittedWithSpiAllocated();

        // Verify the hearing was listed as allocated
        listCourtHearingSteps.verifyHearingListedFromAPI(AbstractIT.ALLOCATED);

        // Now update the room allocation
        PayloadBasedUpdateHearingSteps updateHearingSteps = new PayloadBasedUpdateHearingSteps(hearingValues.hearingId,hearingValues);
        PayloadGenerator.PayloadValues updatedValues = updateHearingSteps.whenUpdateHearingSubmittedWithAllocatedRoomUpdate();

        // Verify the hearing room was updated
        updateHearingSteps.verifyHearingUpdatedFromAPI(AbstractIT.ALLOCATED);
        updateHearingSteps.verifyCourtRoomUpdatedForHearing(hearingValues.courtRoomId);

        PayloadBasedListNextHearingIT.LOGGER.info("Test completed successfully - room allocation updated for hearing {}",
                   hearingValues.hearingId);
    }
}