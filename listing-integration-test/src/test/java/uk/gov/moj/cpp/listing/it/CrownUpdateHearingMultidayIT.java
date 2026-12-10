package uk.gov.moj.cpp.listing.it;

import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SATURDAY;
import static java.time.DayOfWeek.TUESDAY;
import static java.time.temporal.TemporalAdjusters.nextOrSame;
import static com.jayway.jsonpath.matchers.JsonPathMatchers.hasNoJsonPath;
import static com.jayway.jsonpath.matchers.JsonPathMatchers.withJsonPath;
import static java.util.Arrays.asList;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubFinalCrownAdSessionsInCourtRoom;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubMultiDaySearchAndBookFailure;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubMultiDaySearchAndBookForHearing;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.verifyCrownBlockSearchAndBookCalledForHearing;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.verifyCrownSearchAndBookNeverCalledForHearing;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.verifyListHearingsInSessionsCalledWithSchedulesForHearing;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.verifyMagsSearchAndBookNeverCalledForHearing;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.verifyMultiDaySearchAndBookCalledForHearing;
import static uk.gov.moj.cpp.listing.utils.PropertyUtil.getBaseUri;
import static uk.gov.moj.cpp.listing.utils.PropertyUtil.readConfig;
import static uk.gov.moj.cpp.listing.utils.ReferenceDataStub.stubGetReferenceDataCourtCentre;
import static uk.gov.moj.cpp.listing.utils.ReferenceDataStub.stubGetReferenceDataCourtCentreById;
import static uk.gov.moj.cpp.listing.utils.ReferenceDataStub.stubGetReferenceDataCourtCentres;
import static uk.gov.moj.cpp.listing.utils.ReferenceDataStub.stubGetReferenceDataCourtMappings;
import static uk.gov.moj.cpp.listing.utils.ReferenceDataStub.stubGetReferenceDataHearingTypes;

import uk.gov.moj.cpp.listing.steps.data.CourtCentreData;
import uk.gov.moj.cpp.listing.it.util.ItClock;

import java.io.InputStream;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

/**
 * Integration coverage for the CROWN update-hearing-for-listing multi-day routing (SPRDT-1273).
 *
 * <p>Every multi-day Crown update — with or without a courtScheduleId anchor — goes through
 * courtscheduler's {@code POST /hearings/{hearingId}} (crown.search.and.book) with the full
 * requested duration, the requested endDate and the main courtroom; courtscheduler resolves
 * fresh-book / extend / shrink / move from the hearing's own allocation state. The PATCH
 * extend.multiday.hearing endpoint is retired. A 422 resize rejection (errorCode +
 * unavailableDates) propagates through the command API to the caller.
 *
 * <p>Assertion scope: we verify the WireMock call to courtscheduler was made with the correct
 * hearingId and duration. The success-path tests seed a REAL hearing first (see
 * {@code givenARealHearingExists}) so the async command handler has an aggregate to update — the
 * original synthetic-hearingId design caused a 10-attempt redelivery storm of
 * "There is no Hearing for this ID" ERRORs plus DLQ poison once enrichment stopped failing first.
 * The 422 test stays synthetic: its command is rejected synchronously in COMMAND_API and never
 * reaches the handler. Unit tests in {@code CourtScheduleEnrichmentServiceTest} and
 * {@code HearingEnrichmentOrchestratorTest} cover the request/response behaviour in isolation.
 */
public class CrownUpdateHearingMultidayIT extends AbstractIT {

    private static final String MEDIA_TYPE_UPDATE_HEARING_FOR_LISTING =
            "application/vnd.listing.command.update-hearing-for-listing+json";
    private static final String UPDATE_HEARING_FOR_LISTING_ENDPOINT_KEY =
            "listing.command.update-hearing-for-listing";
    private static final String MEDIA_TYPE_UPDATE_HEARINGS_FOR_LISTING =
            "application/vnd.listing.command.update-hearings-for-listing+json";
    private static final String UPDATE_HEARINGS_FOR_LISTING_ENDPOINT_KEY =
            "listing.command.update-hearings-for-listing";
    private static final int MULTI_DAY_TOTAL_DURATION_MINUTES = 1080;
    private static final int SINGLE_COURT_DAY_MINUTES = 360;

    @Test
    void shouldCallCrownSearchAndBook_whenCrownMultiDayUpdateHasNoCourtScheduleIdOnNonDefaultDay() throws Exception {
        final UUID hearingId = UUID.randomUUID();
        final UUID courtCentreId = UUID.randomUUID();
        final UUID courtRoomId = UUID.randomUUID();
        final UUID courtHouseId = UUID.randomUUID();
        final UUID startingCourtScheduleId = UUID.randomUUID();
        final LocalDate startDate = ItClock.today().plusDays(30);
        // endDate spans ~2 months — deliberately much wider than the 3-day session window to prove
        // courtscheduler (not startDate→endDate iteration) is the authority on session count.
        final LocalDate endDate = startDate.plusDays(57);
        final ZonedDateTime sessionStart = startDate.atTime(9, 0).atZone(ZoneOffset.UTC);

        final List<String> sessionScheduleIds = new ArrayList<>();
        sessionScheduleIds.add(startingCourtScheduleId.toString());
        sessionScheduleIds.add(UUID.randomUUID().toString());
        sessionScheduleIds.add(UUID.randomUUID().toString());

        stubMultiDaySearchAndBookForHearing(hearingId.toString(), sessionScheduleIds, courtHouseId, courtRoomId, startDate, false);
        uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubListHearingInCourtSessionsForSchedules(
                hearingId.toString(), sessionScheduleIds, sessionStart, 360);
        givenAUserHasLoggedInAsAListingOfficer(AbstractIT.USER_ID_VALUE);
        final uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps seedSteps = givenARealHearingExists(hearingId);
        givenReferenceDataStubsForUpdateHearing(courtCentreId, courtRoomId);

        final String payload = loadAndSubstitute(
                "test-data/CROWN/update-hearing-for-listing/update-hearing-for-listing-crown-multiday-no-courtscheduleid.json",
                basePlaceholders(hearingId, courtCentreId, courtRoomId, startingCourtScheduleId, startDate, endDate, sessionStart));

        AbstractIT.restClient.postCommand(
                buildUpdateHearingUrl(hearingId),
                MEDIA_TYPE_UPDATE_HEARING_FOR_LISTING,
                payload,
                getLoggedInHeader());

        // Core assertion: the CROWN update hit POST /hearings/{hearingId} (crown.search.and.book)
        // with the full 1080-minute duration — no anchor needed.
        verifyMultiDaySearchAndBookCalledForHearing(hearingId.toString(), MULTI_DAY_TOTAL_DURATION_MINUTES);
        // Drain our own async aftermath before the test ends: viewstore projection (event listener)
        // AND the public hearing-changes-saved (event processor) — otherwise the next test's cleanup
        // races our in-flight events into JsonValue.NULL redelivery storms.
        awaitUpdateProjection(hearingId, startDate);
        seedSteps.verifyPublicEVentHearingChangesSaved(hearingId);
    }

    @Test
    void shouldCallCrownSearchAndBookForFullDuration_whenNonSittingDaysAreSubmitted() throws Exception {
        final UUID hearingId = UUID.randomUUID();
        final UUID courtCentreId = UUID.randomUUID();
        final UUID courtRoomId = UUID.randomUUID();
        final UUID courtHouseId = UUID.randomUUID();
        final UUID startingCourtScheduleId = UUID.randomUUID();
        // Monday anchor: the non-sitting day (start+1) must deterministically be a BUSINESS day —
        // a weekend-dated non-sitting day does not cost the block a booked day, so an unanchored
        // date would make the expected booking ask flip with the day the suite runs on (Rule 12).
        final LocalDate startDate = ItClock.today().plusDays(30).with(nextOrSame(MONDAY));
        final LocalDate endDate = startDate.plusDays(57);
        final LocalDate nonSittingDay = startDate.plusDays(1);
        final ZonedDateTime sessionStart = startDate.atTime(9, 0).atZone(ZoneOffset.UTC);

        final List<String> sessionScheduleIds = new ArrayList<>();
        sessionScheduleIds.add(startingCourtScheduleId.toString());
        sessionScheduleIds.add(UUID.randomUUID().toString());
        sessionScheduleIds.add(UUID.randomUUID().toString());

        stubMultiDaySearchAndBookForHearing(hearingId.toString(), sessionScheduleIds, courtHouseId, courtRoomId, startDate, false);
        uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubListHearingInCourtSessionsForSchedules(
                hearingId.toString(), sessionScheduleIds, sessionStart, 360);
        givenAUserHasLoggedInAsAListingOfficer(AbstractIT.USER_ID_VALUE);
        final uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps seedSteps = givenARealHearingExists(hearingId);
        givenReferenceDataStubsForUpdateHearing(courtCentreId, courtRoomId);

        final Map<String, String> placeholders = basePlaceholders(hearingId, courtCentreId, courtRoomId,
                startingCourtScheduleId, startDate, endDate, sessionStart);
        placeholders.put("%%NON_SITTING_DAY%%", nonSittingDay.toString());
        final String payload = loadAndSubstitute(
                "test-data/CROWN/update-hearing-for-listing/update-hearing-for-listing-crown-multiday-with-nonsitting.json",
                placeholders);

        AbstractIT.restClient.postCommand(
                buildUpdateHearingUrl(hearingId),
                MEDIA_TYPE_UPDATE_HEARING_FOR_LISTING,
                payload,
                getLoggedInHeader());

        // NonSittingDays must never REDUCE the duration sent to courtscheduler — and since the
        // SPRDT-1267 rework each non-sitting business day inside the requested window GROWS the ask
        // by one court day (1080 -> 1440): the booked block must still reach endDate after the
        // non-sitting date is dropped from hearingDays post-enrichment, whichever dialect the
        // caller's descriptor used (window total or sitting total).
        verifyMultiDaySearchAndBookCalledForHearing(hearingId.toString(),
                MULTI_DAY_TOTAL_DURATION_MINUTES + 360);
        // Drain our own async aftermath — see shouldCallExtendMultiDayHearingOnListingCourtScheduler test.
        awaitUpdateProjection(hearingId, startDate);
        seedSteps.verifyPublicEVentHearingChangesSaved(hearingId);
    }

    /**
     * SPRDT-1795 (reproduced on STE ccm-22): make the middle day of a 3-day CROWN block non-sitting,
     * then remove the non-sitting day again — the day must come back as a hearing day.
     * list.hearings-in-sessions REPLACES the hearing's allocation on courtscheduler, so the first edit
     * must name the non-sitting day's session too: left out, courtscheduler released that booking and
     * the second edit had no session to bring the day back with.
     */
    @Test
    void shouldAddTheHearingDayBack_whenTheNonSittingDayIsRemoved() throws Exception {
        addNonSittingDaysThenRemoveThem(3, List.of(1));
    }

    /** SPRDT-1795: the same for two non-sitting days of a 5-day block — every removed one comes back. */
    @Test
    void shouldAddEveryHearingDayBack_whenTwoNonSittingDaysAreRemoved() throws Exception {
        addNonSittingDaysThenRemoveThem(5, List.of(1, 3));
    }

    /**
     * Books a {@code blockDays}-day CROWN block (Monday anchor, so every day is a weekday — Rule 12),
     * marks the days at {@code nonSittingOffsets} non-sitting, then removes them. Courtscheduler is a
     * stub here: it always returns the whole block, which is what it does once the non-sitting days'
     * bookings are kept (courtscheduler's own SPRDT-1795 IT covers its side).
     */
    private void addNonSittingDaysThenRemoveThem(final int blockDays, final List<Integer> nonSittingOffsets) throws Exception {
        final UUID hearingId = UUID.randomUUID();
        final UUID courtCentreId = UUID.randomUUID();
        final UUID courtRoomId = UUID.randomUUID();
        final UUID courtHouseId = UUID.randomUUID();
        final LocalDate monday = ItClock.today().plusDays(30).with(nextOrSame(MONDAY));
        final LocalDate lastDay = monday.plusDays(blockDays - 1L);
        final ZonedDateTime sessionStart = monday.atTime(9, 0).atZone(ZoneOffset.UTC);
        final int blockMinutes = blockDays * SINGLE_COURT_DAY_MINUTES;
        final List<String> sessionScheduleIds = new ArrayList<>();
        for (int i = 0; i < blockDays; i++) {
            sessionScheduleIds.add(UUID.randomUUID().toString());
        }

        stubMultiDaySearchAndBookForHearing(hearingId.toString(), sessionScheduleIds, courtHouseId, courtRoomId, monday, false);
        uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubListHearingInCourtSessionsForSchedules(
                hearingId.toString(), sessionScheduleIds, sessionStart, SINGLE_COURT_DAY_MINUTES);
        givenAUserHasLoggedInAsAListingOfficer(AbstractIT.USER_ID_VALUE);
        final uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps seedSteps = givenARealHearingExists(hearingId);
        givenReferenceDataStubsForUpdateHearing(courtCentreId, courtRoomId);

        final Map<String, String> placeholders = basePlaceholders(hearingId, courtCentreId, courtRoomId,
                UUID.fromString(sessionScheduleIds.get(0)), monday, lastDay, sessionStart);
        placeholders.put("%%DURATION%%", String.valueOf(blockMinutes));

        // 1. Add the non-sitting day(s): they leave the hearing days, their sessions stay booked.
        placeholders.put("%%NON_SITTING_DAYS%%", nonSittingOffsets.stream()
                .map(offset -> "\"" + monday.plusDays(offset) + "\"")
                .collect(java.util.stream.Collectors.joining(",")));
        assertThat(postVirtualAnchorUpdate(hearingId, placeholders).getStatus(), is(202));

        verifyCrownBlockSearchAndBookCalledForHearing(hearingId.toString(), sessionScheduleIds.get(0), blockMinutes, lastDay);
        verifyListHearingsInSessionsCalledWithSchedulesForHearing(hearingId.toString(), sessionScheduleIds);
        awaitAllocatedProjection(hearingId, monday, lastDay, blockDays - nonSittingOffsets.size());
        seedSteps.verifyPublicEVentHearingChangesSaved(hearingId);

        // 2. Remove them: every day comes back as a hearing day.
        placeholders.put("%%NON_SITTING_DAYS%%", "");
        assertThat(postVirtualAnchorUpdate(hearingId, placeholders).getStatus(), is(202));

        awaitAllocatedProjection(hearingId, monday, lastDay, blockDays);
        seedSteps.verifyPublicEVentHearingChangesSaved(hearingId);
    }

    private javax.ws.rs.core.Response postVirtualAnchorUpdate(final UUID hearingId, final Map<String, String> placeholders) throws Exception {
        return AbstractIT.restClient.postCommand(
                buildUpdateHearingUrl(hearingId),
                MEDIA_TYPE_UPDATE_HEARING_FOR_LISTING,
                loadAndSubstitute("test-data/CROWN/update-hearing-for-listing/update-hearing-for-listing-crown-multiday-virtual-anchor-with-nonsitting.json",
                        placeholders),
                getLoggedInHeader());
    }

    /**
     * SPRDT-1220: converting a multi-day hearing back to a single day leaves the command carrying the
     * block's original duration — a 3-day block still says 1080 minutes while startDate and endDate
     * now describe one day. The ask sent to courtscheduler (and the per-day split applied afterwards)
     * must follow the requested WINDOW, not that stale total: booking 1080 against a one-day window
     * re-expands the hearing to three days, and the two days that can no longer resolve to a session
     * are marked draft, which strips the courtroom from every day of the hearing (ADR-005) — the
     * "undefined" courtroom and "3 days listed" the bug reports.
     */
    @Test
    void shouldBookOneCourtDayOnly_whenMultiDayHearingIsConvertedToASingleDay() throws Exception {
        final UUID hearingId = UUID.randomUUID();
        final UUID courtCentreId = UUID.randomUUID();
        final UUID courtRoomId = UUID.randomUUID();
        final UUID courtHouseId = UUID.randomUUID();
        final UUID startingCourtScheduleId = UUID.randomUUID();
        // Monday anchor: a one-day window must land on a business day, or the window holds no court
        // days at all and the clamp legitimately declines to shrink the ask (Rule 12).
        final LocalDate startDate = ItClock.today().plusDays(30).with(nextOrSame(MONDAY));
        final ZonedDateTime sessionStart = startDate.atTime(9, 0).atZone(ZoneOffset.UTC);

        final List<String> sessionScheduleIds = new ArrayList<>();
        sessionScheduleIds.add(startingCourtScheduleId.toString());

        stubMultiDaySearchAndBookForHearing(hearingId.toString(), sessionScheduleIds, courtHouseId, courtRoomId, startDate, false);
        uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubListHearingInCourtSessionsForSchedules(
                hearingId.toString(), sessionScheduleIds, sessionStart, 360);
        givenAUserHasLoggedInAsAListingOfficer(AbstractIT.USER_ID_VALUE);
        final uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps seedSteps = givenARealHearingExists(hearingId);
        givenReferenceDataStubsForUpdateHearing(courtCentreId, courtRoomId);

        // endDate == startDate: the multi-day block is being collapsed onto its first day.
        final String payload = loadAndSubstitute(
                "test-data/CROWN/update-hearing-for-listing/update-hearing-for-listing-crown-multiday-no-courtscheduleid.json",
                basePlaceholders(hearingId, courtCentreId, courtRoomId, startingCourtScheduleId, startDate, startDate, sessionStart));

        AbstractIT.restClient.postCommand(
                buildUpdateHearingUrl(hearingId),
                MEDIA_TYPE_UPDATE_HEARING_FOR_LISTING,
                payload,
                getLoggedInHeader());

        // One court day in the window, so one court day of minutes — not the stale 1080.
        verifyMultiDaySearchAndBookCalledForHearing(hearingId.toString(), SINGLE_COURT_DAY_MINUTES);
        awaitUpdateProjection(hearingId, startDate);
        seedSteps.verifyPublicEVentHearingChangesSaved(hearingId);
    }

    /**
     * SPRDT-1446: Court Calendar unallocates a CROWN hearing through the bulk update-hearings-for-listing
     * endpoint with endDate == startDate, no courtroom and ONE virtual nonDefaultDay carrying the
     * chosen draft session and the hearing's whole duration. That whole duration must reach
     * crown.search.and.book: clamped to one court day (the PR #119 regression), courtscheduler takes
     * its single-day idempotent path and leaves every FINAL session booked.
     */
    @Test
    void shouldSendTheWholeBlockToCourtScheduler_whenCourtCalendarUnallocatesAMultiDayHearing() throws Exception {
        final UUID hearingId = UUID.randomUUID();
        final UUID courtCentreId = UUID.randomUUID();
        final UUID courtHouseId = UUID.randomUUID();
        final UUID draftCourtScheduleId = UUID.randomUUID();
        final LocalDate startDate = ItClock.today().plusDays(30).with(nextOrSame(MONDAY));
        final ZonedDateTime sessionStart = startDate.atTime(9, 0).atZone(ZoneOffset.UTC);

        final List<String> draftScheduleIds = new ArrayList<>();
        draftScheduleIds.add(draftCourtScheduleId.toString());
        draftScheduleIds.add(UUID.randomUUID().toString());
        draftScheduleIds.add(UUID.randomUUID().toString());

        stubMultiDaySearchAndBookForHearing(hearingId.toString(), draftScheduleIds, courtHouseId, null, startDate, true);
        uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubListHearingInCourtSessionsForSchedules(
                hearingId.toString(), draftScheduleIds, sessionStart, 360);
        givenAUserHasLoggedInAsAListingOfficer(AbstractIT.USER_ID_VALUE);
        givenARealHearingExists(hearingId);
        final UUID unusedCourtRoomId = UUID.randomUUID();
        givenReferenceDataStubsForUpdateHearing(courtCentreId, unusedCourtRoomId);
        // The bulk endpoint resolves every hearing's court centre in one reference-data call.
        stubGetReferenceDataCourtCentres(new CourtCentreData(
                courtCentreId, LocalTime.of(10, 30), "6:30", unusedCourtRoomId, "Test Court Centre"));

        final String payload = loadAndSubstitute(
                "test-data/CROWN/update-hearing-for-listing/update-hearings-for-listing-crown-court-calendar-unallocate-multiday.json",
                basePlaceholders(hearingId, courtCentreId, unusedCourtRoomId, draftCourtScheduleId, startDate, startDate, sessionStart));

        final javax.ws.rs.core.Response response = AbstractIT.restClient.postCommand(
                String.format("%s/%s", getBaseUri(), readConfig().getProperty(UPDATE_HEARINGS_FOR_LISTING_ENDPOINT_KEY)),
                MEDIA_TYPE_UPDATE_HEARINGS_FOR_LISTING,
                payload,
                getLoggedInHeader());
        assertThat(response.getStatus(), is(202));

        verifyMultiDaySearchAndBookCalledForHearing(hearingId.toString(), MULTI_DAY_TOTAL_DURATION_MINUTES);
        awaitUnallocatedProjection(hearingId, startDate, draftScheduleIds.size());
    }

    @Test
    @ExpectedServerErrors("courtscheduler crown.search.and.book stub returns 422 -> resize rejection surfaced as CrownMultiDayExtensionException (NO_AVAILABILITY)")
    void shouldReturn422WithErrorCodeAndUnavailableDates_whenCourtschedulerRejectsResize() throws Exception {
        final UUID hearingId = UUID.randomUUID();
        final UUID courtCentreId = UUID.randomUUID();
        final UUID courtRoomId = UUID.randomUUID();
        final UUID startingCourtScheduleId = UUID.randomUUID();
        final LocalDate startDate = ItClock.today().plusDays(30);
        final LocalDate endDate = startDate.plusDays(57);
        final ZonedDateTime sessionStart = startDate.atTime(9, 0).atZone(ZoneOffset.UTC);

        stubMultiDaySearchAndBookFailure(
                hearingId.toString(), 422, "NO_AVAILABILITY",
                asList(startDate.plusDays(1).toString(), startDate.plusDays(2).toString()));
        givenReferenceDataStubsForUpdateHearing(courtCentreId, courtRoomId);
        givenAUserHasLoggedInAsAListingOfficer(AbstractIT.USER_ID_VALUE);

        final String payload = loadAndSubstitute(
                "test-data/CROWN/update-hearing-for-listing/update-hearing-for-listing-crown-multiday-no-courtscheduleid.json",
                basePlaceholders(hearingId, courtCentreId, courtRoomId, startingCourtScheduleId, startDate, endDate, sessionStart));

        final javax.ws.rs.core.Response response = AbstractIT.restClient.postCommand(
                buildUpdateHearingUrl(hearingId),
                MEDIA_TYPE_UPDATE_HEARING_FOR_LISTING,
                payload,
                getLoggedInHeader());

        assertThat(response.getStatus(), is(422));
        final String body = response.readEntity(String.class);
        assertThat(body, containsString("\"errorCode\":\"NO_AVAILABILITY\""));
        assertThat(body, containsString("\"unavailableDates\""));
        verifyMultiDaySearchAndBookCalledForHearing(hearingId.toString(), MULTI_DAY_TOTAL_DURATION_MINUTES);
    }

    /**
     * SPRDT-1539: the SPI helper's update (cpp-apitests main ListingHelper.setDataForHearing) — CROWN,
     * courtroom set, no courtScheduleId, no virtual flag, a Tuesday-to-Sunday window with Friday
     * non-sitting and per-day durations 1 and 2 — used to post one MAGS search-and-book per day and
     * stayed unallocated. It now books ONE anchored crown.search.and.book block over the weekdays
     * (4 x 360 minutes, endDate = Friday), skips the weekend and drops the non-sitting Friday.
     */
    @Test
    void shouldBookOneCrownBlockOverTheWeekdays_whenSpiShapedUpdateHasNoCourtScheduleId() throws Exception {
        final UUID hearingId = UUID.randomUUID();
        final UUID courtCentreId = UUID.randomUUID();
        final UUID courtRoomId = UUID.randomUUID();
        final UUID courtHouseId = UUID.randomUUID();
        final LocalDate tuesday = ItClock.today().plusDays(30).with(nextOrSame(TUESDAY));
        final LocalDate friday = tuesday.plusDays(3);
        final LocalDate sunday = tuesday.plusDays(5);
        final List<String> sessionScheduleIds = List.of(UUID.randomUUID().toString(), UUID.randomUUID().toString(),
                UUID.randomUUID().toString(), UUID.randomUUID().toString());
        final Map<LocalDate, String> finalSessions = new HashMap<>();
        for (int i = 0; i < sessionScheduleIds.size(); i++) {
            finalSessions.put(tuesday.plusDays(i), sessionScheduleIds.get(i));
        }
        final ZonedDateTime sessionStart = tuesday.atTime(9, 0).atZone(ZoneOffset.UTC);

        stubFinalCrownAdSessionsInCourtRoom(courtRoomId, courtHouseId, finalSessions);
        stubMultiDaySearchAndBookForHearing(hearingId.toString(), sessionScheduleIds, courtHouseId, courtRoomId, tuesday, false);
        uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubListHearingInCourtSessionsForSchedules(
                hearingId.toString(), sessionScheduleIds, sessionStart, SINGLE_COURT_DAY_MINUTES);
        givenAUserHasLoggedInAsAListingOfficer(AbstractIT.USER_ID_VALUE);
        final uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps seedSteps = givenARealHearingExists(hearingId);
        givenReferenceDataStubsForUpdateHearing(courtCentreId, courtRoomId);

        final javax.ws.rs.core.Response response = AbstractIT.restClient.postCommand(
                buildUpdateHearingUrl(hearingId),
                MEDIA_TYPE_UPDATE_HEARING_FOR_LISTING,
                loadAndSubstitute("test-data/CROWN/update-hearing-for-listing/update-hearing-for-listing-crown-spi-shape-no-courtscheduleid.json",
                        spiPlaceholders(hearingId, courtCentreId, courtRoomId, tuesday, sunday, friday)),
                getLoggedInHeader());
        assertThat(response.getStatus(), is(202));

        verifyCrownBlockSearchAndBookCalledForHearing(hearingId.toString(), sessionScheduleIds.get(0), 4 * SINGLE_COURT_DAY_MINUTES, friday);
        // The non-sitting Friday's session is listed with the block so its booking is kept.
        verifyListHearingsInSessionsCalledWithSchedulesForHearing(hearingId.toString(), sessionScheduleIds);
        verifyMagsSearchAndBookNeverCalledForHearing(hearingId.toString());
        awaitAllocatedProjection(hearingId, tuesday, tuesday.plusDays(2), 3);
        seedSteps.verifyPublicEVentHearingChangesSaved(hearingId);
    }

    /**
     * SPRDT-1539: the same SPI-shaped update when a weekday that must sit (Wednesday) has no FINAL
     * Crown AD session in the courtroom is rejected synchronously with 422 NO_AVAILABILITY naming
     * that date — before anything is booked.
     */
    @Test
    @ExpectedServerErrors("CROWN update without courtScheduleId rejected by the FINAL-session pre-check -> CrownMultiDayExtensionException (NO_AVAILABILITY)")
    void shouldReturn422NamingTheMissingWeekday_whenSpiShapedUpdateFindsNoFinalSessionOnAMustSitWeekday() throws Exception {
        final UUID hearingId = UUID.randomUUID();
        final UUID courtCentreId = UUID.randomUUID();
        final UUID courtRoomId = UUID.randomUUID();
        final UUID courtHouseId = UUID.randomUUID();
        final LocalDate tuesday = ItClock.today().plusDays(30).with(nextOrSame(TUESDAY));
        final LocalDate wednesday = tuesday.plusDays(1);
        final Map<LocalDate, String> finalSessions = new HashMap<>();
        finalSessions.put(tuesday, UUID.randomUUID().toString());
        finalSessions.put(tuesday.plusDays(2), UUID.randomUUID().toString());

        stubFinalCrownAdSessionsInCourtRoom(courtRoomId, courtHouseId, finalSessions);
        givenReferenceDataStubsForUpdateHearing(courtCentreId, courtRoomId);
        givenAUserHasLoggedInAsAListingOfficer(AbstractIT.USER_ID_VALUE);

        final javax.ws.rs.core.Response response = AbstractIT.restClient.postCommand(
                buildUpdateHearingUrl(hearingId),
                MEDIA_TYPE_UPDATE_HEARING_FOR_LISTING,
                loadAndSubstitute("test-data/CROWN/update-hearing-for-listing/update-hearing-for-listing-crown-spi-shape-no-courtscheduleid.json",
                        spiPlaceholders(hearingId, courtCentreId, courtRoomId, tuesday, tuesday.plusDays(5), tuesday.plusDays(3))),
                getLoggedInHeader());

        assertThat(response.getStatus(), is(422));
        final String body = response.readEntity(String.class);
        assertThat(body, containsString("\"errorCode\":\"NO_AVAILABILITY\""));
        assertThat(body, containsString("\"unavailableDates\":[\"" + wednesday + "\"]"));
        verifyCrownSearchAndBookNeverCalledForHearing(hearingId.toString());
        verifyMagsSearchAndBookNeverCalledForHearing(hearingId.toString());
    }

    /** SPRDT-1539: a CROWN update without courtScheduleId may not start at a weekend — 422 before any lookup. */
    @Test
    @ExpectedServerErrors("CROWN update without courtScheduleId starting on a Saturday -> CrownMultiDayExtensionException (NO_AVAILABILITY)")
    void shouldReturn422NamingTheStartDate_whenUpdateWithoutCourtScheduleIdStartsOnASaturday() throws Exception {
        final UUID hearingId = UUID.randomUUID();
        final UUID courtCentreId = UUID.randomUUID();
        final UUID courtRoomId = UUID.randomUUID();
        final LocalDate saturday = ItClock.today().plusDays(30).with(nextOrSame(SATURDAY));

        givenReferenceDataStubsForUpdateHearing(courtCentreId, courtRoomId);
        givenAUserHasLoggedInAsAListingOfficer(AbstractIT.USER_ID_VALUE);

        final javax.ws.rs.core.Response response = AbstractIT.restClient.postCommand(
                buildUpdateHearingUrl(hearingId),
                MEDIA_TYPE_UPDATE_HEARING_FOR_LISTING,
                loadAndSubstitute("test-data/CROWN/update-hearing-for-listing/update-hearing-for-listing-crown-spi-shape-no-courtscheduleid.json",
                        spiPlaceholders(hearingId, courtCentreId, courtRoomId, saturday, saturday.plusDays(5), saturday.plusDays(3))),
                getLoggedInHeader());

        assertThat(response.getStatus(), is(422));
        final String body = response.readEntity(String.class);
        assertThat(body, containsString("\"errorCode\":\"NO_AVAILABILITY\""));
        assertThat(body, containsString("\"unavailableDates\":[\"" + saturday + "\"]"));
        verifyCrownSearchAndBookNeverCalledForHearing(hearingId.toString());
        verifyMagsSearchAndBookNeverCalledForHearing(hearingId.toString());
    }

    private static Map<String, String> spiPlaceholders(final UUID hearingId, final UUID courtCentreId, final UUID courtRoomId,
                                                       final LocalDate startDate, final LocalDate endDate, final LocalDate nonSittingDay) {
        final Map<String, String> placeholders = new HashMap<>();
        placeholders.put("%%HEARING_ID_TO_UPDATE%%", hearingId.toString());
        placeholders.put("%%COURT_CENTRE_ID%%", courtCentreId.toString());
        placeholders.put("%%COURT_ROOM_ID%%", courtRoomId.toString());
        placeholders.put("%%START_DATE%%", startDate.toString());
        placeholders.put("%%END_DATE%%", endDate.toString());
        placeholders.put("%%NON_SITTING_DAY%%", nonSittingDay.toString());
        placeholders.put("%%START_TIME%%", startDate.atTime(10, 0).atZone(ZoneOffset.UTC).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        placeholders.put("%%END_TIME%%", endDate.atTime(9, 30).atZone(ZoneOffset.UTC).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        return placeholders;
    }

    /** Awaits the allocated projection of the SPRDT-1539 block: start, end, allocated and the sitting days. */
    private void awaitAllocatedProjection(final UUID hearingId, final LocalDate expectedStartDate,
                                          final LocalDate expectedEndDate, final int expectedDays) {
        final String url = String.format("%s/%s", getBaseUri(),
                MessageFormat.format(readConfig().getProperty("listing.search.hearing"), hearingId.toString()));
        uk.gov.moj.cpp.listing.it.util.RestPollerHelper.pollWithDefaults(
                uk.gov.justice.services.test.utils.core.http.RequestParamsBuilder
                        .requestParams(url, "application/vnd.listing.search.hearing+json")
                        .withHeader(uk.gov.justice.services.common.http.HeaderConstants.USER_ID, getLoggedInUser())
                        .build())
                .until(
                        uk.gov.justice.services.test.utils.core.matchers.ResponseStatusMatcher.status().is(javax.ws.rs.core.Response.Status.OK),
                        uk.gov.justice.services.test.utils.core.matchers.ResponsePayloadMatcher.payload()
                                .isJson(allOf(
                                        withJsonPath("$.startDate", is(expectedStartDate.toString())),
                                        withJsonPath("$.endDate", is(expectedEndDate.toString())),
                                        withJsonPath("$.allocated", is(true)),
                                        withJsonPath("$.hearingDays", hasSize(expectedDays)))));
    }

    /**
     * Seeds a real CROWN hearing (list-court-hearing + await its query-view projection) so the async
     * {@code update-hearing-for-listing-enriched} command finds an aggregate to update. The earlier
     * synthetic-hearingId design relied on the handler "just rolling back" — in practice the rollback
     * redelivers up to maxDeliveryAttempts, spraying 10× "There is no Hearing for this ID" ERROR pairs
     * per test into server.log and dead-lettering the command. The enrichment routing under test runs
     * BEFORE the handler either way; seeding only silences the aftermath.
     */
    private uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps givenARealHearingExists(final UUID hearingId) {
        final uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps seedSteps =
                new uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps(
                        uk.gov.moj.cpp.listing.steps.data.HearingsData.hearingsData(hearingId));
        seedSteps.whenCaseIsSubmittedForListing();
        seedSteps.verifyHearingIsCreated(hearingId, 2);
        return seedSteps;
    }

    /**
     * Awaits the seeded hearing's async update aftermath (start-date-changed / v2 allocation events)
     * reaching the viewstore before the test ends. Without this the NEXT test's event-store cleanup
     * races our still-in-flight events: the event processor redelivers them with JsonValue.NULL
     * payloads (the known teardown-race signature) ~10 times each and dead-letters them.
     */
    private void awaitUpdateProjection(final UUID hearingId, final LocalDate expectedStartDate) {
        final String url = String.format("%s/%s", getBaseUri(),
                MessageFormat.format(readConfig().getProperty("listing.search.hearing"), hearingId.toString()));
        uk.gov.moj.cpp.listing.it.util.RestPollerHelper.pollWithDefaults(
                uk.gov.justice.services.test.utils.core.http.RequestParamsBuilder
                        .requestParams(url, "application/vnd.listing.search.hearing+json")
                        .withHeader(uk.gov.justice.services.common.http.HeaderConstants.USER_ID, getLoggedInUser())
                        .build())
                .until(
                        uk.gov.justice.services.test.utils.core.matchers.ResponseStatusMatcher.status().is(javax.ws.rs.core.Response.Status.OK),
                        uk.gov.justice.services.test.utils.core.matchers.ResponsePayloadMatcher.payload()
                                .isJson(com.jayway.jsonpath.matchers.JsonPathMatchers.withJsonPath(
                                        "$.startDate", org.hamcrest.CoreMatchers.is(expectedStartDate.toString()))));
    }

    /** Awaits the unallocation projection: unallocated, room-less, one draft day per booked session. */
    private void awaitUnallocatedProjection(final UUID hearingId, final LocalDate expectedStartDate, final int expectedDays) {
        final String url = String.format("%s/%s", getBaseUri(),
                MessageFormat.format(readConfig().getProperty("listing.search.hearing"), hearingId.toString()));
        uk.gov.moj.cpp.listing.it.util.RestPollerHelper.pollWithDefaults(
                uk.gov.justice.services.test.utils.core.http.RequestParamsBuilder
                        .requestParams(url, "application/vnd.listing.search.hearing+json")
                        .withHeader(uk.gov.justice.services.common.http.HeaderConstants.USER_ID, getLoggedInUser())
                        .build())
                .until(
                        uk.gov.justice.services.test.utils.core.matchers.ResponseStatusMatcher.status().is(javax.ws.rs.core.Response.Status.OK),
                        uk.gov.justice.services.test.utils.core.matchers.ResponsePayloadMatcher.payload()
                                .isJson(allOf(
                                        withJsonPath("$.startDate", is(expectedStartDate.toString())),
                                        withJsonPath("$.allocated", is(false)),
                                        hasNoJsonPath("$.courtRoomId"),
                                        withJsonPath("$.hearingDays", hasSize(expectedDays)))));
    }

    private static void givenReferenceDataStubsForUpdateHearing(final UUID courtCentreId, final UUID courtRoomId) {
        final CourtCentreData courtCentreData = new CourtCentreData(
                courtCentreId,
                LocalTime.of(10, 30),
                "6:30",
                courtRoomId,
                "Test Court Centre");
        stubGetReferenceDataCourtCentre(courtCentreData);
        stubGetReferenceDataCourtCentreById(courtCentreData);
        stubGetReferenceDataCourtMappings(courtCentreData);
        stubGetReferenceDataHearingTypes(UUID.randomUUID());
        // The event processor's public hearing-confirmed V2 factory resolves the hearing's court centre
        // via referencedata organisation-units/{id} (ReferenceDataService.getOrganizationUnitById).
        // Without this stub the requester returns a NULL-payload envelope and the processor rollback-
        // redelivers the v2 allocation events 10x into the DLQ ("JsonValue.NULL" storm).
        uk.gov.moj.cpp.listing.utils.ReferenceDataStub.stubGetReferenceDataOrganisationUnitById(courtCentreId);
    }

    private static Map<String, String> basePlaceholders(final UUID hearingId,
                                                         final UUID courtCentreId,
                                                         final UUID courtRoomId,
                                                         final UUID startingCourtScheduleId,
                                                         final LocalDate startDate,
                                                         final LocalDate endDate,
                                                         final ZonedDateTime sessionStart) {
        final Map<String, String> placeholders = new HashMap<>();
        placeholders.put("%%HEARING_ID_TO_UPDATE%%", hearingId.toString());
        placeholders.put("%%COURT_CENTRE_ID%%", courtCentreId.toString());
        placeholders.put("%%COURT_ROOM_ID%%", courtRoomId.toString());
        placeholders.put("%%STARTING_COURT_SCHEDULE_ID%%", startingCourtScheduleId.toString());
        placeholders.put("%%START_DATE%%", startDate.toString());
        placeholders.put("%%END_DATE%%", endDate.toString());
        placeholders.put("%%START_TIME%%", sessionStart.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        return placeholders;
    }

    private static String loadAndSubstitute(final String classpathResource, final Map<String, String> placeholders) throws Exception {
        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(classpathResource)) {
            if (in == null) {
                throw new IllegalStateException("Test payload not found on classpath: " + classpathResource);
            }
            String body = new String(in.readAllBytes());
            for (Map.Entry<String, String> e : placeholders.entrySet()) {
                body = body.replace(e.getKey(), e.getValue());
            }
            return body;
        }
    }

    private static String buildUpdateHearingUrl(final UUID hearingId) {
        final String path = MessageFormat.format(
                readConfig().getProperty(UPDATE_HEARING_FOR_LISTING_ENDPOINT_KEY),
                hearingId.toString());
        return String.format("%s/%s", getBaseUri(), path);
    }
}
