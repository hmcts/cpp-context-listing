package uk.gov.moj.cpp.listing.command.api.service;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.sameInstance;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import uk.gov.justice.core.courts.JurisdictionType;
import uk.gov.justice.core.courts.RotaSlot;
import uk.gov.justice.core.courts.WeekCommencingDate;
import uk.gov.justice.listing.commands.CourtCentreDetails;
import uk.gov.justice.listing.commands.HearingDay;
import uk.gov.justice.listing.commands.HearingListingNeeds;
import uk.gov.justice.listing.commands.NonDefaultDay;
import uk.gov.justice.listing.commands.UpdateHearingForListing;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.moj.cpp.listing.common.crownfallback.CrownFallbackSource;

import java.time.ZonedDateTime;
import java.util.UUID;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class HearingEnrichmentOrchestratorTest {

    @Mock
    private HearingDurationEnrichmentService hearingDurationEnrichmentService;

    @Mock
    private CourtScheduleEnrichmentService courtScheduleEnrichmentService;

    @Mock
    private HearingDaysEnrichmentService hearingDaysEnrichmentService;

    @Mock
    private JsonEnvelope envelope;

    @InjectMocks
    private HearingEnrichmentOrchestrator orchestrator;

    private HearingListingNeeds magistratesHearing;
    private HearingListingNeeds crownHearing;
    private HearingListingNeeds enrichedMagistratesHearing;
    private HearingListingNeeds enrichedCrownHearing;

    @BeforeEach
    public void setUp() {
        magistratesHearing = mock(HearingListingNeeds.class);
        crownHearing = mock(HearingListingNeeds.class);
        enrichedMagistratesHearing = mock(HearingListingNeeds.class);
        enrichedCrownHearing = mock(HearingListingNeeds.class);
        lenient().when(magistratesHearing.getJurisdictionType()).thenReturn(JurisdictionType.MAGISTRATES);
        lenient().when(crownHearing.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        // CROWN with courtScheduleId on bookedSlot -> triggers the CourtSchedule-first flow in enrichListCourtHearing.
        // Tests that need the allocation-candidate flow should override getBookedSlots() to return null/empty.
        lenient().when(crownHearing.getBookedSlots()).thenReturn(Collections.singletonList(
                RotaSlot.rotaSlot().withCourtScheduleId(java.util.UUID.randomUUID().toString()).build()));
        // Booking-reference resolution lives in CourtScheduleEnrichmentService; default it to a pass-through
        // so orchestrator tests exercise the routing, not the (separately unit-tested) resolution.
        lenient().when(courtScheduleEnrichmentService.promoteCrownBookingReferenceToBookedSlot(any(HearingListingNeeds.class), any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    public void shouldEnrichListCourtHearings() {
        // Given
        List<HearingListingNeeds> hearings = Arrays.asList(magistratesHearing, crownHearing);

        // Mock objects for magistrates hearing chain
        HearingListingNeeds magsWithHearingDays = mock(HearingListingNeeds.class);
        HearingListingNeeds magsWithDurations = mock(HearingListingNeeds.class);

        // Mock objects for crown hearing chain
        HearingListingNeeds crownWithHearingDays = mock(HearingListingNeeds.class);

        // Mock the enrichment chain for magistrates (3 steps: days -> duration -> courtSchedule)
        when(hearingDaysEnrichmentService.enrichHearings(magistratesHearing, envelope))
                .thenReturn(magsWithHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurations(magsWithHearingDays, envelope))
                .thenReturn(magsWithDurations);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(magsWithDurations, envelope))
                .thenReturn(enrichedMagistratesHearing);

        // Mock the enrichment chain for crown (3 steps: crownCourtScheduleFirst -> days -> duration)
        // Orchestrator now calls the 2-arg overload with CrownFallbackSource.LIST_COURT_HEARING by default.
        HearingListingNeeds crownWithCourtSchedules = mock(HearingListingNeeds.class);
        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(crownHearing, CrownFallbackSource.LIST_COURT_HEARING))
                .thenReturn(crownWithCourtSchedules);
        when(hearingDaysEnrichmentService.enrichHearings(crownWithCourtSchedules, envelope))
                .thenReturn(crownWithHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurations(crownWithHearingDays, envelope))
                .thenReturn(enrichedCrownHearing);

        // When
        List<HearingListingNeeds> result = orchestrator.enrichListCourtHearing(hearings, envelope);

        // Then
        assertEquals(2, result.size());
        assertTrue(result.contains(enrichedMagistratesHearing));
        assertTrue(result.contains(enrichedCrownHearing));
        // The command's envelope carries the court schedule ids progression resolved at an
        // earlier share - the only copy left once a re-share has freed the booking - so Crown
        // booking resolution must be given it, as magistrates' is.
        verify(courtScheduleEnrichmentService).promoteCrownBookingReferenceToBookedSlot(crownHearing, envelope);
    }

    @Test
    public void shouldEnrichListMagsHearing() {
        // Given
        List<HearingListingNeeds> hearings = Arrays.asList(magistratesHearing);

        HearingListingNeeds withDurations = mock(HearingListingNeeds.class);
        HearingListingNeeds withHearingDays = mock(HearingListingNeeds.class);

        when(hearingDaysEnrichmentService.enrichHearings(magistratesHearing, envelope))
                .thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurations(withHearingDays, envelope))
                .thenReturn(withDurations);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(withDurations, envelope))
                .thenReturn(enrichedMagistratesHearing);

        // When
        List<HearingListingNeeds> result = orchestrator.enrichListCourtHearing(hearings, envelope);

        // Then
        verify(hearingDaysEnrichmentService).enrichHearings(magistratesHearing, envelope);
        verify(hearingDurationEnrichmentService).enrichWithDurations(withHearingDays, envelope);
        verify(courtScheduleEnrichmentService).enrichWithCourtSchedules(withDurations, envelope);

        assertEquals(1, result.size());
        assertEquals(enrichedMagistratesHearing, result.get(0));
    }

    @Test
    public void shouldEnrichListCrownHearing() {
        // Given
        List<HearingListingNeeds> hearings = Arrays.asList(crownHearing);

        HearingListingNeeds withCourtSchedules = mock(HearingListingNeeds.class);
        HearingListingNeeds withHearingDays = mock(HearingListingNeeds.class);

        // CROWN order: crownCourtScheduleFirst -> days -> duration
        // Orchestrator calls 2-arg overload; default source is CrownFallbackSource.LIST_COURT_HEARING.
        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(crownHearing, CrownFallbackSource.LIST_COURT_HEARING))
                .thenReturn(withCourtSchedules);
        when(hearingDaysEnrichmentService.enrichHearings(withCourtSchedules, envelope))
                .thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurations(withHearingDays, envelope))
                .thenReturn(enrichedCrownHearing);

        // When
        List<HearingListingNeeds> result = orchestrator.enrichListCourtHearing(hearings, envelope);

        // Then
        verify(courtScheduleEnrichmentService).enrichCrownCourtScheduleFirst(crownHearing, CrownFallbackSource.LIST_COURT_HEARING);
        verify(hearingDaysEnrichmentService).enrichHearings(withCourtSchedules, envelope);
        verify(hearingDurationEnrichmentService).enrichWithDurations(withHearingDays, envelope);

        assertEquals(1, result.size());
        assertEquals(enrichedCrownHearing, result.get(0));
    }

    @Test
    public void shouldRouteCrownListThroughLegacyPath_whenWeekCommencingAndNoCourtScheduleId() {
        // Given a week-commencing CROWN hearing with neither a bookingReference nor a courtScheduleId —
        // week-commencing is excluded from court schedule integration, so it must stay on the legacy
        // path and never enter the CourtSchedule-first / Crown-fallback flow.
        final HearingListingNeeds noRefHearing = mock(HearingListingNeeds.class);
        lenient().when(noRefHearing.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        lenient().when(noRefHearing.getBookedSlots()).thenReturn(Collections.emptyList());
        lenient().when(noRefHearing.getHearingDays()).thenReturn(Collections.emptyList());
        lenient().when(noRefHearing.getBookingReference()).thenReturn(null);
        lenient().when(noRefHearing.getWeekCommencingDate()).thenReturn(mock(WeekCommencingDate.class));

        final HearingListingNeeds withHearingDays = mock(HearingListingNeeds.class);
        final HearingListingNeeds withDurations = mock(HearingListingNeeds.class);
        when(hearingDaysEnrichmentService.enrichHearings(noRefHearing, envelope)).thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurations(withHearingDays, envelope)).thenReturn(withDurations);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(withDurations, envelope)).thenReturn(enrichedCrownHearing);

        // When
        final List<HearingListingNeeds> result = orchestrator.enrichListCourtHearing(
                Collections.singletonList(noRefHearing), envelope, CrownFallbackSource.LIST_NEXT_HEARINGS_V2);

        // Then the legacy path ran and no CourtSchedule-first call happened
        assertEquals(1, result.size());
        assertEquals(enrichedCrownHearing, result.get(0));
        verify(courtScheduleEnrichmentService).enrichWithCourtSchedules(withDurations, envelope);
        verify(courtScheduleEnrichmentService, never()).enrichCrownCourtScheduleFirst(any(HearingListingNeeds.class), any());
    }

    @Test
    public void shouldRouteCrownListThroughCourtScheduleFirst_whenSingleDayAndNoCourtScheduleId() {
        // SPRDT-1159: a single-day CROWN hearing without any courtScheduleId (COEW review meeting, DLRM —
        // prompts carry only courthouse/courtroom/date) must enter the CourtSchedule-first flow, whose
        // no-id branch applies the Crown fallback search-and-book — NOT the legacy allocation-candidate
        // flow whose MAGS-rota search finds no Crown sessions.
        final HearingListingNeeds noRefHearing = mock(HearingListingNeeds.class);
        lenient().when(noRefHearing.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        lenient().when(noRefHearing.getBookedSlots()).thenReturn(Collections.emptyList());
        lenient().when(noRefHearing.getHearingDays()).thenReturn(Collections.emptyList());
        lenient().when(noRefHearing.getBookingReference()).thenReturn(null);
        lenient().when(noRefHearing.getWeekCommencingDate()).thenReturn(null);
        lenient().when(noRefHearing.getListedStartDateTime()).thenReturn(ZonedDateTime.now());

        final HearingListingNeeds withCourtSchedules = mock(HearingListingNeeds.class);
        final HearingListingNeeds withHearingDays = mock(HearingListingNeeds.class);
        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(noRefHearing, CrownFallbackSource.LIST_COURT_HEARING))
                .thenReturn(withCourtSchedules);
        when(hearingDaysEnrichmentService.enrichHearings(withCourtSchedules, envelope)).thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurations(withHearingDays, envelope)).thenReturn(enrichedCrownHearing);

        // When
        final List<HearingListingNeeds> result = orchestrator.enrichListCourtHearing(
                Collections.singletonList(noRefHearing), envelope);

        // Then the CourtSchedule-first flow ran (its no-id branch is the Crown fallback) and the legacy
        // allocation-candidate flow did not
        assertEquals(1, result.size());
        assertEquals(enrichedCrownHearing, result.get(0));
        verify(courtScheduleEnrichmentService).enrichCrownCourtScheduleFirst(noRefHearing, CrownFallbackSource.LIST_COURT_HEARING);
        verify(courtScheduleEnrichmentService, never()).enrichWithCourtSchedules(any(HearingListingNeeds.class), any());
    }

    @Test
    public void shouldRouteCrownListThroughLegacyPath_whenNoHearingDateDerivableAndNoCourtScheduleId() {
        // No listedStartDateTime and no hearingDays: the fallback books by courtCentre + date, so
        // without a derivable date the payload must keep the legacy order, where HearingDays
        // enrichment constructs the days before court-schedule enrichment runs.
        final HearingListingNeeds noRefHearing = mock(HearingListingNeeds.class);
        lenient().when(noRefHearing.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        lenient().when(noRefHearing.getBookedSlots()).thenReturn(Collections.emptyList());
        lenient().when(noRefHearing.getHearingDays()).thenReturn(Collections.emptyList());
        lenient().when(noRefHearing.getBookingReference()).thenReturn(null);
        lenient().when(noRefHearing.getWeekCommencingDate()).thenReturn(null);
        lenient().when(noRefHearing.getListedStartDateTime()).thenReturn(null);

        final HearingListingNeeds withHearingDays = mock(HearingListingNeeds.class);
        final HearingListingNeeds withDurations = mock(HearingListingNeeds.class);
        when(hearingDaysEnrichmentService.enrichHearings(noRefHearing, envelope)).thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurations(withHearingDays, envelope)).thenReturn(withDurations);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(withDurations, envelope)).thenReturn(enrichedCrownHearing);

        // When
        final List<HearingListingNeeds> result = orchestrator.enrichListCourtHearing(
                Collections.singletonList(noRefHearing), envelope);

        // Then
        assertEquals(1, result.size());
        assertEquals(enrichedCrownHearing, result.get(0));
        verify(courtScheduleEnrichmentService).enrichWithCourtSchedules(withDurations, envelope);
        verify(courtScheduleEnrichmentService, never()).enrichCrownCourtScheduleFirst(any(HearingListingNeeds.class), any());
    }

    @Test
    public void shouldRouteCrownListThroughLegacyPath_whenMultiDayDurationAndNoCourtScheduleId() {
        // Multi-day CROWN without a courtScheduleId: the Crown fallback is single-day only (upstream must
        // supply session ids for multi-day bookings), so the legacy path must be preserved.
        final HearingListingNeeds noRefHearing = mock(HearingListingNeeds.class);
        lenient().when(noRefHearing.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        lenient().when(noRefHearing.getBookedSlots()).thenReturn(Collections.emptyList());
        lenient().when(noRefHearing.getHearingDays()).thenReturn(Collections.emptyList());
        lenient().when(noRefHearing.getBookingReference()).thenReturn(null);
        lenient().when(noRefHearing.getWeekCommencingDate()).thenReturn(null);
        lenient().when(noRefHearing.getEstimatedMinutes()).thenReturn(1080);

        final HearingListingNeeds withHearingDays = mock(HearingListingNeeds.class);
        final HearingListingNeeds withDurations = mock(HearingListingNeeds.class);
        when(hearingDaysEnrichmentService.enrichHearings(noRefHearing, envelope)).thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurations(withHearingDays, envelope)).thenReturn(withDurations);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(withDurations, envelope)).thenReturn(enrichedCrownHearing);

        // When
        final List<HearingListingNeeds> result = orchestrator.enrichListCourtHearing(
                Collections.singletonList(noRefHearing), envelope);

        // Then
        assertEquals(1, result.size());
        assertEquals(enrichedCrownHearing, result.get(0));
        verify(courtScheduleEnrichmentService).enrichWithCourtSchedules(withDurations, envelope);
        verify(courtScheduleEnrichmentService, never()).enrichCrownCourtScheduleFirst(any(HearingListingNeeds.class), any());
    }

    @Test
    public void shouldEnrichUpdateHearingForListingForCrown() {
        // Given
        UpdateHearingForListing crownUpdateHearing = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdateHearing.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);

        UpdateHearingForListing withHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing withDuration = mock(UpdateHearingForListing.class);
        UpdateHearingForListing enrichedUpdate = mock(UpdateHearingForListing.class);

        // Crown update has 3 enrichment steps: days -> duration -> courtSchedule
        when(hearingDaysEnrichmentService.enrichHearing(crownUpdateHearing, envelope))
                .thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(withHearingDays, envelope))
                .thenReturn(withDuration);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(withDuration, envelope))
                .thenReturn(enrichedUpdate);

        // When
        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdateHearing, envelope);

        // Then
        verify(hearingDaysEnrichmentService).enrichHearing(crownUpdateHearing, envelope);
        verify(hearingDurationEnrichmentService).enrichWithDurationForUpdate(withHearingDays, envelope);
        verify(courtScheduleEnrichmentService).enrichWithCourtSchedules(withDuration, envelope);
        assertEquals(enrichedUpdate, result);
    }

    @Test
    public void shouldEnrichUpdateHearingForListingWithCourtCentreDetailsForCrown() {
        // Given
        UpdateHearingForListing crownUpdateHearing = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdateHearing.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        CourtCentreDetails courtCentreDetails = mock(CourtCentreDetails.class);

        UpdateHearingForListing withHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing withDuration = mock(UpdateHearingForListing.class);
        UpdateHearingForListing enrichedUpdate = mock(UpdateHearingForListing.class);

        // Crown update with courtCentreDetails has 3 enrichment steps: days -> duration -> courtSchedule
        when(hearingDaysEnrichmentService.enrichHearing(crownUpdateHearing, envelope, courtCentreDetails))
                .thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(withHearingDays, envelope))
                .thenReturn(withDuration);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(withDuration, envelope))
                .thenReturn(enrichedUpdate);

        // When
        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdateHearing, envelope, courtCentreDetails);

        // Then
        verify(hearingDaysEnrichmentService).enrichHearing(crownUpdateHearing, envelope, courtCentreDetails);
        verify(hearingDurationEnrichmentService).enrichWithDurationForUpdate(withHearingDays, envelope);
        verify(courtScheduleEnrichmentService).enrichWithCourtSchedules(withDuration, envelope);
        assertEquals(enrichedUpdate, result);
    }

    @Test
    public void shouldRouteCrownUpdateThroughMultiDayExtension_whenMultiDayDurationAndNoCourtScheduleId() {
        // No courtScheduleId + a SINGLE day whose duration spans more than one court day (1080 > 360):
        // a raw multi-day booking the listing officer hasn't yet picked sessions for. This hits
        // extend-multiday-hearing. (A courtScheduleId would instead revert to enrichCrownCourtScheduleFirst;
        // per-day entries each ≤ MINUTES_IN_DAY take the plain path — see the plain-path tests below.)
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Collections.emptyList());
        NonDefaultDay noId = NonDefaultDay.nonDefaultDay()
                .withStartTime(ZonedDateTime.parse("2026-05-27T09:00:00Z"))
                .withDuration(1080)
                .build();
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Collections.singletonList(noId));

        UpdateHearingForListing afterExtension = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterDuration = mock(UpdateHearingForListing.class);

        when(courtScheduleEnrichmentService.handleCrownMultiDayExtension(crownUpdate)).thenReturn(afterExtension);
        when(hearingDaysEnrichmentService.enrichHearing(afterExtension, envelope)).thenReturn(afterHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(afterHearingDays, envelope)).thenReturn(afterDuration);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope);

        verify(courtScheduleEnrichmentService).handleCrownMultiDayExtension(crownUpdate);
        verify(courtScheduleEnrichmentService, never()).enrichCrownCourtScheduleFirst(any(UpdateHearingForListing.class), any(JsonEnvelope.class));
        verify(hearingDaysEnrichmentService).enrichHearing(afterExtension, envelope);
        verify(hearingDurationEnrichmentService).enrichWithDurationForUpdate(afterHearingDays, envelope);
        assertEquals(afterDuration, result);
    }

    @Test
    public void shouldRouteCrownUpdateThroughPlainPath_whenPerDayNonDefaultDaysEachWithinOneCourtDayAndNoCourtScheduleId() {
        // Court-room-change shape via nonDefaultDays: each entry = one court day (360), no courtScheduleId.
        // Aggregated duration (720) exceeds MINUTES_IN_DAY but NO single day does, so this is NOT a raw
        // multi-day booking — it must take the plain path (days → duration → courtSchedules), NOT extend.
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Collections.emptyList());
        NonDefaultDay day1 = NonDefaultDay.nonDefaultDay()
                .withStartTime(ZonedDateTime.parse("2026-05-27T09:00:00Z"))
                .withDuration(360)
                .build();
        NonDefaultDay day2 = NonDefaultDay.nonDefaultDay()
                .withStartTime(ZonedDateTime.parse("2026-05-28T09:00:00Z"))
                .withDuration(360)
                .build();
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Arrays.asList(day1, day2));

        UpdateHearingForListing withHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing withDuration = mock(UpdateHearingForListing.class);
        UpdateHearingForListing enrichedUpdate = mock(UpdateHearingForListing.class);

        when(hearingDaysEnrichmentService.enrichHearing(crownUpdate, envelope)).thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(withHearingDays, envelope)).thenReturn(withDuration);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(withDuration, envelope)).thenReturn(enrichedUpdate);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope);

        verify(courtScheduleEnrichmentService, never()).handleCrownMultiDayExtension(any(UpdateHearingForListing.class));
        verify(courtScheduleEnrichmentService, never()).enrichCrownCourtScheduleFirst(any(UpdateHearingForListing.class), any(JsonEnvelope.class));
        assertEquals(enrichedUpdate, result);
    }

    @Test
    public void shouldRouteCrownUpdateThroughCourtScheduleFirst_whenCourtScheduleIdPresentEvenIfMultiDay() {
        // courtScheduleId submitted on a multi-day update → must behave as prior to d62d3446:
        // resolve the chosen sessions via enrichCrownCourtScheduleFirst, NOT extend-multiday-hearing.
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Collections.emptyList());
        NonDefaultDay withId = NonDefaultDay.nonDefaultDay()
                .withStartTime(ZonedDateTime.parse("2026-05-27T09:00:00Z"))
                .withDuration(1080)
                .withCourtScheduleId(UUID.randomUUID().toString())
                .build();
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Collections.singletonList(withId));

        UpdateHearingForListing afterCourtSchedule = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterDuration = mock(UpdateHearingForListing.class);

        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(crownUpdate, envelope)).thenReturn(afterCourtSchedule);
        when(hearingDaysEnrichmentService.enrichHearing(afterCourtSchedule, envelope)).thenReturn(afterHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(afterHearingDays, envelope)).thenReturn(afterDuration);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope);

        verify(courtScheduleEnrichmentService).enrichCrownCourtScheduleFirst(crownUpdate, envelope);
        verify(courtScheduleEnrichmentService, never()).handleCrownMultiDayExtension(any(UpdateHearingForListing.class));
        assertEquals(afterDuration, result);
    }

    @Test
    public void shouldRouteCrownUpdateThroughCourtScheduleFirst_whenSingleDayDurationOnHearingDays() {
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        HearingDay dayWithId = HearingDay.hearingDay()
                .withHearingDate(java.time.LocalDate.parse("2026-05-27"))
                .withCourtScheduleId(UUID.randomUUID())
                .withDurationMinutes(360)
                .build();
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Collections.singletonList(dayWithId));
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Collections.emptyList());

        UpdateHearingForListing afterCourtSchedule = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterDuration = mock(UpdateHearingForListing.class);

        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(crownUpdate, envelope)).thenReturn(afterCourtSchedule);
        when(hearingDaysEnrichmentService.enrichHearing(afterCourtSchedule, envelope)).thenReturn(afterHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(afterHearingDays, envelope)).thenReturn(afterDuration);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope);

        verify(courtScheduleEnrichmentService).enrichCrownCourtScheduleFirst(crownUpdate, envelope);
        verify(courtScheduleEnrichmentService, never()).handleCrownMultiDayExtension(any(UpdateHearingForListing.class));
        assertEquals(afterDuration, result);
    }

    @Test
    public void shouldRouteCrownUpdateWithCourtCentreDetailsThroughPlainPath_whenPerDayHearingDaysEachWithinOneCourtDayAndNoCourtScheduleId() {
        // Court-room-change shape (mirrors HearingDayCourtRoomChangeForCrownIT): per-day hearingDays
        // each = one court day (360), no courtScheduleId. Aggregated 720 > MINUTES_IN_DAY but no single
        // day does, so this is NOT a raw multi-day booking — plain path, NEVER extend-multiday.
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        HearingDay d1 = HearingDay.hearingDay()
                .withHearingDate(LocalDate.parse("2026-05-27"))
                .withDurationMinutes(360)
                .build();
        HearingDay d2 = HearingDay.hearingDay()
                .withHearingDate(LocalDate.parse("2026-05-28"))
                .withDurationMinutes(360)
                .build();
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Arrays.asList(d1, d2));
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Collections.emptyList());
        CourtCentreDetails courtCentreDetails = mock(CourtCentreDetails.class);

        UpdateHearingForListing withHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing withDuration = mock(UpdateHearingForListing.class);
        UpdateHearingForListing enrichedUpdate = mock(UpdateHearingForListing.class);

        when(hearingDaysEnrichmentService.enrichHearing(crownUpdate, envelope, courtCentreDetails)).thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(withHearingDays, envelope)).thenReturn(withDuration);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(withDuration, envelope)).thenReturn(enrichedUpdate);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope, courtCentreDetails);

        verify(courtScheduleEnrichmentService, never()).handleCrownMultiDayExtension(any(UpdateHearingForListing.class));
        verify(courtScheduleEnrichmentService, never()).enrichCrownCourtScheduleFirst(any(UpdateHearingForListing.class), any(JsonEnvelope.class));
        assertEquals(enrichedUpdate, result);
    }

    @Test
    public void shouldRouteCrownUpdateWithCourtCentreDetailsThroughMultiDayExtension_whenSingleDayDurationExceedsOneCourtDayAndNoCourtScheduleId() {
        // A single hearingDay whose own duration spans more than one court day (720 > 360) and no
        // courtScheduleId → raw multi-day booking → extend-multiday-hearing.
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        HearingDay bigDay = HearingDay.hearingDay()
                .withHearingDate(LocalDate.parse("2026-05-27"))
                .withDurationMinutes(720)
                .build();
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Collections.singletonList(bigDay));
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Collections.emptyList());
        CourtCentreDetails courtCentreDetails = mock(CourtCentreDetails.class);

        UpdateHearingForListing afterExtension = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterDuration = mock(UpdateHearingForListing.class);

        when(courtScheduleEnrichmentService.handleCrownMultiDayExtension(crownUpdate)).thenReturn(afterExtension);
        when(hearingDaysEnrichmentService.enrichHearing(afterExtension, envelope, courtCentreDetails)).thenReturn(afterHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(afterHearingDays, envelope)).thenReturn(afterDuration);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope, courtCentreDetails);

        verify(courtScheduleEnrichmentService).handleCrownMultiDayExtension(crownUpdate);
        verify(courtScheduleEnrichmentService, never()).enrichCrownCourtScheduleFirst(any(UpdateHearingForListing.class), any(JsonEnvelope.class));
        assertEquals(afterDuration, result);
    }

    @Test
    public void shouldRouteCrownUpdateWithCourtCentreDetailsThroughCourtScheduleFirst_whenCourtScheduleIdPresentEvenIfMultiDay() {
        // courtScheduleId submitted on a multi-day update (with courtCentreDetails) → pre-d62d3446
        // behaviour: enrichCrownCourtScheduleFirst, never extend-multiday-hearing.
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        HearingDay d1 = HearingDay.hearingDay()
                .withHearingDate(LocalDate.parse("2026-05-27"))
                .withCourtScheduleId(UUID.randomUUID())
                .withDurationMinutes(360)
                .build();
        HearingDay d2 = HearingDay.hearingDay()
                .withHearingDate(LocalDate.parse("2026-05-28"))
                .withDurationMinutes(360)
                .build();
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Arrays.asList(d1, d2));
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Collections.emptyList());
        CourtCentreDetails courtCentreDetails = mock(CourtCentreDetails.class);

        UpdateHearingForListing afterCourtSchedule = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterDuration = mock(UpdateHearingForListing.class);

        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(crownUpdate, envelope)).thenReturn(afterCourtSchedule);
        when(hearingDaysEnrichmentService.enrichHearing(afterCourtSchedule, envelope, courtCentreDetails)).thenReturn(afterHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(afterHearingDays, envelope)).thenReturn(afterDuration);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope, courtCentreDetails);

        verify(courtScheduleEnrichmentService).enrichCrownCourtScheduleFirst(crownUpdate, envelope);
        verify(courtScheduleEnrichmentService, never()).handleCrownMultiDayExtension(any(UpdateHearingForListing.class));
        assertEquals(afterDuration, result);
    }

    @Test
    public void shouldRouteCrownUpdateWithCourtCentreDetailsThroughCourtScheduleFirst_whenCourtScheduleIdOnHearingDays() {
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        HearingDay dayWithId = HearingDay.hearingDay()
                .withHearingDate(LocalDate.parse("2026-05-27"))
                .withCourtScheduleId(UUID.randomUUID())
                .withDurationMinutes(360)
                .build();
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Collections.singletonList(dayWithId));
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Collections.emptyList());
        CourtCentreDetails courtCentreDetails = mock(CourtCentreDetails.class);

        UpdateHearingForListing afterCourtSchedule = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterDuration = mock(UpdateHearingForListing.class);

        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(crownUpdate, envelope)).thenReturn(afterCourtSchedule);
        when(hearingDaysEnrichmentService.enrichHearing(afterCourtSchedule, envelope, courtCentreDetails)).thenReturn(afterHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(afterHearingDays, envelope)).thenReturn(afterDuration);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope, courtCentreDetails);

        verify(courtScheduleEnrichmentService).enrichCrownCourtScheduleFirst(crownUpdate, envelope);
        verify(hearingDaysEnrichmentService).enrichHearing(afterCourtSchedule, envelope, courtCentreDetails);
        verify(hearingDurationEnrichmentService).enrichWithDurationForUpdate(afterHearingDays, envelope);
        assertEquals(afterDuration, result);
    }

    // ─── CROWN unallocation enrichment tests ─────────────────────────────

    @Test
    void shouldRouteCrownUpdateThroughUnallocationPath_whenAllDaysHaveCourtScheduleIdAndAnyDayHasNoCourtRoomId() {
        // All hearing days have courtScheduleId (previously fully allocated) and at least one
        // has no courtRoomId (room assignment removed) → unallocation path.
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        HearingDay d1 = HearingDay.hearingDay()
                .withHearingDate(LocalDate.parse("2026-05-27"))
                .withCourtScheduleId(UUID.randomUUID())
                .withCourtRoomId(UUID.randomUUID())
                .withDurationMinutes(360)
                .build();
        HearingDay d2 = HearingDay.hearingDay()
                .withHearingDate(LocalDate.parse("2026-05-28"))
                .withCourtScheduleId(UUID.randomUUID())
                // courtRoomId intentionally null — signals unallocation of this day
                .withDurationMinutes(360)
                .build();
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Arrays.asList(d1, d2));
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Collections.emptyList());

        UpdateHearingForListing afterDraftSlots = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterDuration = mock(UpdateHearingForListing.class);

        when(courtScheduleEnrichmentService.enrichUnallocationWithDraftSlots(crownUpdate, envelope)).thenReturn(afterDraftSlots);
        when(hearingDaysEnrichmentService.enrichHearing(afterDraftSlots, envelope)).thenReturn(afterHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(afterHearingDays, envelope)).thenReturn(afterDuration);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope);

        verify(courtScheduleEnrichmentService).enrichUnallocationWithDraftSlots(crownUpdate, envelope);
        verify(courtScheduleEnrichmentService, never()).enrichCrownCourtScheduleFirst(any(UpdateHearingForListing.class), any(JsonEnvelope.class));
        verify(courtScheduleEnrichmentService, never()).handleCrownMultiDayExtension(any(UpdateHearingForListing.class));
        assertEquals(afterDuration, result);
    }

    @Test
    void shouldNotRouteThroughUnallocationPath_whenOnlySomeDaysHaveCourtScheduleId() {
        // Only some days have courtScheduleId — new allocation, NOT unallocation.
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        HearingDay d1 = HearingDay.hearingDay()
                .withHearingDate(LocalDate.parse("2026-05-27"))
                .withCourtScheduleId(UUID.randomUUID())
                .withDurationMinutes(360)
                .build();
        HearingDay d2 = HearingDay.hearingDay()
                .withHearingDate(LocalDate.parse("2026-05-28"))
                .withDurationMinutes(360)
                // no courtScheduleId on d2
                .build();
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Arrays.asList(d1, d2));
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Collections.emptyList());

        UpdateHearingForListing afterCourtSchedule = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterDuration = mock(UpdateHearingForListing.class);

        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(crownUpdate, envelope)).thenReturn(afterCourtSchedule);
        when(hearingDaysEnrichmentService.enrichHearing(afterCourtSchedule, envelope)).thenReturn(afterHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(afterHearingDays, envelope)).thenReturn(afterDuration);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope);

        verify(courtScheduleEnrichmentService, never()).enrichUnallocationWithDraftSlots(any(), any());
        verify(courtScheduleEnrichmentService).enrichCrownCourtScheduleFirst(crownUpdate, envelope);
        assertEquals(afterDuration, result);
    }

    @Test
    void shouldRouteCrownUpdateThroughUnallocationPath_whenNonDefaultDaysHaveMixOfRoomIdPresentAndAbsent() {
        // Court-calendar CROWN unallocation shape: days come via nonDefaultDays (not hearingDays).
        // All days have courtScheduleId; at least one has roomId (still allocated), at least one
        // does not (being unallocated) — MIX → must route to enrichUnallocationWithDraftSlots.
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Collections.emptyList());

        NonDefaultDay nd1 = NonDefaultDay.nonDefaultDay()
                .withCourtScheduleId(UUID.randomUUID().toString())
                .withRoomId(UUID.randomUUID().toString())                // still allocated
                .withStartTime(ZonedDateTime.parse("2026-05-27T09:00:00Z"))
                .withDuration(360)
                .build();
        NonDefaultDay nd2 = NonDefaultDay.nonDefaultDay()
                .withCourtScheduleId(UUID.randomUUID().toString())
                // no withRoomId — room removed, signals unallocation
                .withStartTime(ZonedDateTime.parse("2026-05-28T09:00:00Z"))
                .withDuration(360)
                .build();
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Arrays.asList(nd1, nd2));

        UpdateHearingForListing afterDraftSlots = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterDuration = mock(UpdateHearingForListing.class);

        when(courtScheduleEnrichmentService.enrichUnallocationWithDraftSlots(crownUpdate, envelope)).thenReturn(afterDraftSlots);
        when(hearingDaysEnrichmentService.enrichHearing(afterDraftSlots, envelope)).thenReturn(afterHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(afterHearingDays, envelope)).thenReturn(afterDuration);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope);

        verify(courtScheduleEnrichmentService).enrichUnallocationWithDraftSlots(crownUpdate, envelope);
        verify(courtScheduleEnrichmentService, never()).enrichCrownCourtScheduleFirst(any(UpdateHearingForListing.class), any(JsonEnvelope.class));
        assertEquals(afterDuration, result);
    }

    @Test
    void shouldNotRouteThroughUnallocationPath_whenAllNonDefaultDaysHaveRoomId() {
        // All nonDefaultDays have courtScheduleId AND roomId — this is a regular allocation/room
        // update, not an unallocation. No MIX → must NOT route to enrichUnallocationWithDraftSlots.
        UpdateHearingForListing crownUpdate = mock(UpdateHearingForListing.class);
        lenient().when(crownUpdate.getJurisdictionType()).thenReturn(JurisdictionType.CROWN);
        lenient().when(crownUpdate.getHearingDays()).thenReturn(Collections.emptyList());

        NonDefaultDay nd1 = NonDefaultDay.nonDefaultDay()
                .withCourtScheduleId(UUID.randomUUID().toString())
                .withRoomId(UUID.randomUUID().toString())
                .withStartTime(ZonedDateTime.parse("2026-05-27T09:00:00Z"))
                .withDuration(360)
                .build();
        NonDefaultDay nd2 = NonDefaultDay.nonDefaultDay()
                .withCourtScheduleId(UUID.randomUUID().toString())
                .withRoomId(UUID.randomUUID().toString())
                .withStartTime(ZonedDateTime.parse("2026-05-28T09:00:00Z"))
                .withDuration(360)
                .build();
        lenient().when(crownUpdate.getNonDefaultDays()).thenReturn(Arrays.asList(nd1, nd2));

        UpdateHearingForListing afterCourtSchedule = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing afterDuration = mock(UpdateHearingForListing.class);

        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(crownUpdate, envelope)).thenReturn(afterCourtSchedule);
        when(hearingDaysEnrichmentService.enrichHearing(afterCourtSchedule, envelope)).thenReturn(afterHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(afterHearingDays, envelope)).thenReturn(afterDuration);

        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(crownUpdate, envelope);

        verify(courtScheduleEnrichmentService, never()).enrichUnallocationWithDraftSlots(any(), any());
        verify(courtScheduleEnrichmentService).enrichCrownCourtScheduleFirst(crownUpdate, envelope);
        assertEquals(afterDuration, result);
    }

    // ─── MAGS update enrichment tests ────────────────────────────────────

    @Test
    public void shouldEnrichUpdateHearingForListingForMagistrates() {
        // Given
        UpdateHearingForListing magsUpdateHearing = mock(UpdateHearingForListing.class);
        lenient().when(magsUpdateHearing.getJurisdictionType()).thenReturn(JurisdictionType.MAGISTRATES);

        UpdateHearingForListing withHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing withDuration = mock(UpdateHearingForListing.class);
        UpdateHearingForListing enrichedUpdate = mock(UpdateHearingForListing.class);

        when(hearingDaysEnrichmentService.enrichHearing(magsUpdateHearing, envelope))
                .thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(withHearingDays, envelope))
                .thenReturn(withDuration);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(withDuration, envelope))
                .thenReturn(enrichedUpdate);

        // When
        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(magsUpdateHearing, envelope);

        // Then
        verify(hearingDaysEnrichmentService).enrichHearing(magsUpdateHearing, envelope);
        verify(hearingDurationEnrichmentService).enrichWithDurationForUpdate(withHearingDays, envelope);
        verify(courtScheduleEnrichmentService).enrichWithCourtSchedules(withDuration, envelope);
        assertEquals(enrichedUpdate, result);
    }

    @Test
    public void shouldEnrichUpdateHearingForListingWithCourtCentreDetailsForMagistrates() {
        // Given
        UpdateHearingForListing magsUpdateHearing = mock(UpdateHearingForListing.class);
        lenient().when(magsUpdateHearing.getJurisdictionType()).thenReturn(JurisdictionType.MAGISTRATES);
        CourtCentreDetails courtCentreDetails = mock(CourtCentreDetails.class);

        UpdateHearingForListing withHearingDays = mock(UpdateHearingForListing.class);
        UpdateHearingForListing withDuration = mock(UpdateHearingForListing.class);
        UpdateHearingForListing enrichedUpdate = mock(UpdateHearingForListing.class);

        when(hearingDaysEnrichmentService.enrichHearing(magsUpdateHearing, envelope, courtCentreDetails))
                .thenReturn(withHearingDays);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(withHearingDays, envelope))
                .thenReturn(withDuration);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(withDuration, envelope))
                .thenReturn(enrichedUpdate);

        // When
        UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(magsUpdateHearing, envelope, courtCentreDetails);

        // Then
        verify(hearingDaysEnrichmentService).enrichHearing(magsUpdateHearing, envelope, courtCentreDetails);
        verify(hearingDurationEnrichmentService).enrichWithDurationForUpdate(withHearingDays, envelope);
        verify(courtScheduleEnrichmentService).enrichWithCourtSchedules(withDuration, envelope);
        assertEquals(enrichedUpdate, result);
    }

    // ─── Unsupported jurisdiction type tests ─────────────────────────────

    @Test
    public void shouldThrowExceptionForUnsupportedJurisdictionInEnrichListCourtHearing() {
        HearingListingNeeds unsupportedHearing = mock(HearingListingNeeds.class);
        when(unsupportedHearing.getJurisdictionType()).thenReturn(null);

        List<HearingListingNeeds> hearings = Arrays.asList(unsupportedHearing);

        assertThrows(IllegalArgumentException.class,
                () -> orchestrator.enrichListCourtHearing(hearings, envelope));
    }

    @Test
    public void shouldThrowExceptionForUnsupportedJurisdictionInEnrichUpdateHearingForListing() {
        UpdateHearingForListing unsupportedHearing = mock(UpdateHearingForListing.class);
        when(unsupportedHearing.getJurisdictionType()).thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> orchestrator.enrichUpdateHearingForListing(unsupportedHearing, envelope));
    }

    @Test
    public void shouldThrowExceptionForUnsupportedJurisdictionInEnrichUpdateHearingForListingWithCourtCentre() {
        UpdateHearingForListing unsupportedHearing = mock(UpdateHearingForListing.class);
        when(unsupportedHearing.getJurisdictionType()).thenReturn(null);
        CourtCentreDetails courtCentreDetails = mock(CourtCentreDetails.class);

        assertThrows(IllegalArgumentException.class,
                () -> orchestrator.enrichUpdateHearingForListing(unsupportedHearing, envelope, courtCentreDetails));
    }

    // ─── Static utility method tests ─────────────────────────────────────

    @Test
    public void shouldSequenceValidHearingDays() {
        HearingDay day1 = HearingDay.hearingDay()
                .withHearingDate(LocalDate.of(2026, 3, 2))
                .withDurationMinutes(240)
                .build();
        HearingDay day2 = HearingDay.hearingDay()
                .withHearingDate(LocalDate.of(2026, 3, 3))
                .withDurationMinutes(240)
                .build();

        List<HearingDay> result = HearingEnrichmentOrchestrator.sequenceValidHearingDays(Arrays.asList(day1, day2));

        assertThat(result.size(), is(2));
        assertThat(result.get(0).getSequence(), is(1));
        assertThat(result.get(1).getSequence(), is(2));
    }

    @Test
    public void shouldOrderAndFilterOutNonSittingDays() {
        LocalDate mar2 = LocalDate.of(2026, 3, 2);
        LocalDate mar3 = LocalDate.of(2026, 3, 3);
        LocalDate mar4 = LocalDate.of(2026, 3, 4);

        HearingDay day1 = HearingDay.hearingDay().withHearingDate(mar4).withDurationMinutes(240).build();
        HearingDay day2 = HearingDay.hearingDay().withHearingDate(mar2).withDurationMinutes(240).build();
        HearingDay day3 = HearingDay.hearingDay().withHearingDate(mar3).withDurationMinutes(240).build();

        // mar3 is a non-sitting day
        List<HearingDay> result = HearingEnrichmentOrchestrator.orderAndFilterOutNonSittingDays(
                Arrays.asList(day1, day2, day3), Arrays.asList(mar3));

        assertThat(result.size(), is(2));
        assertThat(result.get(0).getHearingDate(), is(mar2));
        assertThat(result.get(1).getHearingDate(), is(mar4));
        // Sequence should be reset to 0
        assertThat(result.get(0).getSequence(), is(0));
    }

    @Test
    public void shouldOrderAndFilterWithEmptyNonSittingDays() {
        LocalDate mar2 = LocalDate.of(2026, 3, 2);
        HearingDay day1 = HearingDay.hearingDay().withHearingDate(mar2).withDurationMinutes(360).build();

        List<HearingDay> result = HearingEnrichmentOrchestrator.orderAndFilterOutNonSittingDays(
                Arrays.asList(day1), new ArrayList<>());

        assertThat(result.size(), is(1));
        assertThat(result.get(0).getHearingDate(), is(mar2));
    }

    @Test
    public void shouldGetTotalDuration() {
        HearingDay day1 = HearingDay.hearingDay().withHearingDate(LocalDate.now()).withDurationMinutes(240).build();
        HearingDay day2 = HearingDay.hearingDay().withHearingDate(LocalDate.now().plusDays(1)).withDurationMinutes(360).build();

        int total = HearingEnrichmentOrchestrator.getTotalDuration(Arrays.asList(day1, day2));

        assertThat(total, is(600));
    }

    @Test
    public void shouldGetTotalDurationWithNullMinutes() {
        HearingDay day1 = HearingDay.hearingDay().withHearingDate(LocalDate.now()).withDurationMinutes(240).build();
        HearingDay day2 = HearingDay.hearingDay().withHearingDate(LocalDate.now().plusDays(1)).build(); // null duration

        int total = HearingEnrichmentOrchestrator.getTotalDuration(Arrays.asList(day1, day2));

        // null durationMinutes defaults to DEFAULT_MIN (20)
        assertThat(total, is(260));
    }

    // ─── recalculateDurationSequenceAndEndDatesForHearingDays (UpdateHearingForListing) tests ─────

    @Test
    public void shouldReturnUnchangedUpdateHearingWhenHearingDaysEmpty() {
        UpdateHearingForListing hearing = UpdateHearingForListing.updateHearingForListing()
                .withHearingDays(Collections.emptyList())
                .build();

        UpdateHearingForListing result = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(hearing);

        assertThat(result.getHearingDays(), is(Collections.emptyList()));
    }

    @Test
    public void shouldRecalculateEndDateForUpdateHearing() {
        LocalDate mar2 = LocalDate.of(2026, 3, 2);
        LocalDate mar3 = LocalDate.of(2026, 3, 3);

        HearingDay day1 = HearingDay.hearingDay().withHearingDate(mar2).withDurationMinutes(360).build();
        HearingDay day2 = HearingDay.hearingDay().withHearingDate(mar3).withDurationMinutes(360).build();

        UpdateHearingForListing hearing = UpdateHearingForListing.updateHearingForListing()
                .withHearingDays(Arrays.asList(day1, day2))
                .build();

        UpdateHearingForListing result = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(hearing);

        assertThat(result.getEndDate(), is(mar3));
        assertThat(result.getHearingDays().size(), is(2));
    }

    @Test
    public void shouldFilterNonSittingDaysFromUpdateHearing() {
        LocalDate mar2 = LocalDate.of(2026, 3, 2);
        LocalDate mar3 = LocalDate.of(2026, 3, 3);
        LocalDate mar4 = LocalDate.of(2026, 3, 4);

        HearingDay day1 = HearingDay.hearingDay().withHearingDate(mar2).withDurationMinutes(360).build();
        HearingDay day2 = HearingDay.hearingDay().withHearingDate(mar3).withDurationMinutes(360).build();
        HearingDay day3 = HearingDay.hearingDay().withHearingDate(mar4).withDurationMinutes(360).build();

        UpdateHearingForListing hearing = UpdateHearingForListing.updateHearingForListing()
                .withHearingDays(Arrays.asList(day1, day2, day3))
                .withNonSittingDays(Collections.singletonList(mar3))
                .build();

        UpdateHearingForListing result = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(hearing);

        assertThat(result.getHearingDays().size(), is(2));
        assertThat(result.getEndDate(), is(mar4));
    }

    // ─── recalculateDurationSequenceAndEndDatesForHearingDays (List<HearingListingNeeds>) tests ──

    @Test
    public void shouldRecalculateEndDateForHearingListingNeeds() {
        LocalDate mar2 = LocalDate.of(2026, 3, 2);
        LocalDate mar4 = LocalDate.of(2026, 3, 4);

        HearingDay day1 = HearingDay.hearingDay().withHearingDate(mar2).withDurationMinutes(360).build();
        HearingDay day2 = HearingDay.hearingDay().withHearingDate(mar4).withDurationMinutes(360).build();

        HearingListingNeeds hearing = HearingListingNeeds.hearingListingNeeds()
                .withHearingDays(Arrays.asList(day1, day2))
                .withEstimatedMinutes(720)
                .build();

        List<HearingListingNeeds> result = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(
                Arrays.asList(hearing));

        assertThat(result.size(), is(1));
        assertThat(result.get(0).getEndDate(), is(mar4.toString()));
        assertThat(result.get(0).getEstimatedMinutes(), is(720));
    }

    @Test
    public void shouldPreserveHearingWithEmptyHearingDays() {
        HearingListingNeeds hearing = HearingListingNeeds.hearingListingNeeds()
                .withEstimatedMinutes(240)
                .build();

        List<HearingListingNeeds> result = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(
                Arrays.asList(hearing));

        assertThat(result.size(), is(1));
        assertThat(result.get(0).getEstimatedMinutes(), is(240));
    }

    @Test
    public void shouldFilterNonSittingDaysForHearingListingNeeds() {
        LocalDate mar2 = LocalDate.of(2026, 3, 2);
        LocalDate mar3 = LocalDate.of(2026, 3, 3);

        HearingDay day1 = HearingDay.hearingDay().withHearingDate(mar2).withDurationMinutes(360).build();
        HearingDay day2 = HearingDay.hearingDay().withHearingDate(mar3).withDurationMinutes(360).build();

        HearingListingNeeds hearing = HearingListingNeeds.hearingListingNeeds()
                .withHearingDays(Arrays.asList(day1, day2))
                .withNonSittingDays(Collections.singletonList(mar3.toString()))
                .withEstimatedMinutes(720)
                .build();

        List<HearingListingNeeds> result = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(
                Arrays.asList(hearing));

        assertThat(result.size(), is(1));
        assertThat(result.get(0).getHearingDays().size(), is(1));
        assertThat(result.get(0).getEndDate(), is(mar2.toString()));
    }

    @Test
    public void shouldSequenceTheBookedDayOfAWeekCommencingHearingAndLeaveItsOtherValuesAlone() {
        final LocalDate monday = LocalDate.of(2026, 11, 30);
        final UUID courtScheduleId = UUID.randomUUID();
        final ZonedDateTime sessionStart = ZonedDateTime.of(monday, LocalTime.of(10, 0), ZoneOffset.UTC);
        final HearingDay bookedDay = HearingDay.hearingDay()
                .withHearingDate(monday)
                .withStartTime(sessionStart)
                .withEndTime(sessionStart.plusMinutes(25))
                .withDurationMinutes(25)
                .withCourtScheduleId(courtScheduleId)
                .withIsDraft(true)
                .build();
        final HearingListingNeeds hearing = HearingListingNeeds.hearingListingNeeds()
                .withHearingDays(Collections.singletonList(bookedDay))
                .withWeekCommencingDate(WeekCommencingDate.weekCommencingDate().withStartDate(monday.toString()).build())
                .withEstimatedMinutes(240)
                .build();

        final List<HearingListingNeeds> result = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(
                Arrays.asList(hearing));

        assertThat(result.size(), is(1));
        final HearingListingNeeds weekCommencingHearing = result.get(0);
        assertThat(weekCommencingHearing.getHearingDays().size(), is(1));
        final HearingDay sequencedDay = weekCommencingHearing.getHearingDays().get(0);
        assertThat(sequencedDay.getSequence(), is(0));
        assertThat(sequencedDay.getCourtScheduleId(), is(courtScheduleId));
        assertThat(sequencedDay.getHearingDate(), is(monday));
        assertThat(sequencedDay.getStartTime(), is(sessionStart));
        assertThat(sequencedDay.getEndTime(), is(sessionStart.plusMinutes(25)));
        assertThat(sequencedDay.getDurationMinutes(), is(25));
        assertThat(sequencedDay.getIsDraft(), is(true));
        assertThat(weekCommencingHearing.getWeekCommencingDate().getStartDate(), is(monday.toString()));
        assertThat(weekCommencingHearing.getWeekCommencingDate().getDuration(), is(1));
        assertThat(weekCommencingHearing.getEstimatedMinutes(), is(240));
        assertThat(weekCommencingHearing.getEndDate(), is(nullValue()));
    }

    @Test
    public void shouldOrderTheDaysOfAWeekCommencingHearingByDateAndKeepEveryDay() {
        final LocalDate monday = LocalDate.of(2026, 11, 30);
        final UUID mondaySession = UUID.randomUUID();
        final UUID tuesdaySession = UUID.randomUUID();
        final UUID courtCentreId = UUID.randomUUID();
        final UUID courtRoomId = UUID.randomUUID();
        final HearingDay tuesday = HearingDay.hearingDay().withHearingDate(monday.plusDays(1)).withDurationMinutes(360)
                .withCourtScheduleId(tuesdaySession).withCourtCentreId(courtCentreId).withCourtRoomId(courtRoomId).build();
        final HearingDay mondayDay = HearingDay.hearingDay().withHearingDate(monday).withDurationMinutes(360)
                .withCourtScheduleId(mondaySession).withCourtCentreId(courtCentreId).withCourtRoomId(courtRoomId).build();
        final HearingListingNeeds hearing = HearingListingNeeds.hearingListingNeeds()
                .withHearingDays(Arrays.asList(tuesday, mondayDay))
                .withNonSittingDays(Collections.singletonList(monday.toString()))
                .withWeekCommencingDate(WeekCommencingDate.weekCommencingDate().withStartDate(monday.toString()).build())
                .build();

        final List<HearingDay> days = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(
                Arrays.asList(hearing)).get(0).getHearingDays();

        assertThat(days.size(), is(2));
        assertThat(days.get(0).getCourtScheduleId(), is(mondaySession));
        assertThat(days.get(1).getCourtScheduleId(), is(tuesdaySession));
        assertThat(days.get(0).getSequence(), is(0));
        assertThat(days.get(1).getSequence(), is(0));
        assertThat(days.get(0).getCourtCentreId(), is(courtCentreId));
        assertThat(days.get(0).getCourtRoomId(), is(courtRoomId));
    }

    @Test
    public void shouldLeaveAWeekCommencingHearingWithNoDaysWithoutDays() {
        final HearingListingNeeds hearing = HearingListingNeeds.hearingListingNeeds()
                .withWeekCommencingDate(WeekCommencingDate.weekCommencingDate().withStartDate("2026-11-30").withDuration(2).build())
                .withEstimatedMinutes(240)
                .build();

        final List<HearingListingNeeds> result = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(
                Arrays.asList(hearing));

        assertThat(result.get(0).getHearingDays(), is(nullValue()));
        assertThat(result.get(0).getWeekCommencingDate().getDuration(), is(2));
    }

    @Test
    public void shouldSequenceTheDayOfAWeekCommencingUpdateAndNeverGiveItFixedDates() {
        final UUID courtScheduleId = UUID.randomUUID();
        final LocalDate monday = LocalDate.of(2026, 12, 7);
        final UpdateHearingForListing weekCommencingUpdate = UpdateHearingForListing.updateHearingForListing()
                .withHearingId(UUID.randomUUID())
                .withJurisdictionType(JurisdictionType.CROWN)
                .withWeekCommencingStartDate(monday)
                .withWeekCommencingEndDate(monday.plusDays(6))
                .withWeekCommencingDurationInWeeks(1)
                .withHearingDays(Collections.singletonList(HearingDay.hearingDay()
                        .withCourtScheduleId(courtScheduleId)
                        .withHearingDate(monday)
                        .withDurationMinutes(25)
                        .withIsDraft(true)
                        .build()))
                .build();

        final UpdateHearingForListing result = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(weekCommencingUpdate);

        assertThat(result.getStartDate(), is(nullValue()));
        assertThat(result.getEndDate(), is(nullValue()));
        assertThat(result.getWeekCommencingStartDate(), is(monday));
        assertThat(result.getWeekCommencingEndDate(), is(monday.plusDays(6)));
        assertThat(result.getWeekCommencingDurationInWeeks(), is(1));
        assertThat(result.getHearingDays().size(), is(1));
        assertThat(result.getHearingDays().get(0).getSequence(), is(0));
        assertThat(result.getHearingDays().get(0).getCourtScheduleId(), is(courtScheduleId));
        assertThat(result.getHearingDays().get(0).getHearingDate(), is(monday));
        assertThat(result.getHearingDays().get(0).getDurationMinutes(), is(25));
        assertThat(result.getHearingDays().get(0).getIsDraft(), is(true));
    }

    @Test
    public void shouldWorkOutTheEndOfTheWeekAndSequenceTheDayWhenAWeekCommencingUpdateHasNoEndDate() {
        final LocalDate monday = LocalDate.of(2026, 12, 7);
        final UpdateHearingForListing.Builder weekCommencingUpdate = UpdateHearingForListing.updateHearingForListing()
                .withHearingId(UUID.randomUUID())
                .withJurisdictionType(JurisdictionType.CROWN)
                .withWeekCommencingStartDate(monday)
                .withHearingDays(Collections.singletonList(HearingDay.hearingDay().withHearingDate(monday).withDurationMinutes(25).build()));

        final UpdateHearingForListing defaulted = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(weekCommencingUpdate.build());
        final UpdateHearingForListing twoWeeks = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(
                weekCommencingUpdate.withWeekCommencingDurationInWeeks(2).build());

        assertThat(defaulted.getWeekCommencingDurationInWeeks(), is(1));
        assertThat(defaulted.getWeekCommencingEndDate(), is(monday.plusDays(6)));
        assertThat(defaulted.getEndDate(), is(nullValue()));
        assertThat(defaulted.getHearingDays().get(0).getSequence(), is(0));
        assertThat(twoWeeks.getWeekCommencingDurationInWeeks(), is(2));
        assertThat(twoWeeks.getWeekCommencingEndDate(), is(monday.plusDays(13)));
    }

    @Test
    public void shouldLeaveAWeekCommencingUpdateWithNoDaysAsItIs() {
        final LocalDate monday = LocalDate.of(2026, 12, 7);
        final UpdateHearingForListing withoutDays = UpdateHearingForListing.updateHearingForListing()
                .withHearingId(UUID.randomUUID())
                .withJurisdictionType(JurisdictionType.CROWN)
                .withWeekCommencingStartDate(monday)
                .withWeekCommencingEndDate(monday.plusDays(13))
                .withWeekCommencingDurationInWeeks(2)
                .build();
        final UpdateHearingForListing withoutDaysOrEndDate = UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(withoutDays)
                .withWeekCommencingEndDate(null)
                .build();

        final UpdateHearingForListing unchanged = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(withoutDays);
        final UpdateHearingForListing endDateAdded = HearingEnrichmentOrchestrator.recalculateDurationSequenceAndEndDatesForHearingDays(withoutDaysOrEndDate);

        assertThat(unchanged, is(sameInstance(withoutDays)));
        assertThat(endDateAdded.getWeekCommencingEndDate(), is(monday.plusDays(13)));
        assertThat(endDateAdded.getHearingDays(), is(nullValue()));
        assertThat(endDateAdded.getEndDate(), is(nullValue()));
    }

    @Test
    public void shouldLetTheSessionDecideWhenACrownUpdateSendsWeekCommencingDatesWithASession() {
        final UUID courtScheduleId = UUID.randomUUID();
        final LocalDate monday = LocalDate.of(2026, 12, 7);
        final UpdateHearingForListing submitted = UpdateHearingForListing.updateHearingForListing()
                .withHearingId(UUID.randomUUID())
                .withJurisdictionType(JurisdictionType.CROWN)
                .withWeekCommencingStartDate(monday.minusWeeks(1))
                .withWeekCommencingEndDate(monday.minusDays(1))
                .withWeekCommencingDurationInWeeks(1)
                .withNonDefaultDays(Collections.singletonList(NonDefaultDay.nonDefaultDay()
                        .withCourtScheduleId(courtScheduleId.toString())
                        .withStartTime(ZonedDateTime.parse("2026-12-07T10:00:00Z"))
                        .withDuration(25)
                        .withVirtual(true)
                        .build()))
                .build();
        final UpdateHearingForListing afterCourtSchedule = UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(submitted)
                .withWeekCommencingStartDate(monday)
                .withWeekCommencingEndDate(monday.plusDays(6))
                .build();
        final ArgumentCaptor<UpdateHearingForListing> routed = ArgumentCaptor.forClass(UpdateHearingForListing.class);
        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(routed.capture(), any(JsonEnvelope.class))).thenReturn(afterCourtSchedule);
        when(hearingDaysEnrichmentService.enrichHearing(afterCourtSchedule, envelope)).thenReturn(afterCourtSchedule);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(afterCourtSchedule, envelope)).thenReturn(afterCourtSchedule);

        final UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(submitted, envelope);

        assertThat(routed.getValue().getWeekCommencingStartDate(), is(nullValue()));
        assertThat(routed.getValue().getWeekCommencingEndDate(), is(nullValue()));
        assertThat(routed.getValue().getWeekCommencingDurationInWeeks(), is(nullValue()));
        assertThat(routed.getValue().getStartDate(), is(monday));
        assertThat(routed.getValue().getEndDate(), is(monday));
        assertThat(routed.getValue().getNonDefaultDays().get(0).getCourtScheduleId(), is(courtScheduleId.toString()));
        assertThat(result.getWeekCommencingStartDate(), is(monday));
        verify(courtScheduleEnrichmentService, never()).enrichWithCourtSchedules(any(UpdateHearingForListing.class), any(JsonEnvelope.class));
    }

    @Test
    public void shouldKeepALegacyWeekCommencingUpdateWithNoSessionOffTheSessionRoute() {
        final LocalDate monday = LocalDate.of(2026, 12, 7);
        final UpdateHearingForListing legacy = UpdateHearingForListing.updateHearingForListing()
                .withHearingId(UUID.randomUUID())
                .withJurisdictionType(JurisdictionType.CROWN)
                .withWeekCommencingStartDate(monday)
                .withWeekCommencingEndDate(monday.plusDays(6))
                .withWeekCommencingDurationInWeeks(1)
                .withNonDefaultDays(Collections.emptyList())
                .build();
        when(hearingDaysEnrichmentService.enrichHearing(legacy, envelope)).thenReturn(legacy);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(legacy, envelope)).thenReturn(legacy);
        when(courtScheduleEnrichmentService.enrichWithCourtSchedules(legacy, envelope)).thenReturn(legacy);

        final UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(legacy, envelope);

        assertThat(result, is(sameInstance(legacy)));
        verify(courtScheduleEnrichmentService, never()).enrichCrownCourtScheduleFirst(any(UpdateHearingForListing.class), any(JsonEnvelope.class));
    }

    @Test
    public void shouldLeaveTheSessionLookupOfACrownUpdateOverOneCourtDayToTheSessionRoute() {
        final UpdateHearingForListing overOneCourtDay = crownUpdateWithSession(720);
        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(overOneCourtDay, envelope)).thenReturn(overOneCourtDay);
        when(hearingDaysEnrichmentService.enrichHearing(overOneCourtDay, envelope)).thenReturn(overOneCourtDay);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(overOneCourtDay, envelope)).thenReturn(overOneCourtDay);

        final UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(overOneCourtDay, envelope);

        assertThat(result, is(sameInstance(overOneCourtDay)));
        verify(courtScheduleEnrichmentService).enrichCrownCourtScheduleFirst(overOneCourtDay, envelope);
        verifyNoMoreInteractions(courtScheduleEnrichmentService);
    }

    @Test
    public void shouldLeaveTheSessionLookupOfACrownUpdateOverOneCourtDayToTheSessionRouteWhenCourtCentreDetailsAreGiven() {
        final UpdateHearingForListing overOneCourtDay = crownUpdateWithSession(720);
        final CourtCentreDetails courtCentreDetails = CourtCentreDetails.courtCentreDetails().withDefaultDuration(30).build();
        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(overOneCourtDay, envelope)).thenReturn(overOneCourtDay);
        when(hearingDaysEnrichmentService.enrichHearing(overOneCourtDay, envelope, courtCentreDetails)).thenReturn(overOneCourtDay);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(overOneCourtDay, envelope)).thenReturn(overOneCourtDay);

        final UpdateHearingForListing result = orchestrator.enrichUpdateHearingForListing(overOneCourtDay, envelope, courtCentreDetails);

        assertThat(result, is(sameInstance(overOneCourtDay)));
        verify(courtScheduleEnrichmentService).enrichCrownCourtScheduleFirst(overOneCourtDay, envelope);
        verifyNoMoreInteractions(courtScheduleEnrichmentService);
    }

    @Test
    public void shouldNotLookUpSessionsTwiceForASingleDayCrownUpdate() {
        final UpdateHearingForListing singleDay = crownUpdateWithSession(25);
        when(courtScheduleEnrichmentService.enrichCrownCourtScheduleFirst(singleDay, envelope)).thenReturn(singleDay);
        when(hearingDaysEnrichmentService.enrichHearing(singleDay, envelope)).thenReturn(singleDay);
        when(hearingDurationEnrichmentService.enrichWithDurationForUpdate(singleDay, envelope)).thenReturn(singleDay);

        orchestrator.enrichUpdateHearingForListing(singleDay, envelope);

        verify(courtScheduleEnrichmentService, never()).rejectWeekCommencingSessionMisuse(any(UpdateHearingForListing.class));
        verify(courtScheduleEnrichmentService).enrichCrownCourtScheduleFirst(singleDay, envelope);
    }

    @Test
    public void shouldCheckACrownHearingOfABatchAfterTheSessionHasDecidedItsWeekCommencingFields() {
        final UpdateHearingForListing withStaleWeek = UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(crownUpdateWithSession(25))
                .withWeekCommencingStartDate(LocalDate.of(2026, 11, 30))
                .build();
        final ArgumentCaptor<UpdateHearingForListing> checked = ArgumentCaptor.forClass(UpdateHearingForListing.class);

        orchestrator.rejectWeekCommencingSessionMisuse(withStaleWeek);

        verify(courtScheduleEnrichmentService).rejectWeekCommencingSessionMisuse(checked.capture());
        assertThat(checked.getValue().getWeekCommencingStartDate(), is(nullValue()));
        assertThat(checked.getValue().getNonDefaultDays().size(), is(1));
    }

    @Test
    public void shouldNotCheckAMagistratesHearingOfABatchForWeekCommencingSessions() {
        final UpdateHearingForListing magistrates = UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(crownUpdateWithSession(25))
                .withJurisdictionType(JurisdictionType.MAGISTRATES)
                .build();

        orchestrator.rejectWeekCommencingSessionMisuse(magistrates);

        verify(courtScheduleEnrichmentService, never()).rejectWeekCommencingSessionMisuse(any(UpdateHearingForListing.class));
    }

    private static UpdateHearingForListing crownUpdateWithSession(final int duration) {
        return UpdateHearingForListing.updateHearingForListing()
                .withHearingId(UUID.randomUUID())
                .withJurisdictionType(JurisdictionType.CROWN)
                .withStartDate(LocalDate.of(2026, 12, 7))
                .withEndDate(LocalDate.of(2026, 12, 7))
                .withNonDefaultDays(Collections.singletonList(NonDefaultDay.nonDefaultDay()
                        .withCourtScheduleId(UUID.randomUUID().toString())
                        .withStartTime(ZonedDateTime.parse("2026-12-07T10:00:00Z"))
                        .withDuration(duration)
                        .withVirtual(true)
                        .build()))
                .build();
    }
}
