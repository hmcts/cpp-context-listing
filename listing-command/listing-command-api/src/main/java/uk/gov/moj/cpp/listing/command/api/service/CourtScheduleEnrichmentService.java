package uk.gov.moj.cpp.listing.command.api.service;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static java.util.UUID.fromString;
import static uk.gov.justice.services.messaging.JsonObjects.createArrayBuilder;
import static uk.gov.justice.services.messaging.JsonObjects.createObjectBuilder;
import static org.apache.commons.collections.CollectionUtils.isEmpty;
import static org.apache.commons.collections.CollectionUtils.isNotEmpty;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static uk.gov.justice.services.messaging.JsonObjects.createArrayBuilder;
import static uk.gov.justice.services.messaging.JsonObjects.createObjectBuilder;
import static uk.gov.moj.cpp.listing.command.api.service.HearingDaysEnrichmentService.log;

import uk.gov.justice.core.courts.CourtCentre;
import uk.gov.moj.cpp.listing.domain.JudicialRole;
import uk.gov.justice.core.courts.JurisdictionType;
import uk.gov.justice.core.courts.RotaSlot;
import uk.gov.justice.listing.commands.HearingDay;
import uk.gov.justice.listing.commands.HearingListingNeeds;
import uk.gov.justice.listing.commands.NonDefaultDay;
import uk.gov.justice.listing.commands.UpdateHearingForListing;
import uk.gov.justice.listing.courts.SelectedCourtCentre;
import uk.gov.justice.services.common.converter.JsonObjectToObjectConverter;
import uk.gov.justice.services.common.converter.ObjectToJsonObjectConverter;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.moj.cpp.listing.command.api.courtcentre.CourtCentreFactory;
import uk.gov.moj.cpp.listing.command.api.util.SlotsToJsonStringConverter;
import uk.gov.moj.cpp.listing.common.crownfallback.CrownFallbackInvalidRequestException;
import uk.gov.moj.cpp.listing.common.crownfallback.CrownFallbackNoSessionException;
import uk.gov.moj.cpp.listing.common.crownfallback.CrownFallbackResult;
import uk.gov.moj.cpp.listing.common.crownfallback.CrownFallbackSource;
import uk.gov.moj.cpp.listing.common.crownfallback.CrownMultiDayExtensionException;
import uk.gov.moj.cpp.listing.common.service.CourtSchedulerServiceAdapter;
import uk.gov.moj.cpp.listing.common.service.HearingSlotsService;
import uk.gov.moj.cpp.listing.domain.CourtSchedule;
import uk.gov.moj.cpp.listing.domain.HearingSlotSearchResponse;
import uk.gov.moj.cpp.listing.domain.JudicialRole;
import uk.gov.moj.cpp.listing.domain.JudicialRoleType;
import uk.gov.moj.cpp.listing.domain.ListUpdateHearing;
import uk.gov.moj.cpp.listing.domain.utils.DateAndTimeUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.json.JsonArray;
import javax.json.JsonObject;
import javax.json.JsonObjectBuilder;
import javax.json.JsonValue;
import javax.ws.rs.core.Response;

import org.apache.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ApplicationScoped
@SuppressWarnings("java:S3776")
public class CourtScheduleEnrichmentService implements EnrichmentService {
    private static final String HEARING_SLOTS = "hearingSlots";
    // Body key for the list.hearings-in-sessions request (hearingSlots[].courtScheduleIds).
    private static final String COURT_SCHEDULE_IDS = "courtScheduleIds";
    private static final String BOOKING_REFERENCES_WITH_COURT_SCHEDULE_IDS = "bookingReferencesWithCourtScheduleIds";
    // Optional body key for the list.hearings-in-sessions request (hearingSlots[].bookingId) — the
    // bookingId courtscheduler minted at slot-pick time, sent so it can release the matching hold
    // once the hearing is confirmed on the list.
    private static final String BOOKING_ID = "bookingId";
    // Query-param name for the GET /sessions search-by-id call (distinct from the body key above).
    private static final String IDS_PARAM = "ids";
    private static final String JUDICIARIES = "judiciaries";
    private static final String COURT_SCHEDULE_ID = "courtScheduleId";
    private static final String IS_DRAFT = "isDraft";
    private static final String COURT_SCHEDULES = "courtSchedules";
    private static final String SESSION_START_TIME = "sessionStartTime";
    private static final String CROWN_JURISDICTION = "CROWN";
    private static final String HEARING_DAYS = "hearingDays";
    // Query-param names of the hearing-slots search (GET /hearingSlots).
    private static final String OU_CODE = "ouCode";
    private static final String SESSION_START_DATE = "sessionStartDate";
    private static final String SESSION_END_DATE = "sessionEndDate";
    private static final String JURISDICTION = "jurisdiction";
    private static final String COURT_SESSION = "courtSession";
    private static final String PANEL = "panel";
    private static final String PAGE_SIZE = "pageSize";
    private static final String PAGE_NUMBER = "pageNumber";
    @Inject
    private CourtSchedulerService courtSchedulerService;
    @Inject
    private ObjectToJsonObjectConverter objectToJsonObjectConverter;
    @Inject
    private JsonObjectToObjectConverter jsonObjectConverter;

    private static final Logger LOGGER = LoggerFactory.getLogger(CourtScheduleEnrichmentService.class);

    /** Upper bound on the business days a multi-day booking ask may span (one business year). */
    private static final int MAX_BLOCK_BUSINESS_DAYS = 260;

    private static final String NO_AVAILABILITY = "NO_AVAILABILITY";

    public static final String HEARING_DATE = "hearingDate";
    public static final String HEARING_SESSION_DATE_CUT_OFF = "hearingSessionDateSearchCutOff";
    public static final String HEARING_START_TIME = "hearingStartTime";
    public static final String DURATION_MINUTES = "durationInMinutes";
    public static final String IS_POLICE = "isPolice";
    public static final String HEARING_ID = "hearingId";
    public static final String COURT_ROOM_ID = "courtRoomId";
    public static final String COURT_CENTRE_ID = "courtCentreId";
    @Inject
    CourtCentreFactory courtCentreFactory;
    @Inject
    private HearingSlotsService hearingSlotsService;
    @Inject
    private SlotsToJsonStringConverter slotsToJsonStringConverter;
    @Inject
    private CourtSchedulerServiceAdapter courtSchedulerServiceAdapter;
    @Inject
    private HearingLookupService hearingLookupService;

    public HearingListingNeeds enrichWithCourtSchedules(final HearingListingNeeds hearingEnrichedWithDurations, final JsonEnvelope envelope) {
        return checkAndUpdateListingCourtScheduler(hearingEnrichedWithDurations, envelope);
    }

    public UpdateHearingForListing enrichWithCourtSchedules(final UpdateHearingForListing updateHearingForListing, final JsonEnvelope envelope) {
        if (JurisdictionType.CROWN.equals(updateHearingForListing.getJurisdictionType())) {
            return enrichCrownUpdateHearing(updateHearingForListing, envelope);
        }
        //HearingDays courtscheduleId provided in payload, we can list them directly
        List<HearingDay> hearingDaysWithCourScheduleId = new ArrayList<>();

        final boolean isMultiDay = updateHearingForListing.getHearingDays().size() > 1;
        updateHearingForListing.getHearingDays().forEach(hearingDay -> {
            if (isNull(hearingDay.getCourtScheduleId())) {
                HearingSlotSearchResponse hearingSlotSearchResponse = getFirstAvailableSlot(updateHearingForListing, hearingDay, envelope, isMultiDay);
                hearingDaysWithCourScheduleId.add(populateHearingDaysByHearingSlotSearch(hearingDay, hearingSlotSearchResponse));
                // No need to collect judiciaries from search - they will be included in the list response
            } else {
                hearingDaysWithCourScheduleId.add(hearingDay);
            }
        });
        final JsonArray courtScheduleIds = slotsToJsonStringConverter.convertHearingDaysToCourtScheduleIdsJson(hearingDaysWithCourScheduleId);
        // UpdateHearingForListing carries no bookingReference field, so the update path sends no
        // bookingId and courtscheduler has no hold to release here.
        final JsonObject updateSlotsPayload = getUpdateSlotsPayload(updateHearingForListing.getHearingId(), courtScheduleIds, null);
        final Response response = hearingSlotsService.listHearingInCourtSessions(updateSlotsPayload);
        final List<HearingDay> enrichedHearingDays = combineSearchAndBookResponseAndListResponse(response, hearingDaysWithCourScheduleId);
        
        // Extract judiciary information from list response (this includes all judiciaries for all court schedule IDs)
        final List<JudicialRole> enrichedJudiciaries = populateJudiciaryInfoFromSlots(response);

        UpdateHearingForListing.Builder hearingBuilder = UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(updateHearingForListing)
                .withHearingDays(enrichedHearingDays);
        
        // Apply conditional judiciary logic: use existing if present, otherwise use response judiciary
        if (isNotEmpty(updateHearingForListing.getJudiciary())) {
            // Keep existing judiciary information
            hearingBuilder.withJudiciary(updateHearingForListing.getJudiciary());
        } else if (isNotEmpty(enrichedJudiciaries)) {
            // Use judiciary from list response, converting from domain to core model
            hearingBuilder.withJudiciary(convertJudicialRoleDomainToCore(enrichedJudiciaries))
                    .withIsJudiciaryFromCourtSchedule(true);
        }
        // If neither exists, don't call withJudiciary at all (no blank lists)
        
        return hearingBuilder.build();
    }

    /**
     * CROWN-first enrichment: determines case and calls appropriate court scheduler endpoint.
     * Called BEFORE HearingDays and Duration enrichment for CROWN hearings.
     *
     * Case 1: No courtScheduleId anywhere -> return unchanged
     * Case 2: Has courtScheduleId + aggregated duration > 360 -> multiDaySearchAndBook
     * Case 3: Has courtScheduleId + aggregated duration <= 360 -> listHearingInCourtSessions
     */
    public HearingListingNeeds enrichCrownCourtScheduleFirst(final HearingListingNeeds hearing) {
        return enrichCrownCourtScheduleFirst(hearing, CrownFallbackSource.LIST_COURT_HEARING);
    }

    public HearingListingNeeds enrichCrownCourtScheduleFirst(final HearingListingNeeds hearing,
                                                             final CrownFallbackSource fallbackSource) {
        LOGGER.info("[CROWN-ENRICH][CourtSchedule-First] Starting for hearingId: {} (fallbackSource={})",
                hearing.getId(), fallbackSource);

        final boolean hasCourtScheduleIdOnHearingDays = anyHearingDayHasCourtScheduleId(hearing);
        final boolean hasCourtScheduleIdOnBookedSlots = hasBookedSlotsWithCourtScheduleId(hearing);
        final boolean hasCourtScheduleId = hasCourtScheduleIdOnHearingDays || hasCourtScheduleIdOnBookedSlots;

        if (!hasCourtScheduleId) {
            return applyCrownFallback(hearing, fallbackSource);
        }

        // NOTE: we intentionally do NOT skip when courtScheduleId is on bookedSlots only.
        // Multi-day resolution anchors off bookedSlots[0].courtScheduleId; single-day
        // resolution prefers hearingDays but falls through to bookedSlots where present.

        final int aggregatedDuration = calculateAggregatedDuration(hearing);
        final boolean isMultiDay = aggregatedDuration > HearingDurationEnrichmentService.MINUTES_IN_DAY;

        LOGGER.info("[CROWN-ENRICH][CourtSchedule-First] hearingId: {}, aggregatedDuration={}, isMultiDay={} (threshold={})",
                hearing.getId(), aggregatedDuration, isMultiDay, HearingDurationEnrichmentService.MINUTES_IN_DAY);

        EnrichmentResult enrichmentResult;
        if (isMultiDay) {
            LOGGER.info("[CROWN-ENRICH][CourtSchedule-First] Case 2: Multi-day -> multiDaySearchAndBook for hearingId: {}", hearing.getId());
            enrichmentResult = handleCrownMultiDayEnrichment(hearing, aggregatedDuration);
        } else {
            LOGGER.info("[CROWN-ENRICH][CourtSchedule-First] Case 3: Single-day -> listHearingInCourtSessions for hearingId: {}", hearing.getId());
            enrichmentResult = handleCrownSingleDayEnrichment(hearing);
        }

        final List<HearingDay> enrichedHearingDays = enrichmentResult.getHearingDays();
        final List<JudicialRole> enrichedJudiciaries = enrichmentResult.getJudiciaries();

        LOGGER.info("[CROWN-ENRICH][CourtSchedule-First] Result: enrichedHearingDays={}, judiciaries={} for hearingId: {}",
                enrichedHearingDays.size(), enrichedJudiciaries.size(), hearing.getId());

        HearingListingNeeds.Builder hearingBuilder = HearingListingNeeds.hearingListingNeeds()
                .withValuesFrom(hearing)
                .withHearingDays(enrichedHearingDays);

        if (isNotEmpty(enrichedJudiciaries)) {
            hearingBuilder.withJudiciary(convertJudicialRoleDomainToCore(enrichedJudiciaries));
        }

        // Adjust court centre if scheduler returned a different room (only for non-draft sessions)
        if (isNotEmpty(enrichedHearingDays) && nonNull(hearing.getCourtCentre()) && nonNull(enrichedHearingDays.get(0).getCourtRoomId())) {
            final CourtCentre adjustedCourtCentre = CourtCentre.courtCentre()
                    .withValuesFrom(hearing.getCourtCentre())
                    .withRoomId(enrichedHearingDays.get(0).getCourtRoomId())
                    .build();
            hearingBuilder.withCourtCentre(adjustedCourtCentre);
        }

        return hearingBuilder.build();
    }

    /**
     * CROWN-first enrichment for update path.
     * Called BEFORE HearingDays and Duration enrichment for CROWN update hearings.
     */
    public UpdateHearingForListing enrichCrownCourtScheduleFirst(final UpdateHearingForListing hearing) {
        return enrichCrownCourtScheduleFirst(hearing, CrownFallbackSource.UPDATE_HEARING_FOR_LISTING);
    }

    public UpdateHearingForListing enrichCrownCourtScheduleFirst(final UpdateHearingForListing hearing,
                                                                 final CrownFallbackSource fallbackSource) {
        LOGGER.info("[CROWN-ENRICH][CourtSchedule-First] Update path starting for hearingId: {} (fallbackSource={})",
                hearing.getHearingId(), fallbackSource);

        final boolean hasCourtScheduleIdOnHearingDays = !isEmpty(hearing.getHearingDays())
                && hearing.getHearingDays().stream().anyMatch(d -> nonNull(d.getCourtScheduleId()));
        final boolean hasCourtScheduleIdOnNonDefaultDays = !isEmpty(hearing.getNonDefaultDays())
                && hearing.getNonDefaultDays().stream().anyMatch(d -> nonNull(d.getCourtScheduleId()));
        final boolean hasCourtScheduleId = hasCourtScheduleIdOnHearingDays || hasCourtScheduleIdOnNonDefaultDays;

        if (!hasCourtScheduleId) {
            return applyCrownFallback(hearing, fallbackSource);
        }

        final int aggregatedDuration = calculateAggregatedDuration(hearing);
        LOGGER.info("[CROWN-ENRICH][CourtSchedule-First] Update hearingId: {}, aggregatedDuration={}, isMultiDay={}",
                hearing.getHearingId(), aggregatedDuration, aggregatedDuration > HearingDurationEnrichmentService.MINUTES_IN_DAY);

        // Delegate to existing enrichCrownUpdateHearing which already handles multi-day vs single-day
        return enrichCrownUpdateHearing(hearing);
    }

    private UpdateHearingForListing enrichCrownUpdateHearing(final UpdateHearingForListing rawHearing) {
        return enrichCrownUpdateHearing(rawHearing, null);
    }

    /**
     * @param envelope the command envelope, used only to look the court centre's ouCode up in
     *                 reference data when the payload carries none; null on the routes that never
     *                 reach the no-courtScheduleId booking.
     */
    private UpdateHearingForListing enrichCrownUpdateHearing(final UpdateHearingForListing rawHearing, final JsonEnvelope envelope) {
        LOGGER.info("CROWN update enrichment for hearingId: {}", rawHearing.getHearingId());

        final UpdateHearingForListing withSeededHearingDays = seedHearingDaysFromNonDefaultDaysIfEmpty(rawHearing);
        final UpdateHearingForListing hearing = mergeCourtScheduleIdsFromNonDefaultDays(withSeededHearingDays);

        final boolean anyHearingDayHasCourtScheduleId = !isEmpty(hearing.getHearingDays())
                && hearing.getHearingDays().stream().anyMatch(d -> nonNull(d.getCourtScheduleId()));

        // The single virtual=true nonDefaultDay (validated upstream by CrownNonDefaultDaysValidator)
        // carries the block TOTAL duration; genuine nonDefaultDays describe dates already inside that
        // window, so summing every day would double-count and over-book the block.
        final Optional<NonDefaultDay> virtualAnchor = virtualAnchorNonDefaultDay(hearing);
        final int totalDuration = virtualAnchor.map(NonDefaultDay::getDuration)
                .orElseGet(() -> sumHearingDayMinutes(hearing.getHearingDays()));
        // WeekCommencing payloads never reach the courtscheduler booking calls — they model a weekly
        // window, not discrete days (the orchestrator routes them separately; this guard keeps the
        // invariant for direct callers too).
        // SPRDT-1446: only an allocated hearing collapsed onto one day (SPRDT-1220) is clamped. Court
        // Calendar unallocation also sends endDate == startDate, but with no courtroom and the block's
        // full duration: courtscheduler needs that duration to move every booked day onto draft
        // sessions — clamped to one court day it takes its single-day idempotent path and moves nothing.
        final int blockDuration = carriesCourtRoom(hearing)
                ? clampToRequestedWindow(totalDuration, hearing.getStartDate(), hearing.getEndDate())
                : totalDuration;

        final boolean isMultiDay = totalDuration > HearingDurationEnrichmentService.MINUTES_IN_DAY
                && isNull(hearing.getWeekCommencingStartDate());

        // SPRDT-1273: a BLOCK-shaped multi-day update no longer needs a courtScheduleId anchor —
        // crown.search.and.book decides fresh-book / extend / shrink / move from the hearing's own
        // allocation state. Block-shaped means a virtual block descriptor or a single day entry
        // spanning more than one court day (the isCrownRawMultiDayBooking shape). N per-day entries
        // each ≤ MINUTES_IN_DAY (the legacy per-day room-change shape) are NOT a block — their sum
        // exceeding a day must not push them into the block search, which would draft-mark and
        // unallocate the hearing when no block can be found.
        final boolean blockShaped = virtualAnchor.isPresent()
                || (!isEmpty(hearing.getHearingDays()) && hearing.getHearingDays().stream()
                        .anyMatch(d -> d.getDurationMinutes() != null
                                && d.getDurationMinutes() > HearingDurationEnrichmentService.MINUTES_IN_DAY));
        if (!anyHearingDayHasCourtScheduleId && !(isMultiDay && blockShaped)) {
            if (isCandidateForAllocation(hearing)) {
                LOGGER.info("CROWN update: no courtScheduleIds but allocation candidate for hearingId {}. Searching and booking.", hearing.getHearingId());
                return handleCrownUpdateSearchAndBook(hearing, envelope);
            }
            LOGGER.info("CROWN update: no courtScheduleIds on hearingDays for hearingId {}. Skipping court schedule enrichment.", hearing.getHearingId());
            return hearing;
        }

        EnrichmentResult enrichmentResult;
        if (isMultiDay) {
            final HearingDay firstDay = hearing.getHearingDays().stream()
                    .filter(d -> nonNull(d.getCourtScheduleId()))
                    .findFirst().orElse(null);

            // The anchor sent to courtscheduler is the virtual nonDefaultDay's courtScheduleId/date
            // (its date == startDate, validated upstream); only payloads without a virtual day fall
            // back to the first courtScheduleId-carrying hearingDay.
            // The anchor is optional (SPRDT-1273): a no-anchor request lets courtscheduler search
            // the centre for a fresh block, or resize/move against the hearing's existing allocation.
            final String anchorCourtScheduleId = virtualAnchor
                    .map(NonDefaultDay::getCourtScheduleId)
                    .filter(id -> !isBlank(id))
                    .orElseGet(() -> firstDay != null && nonNull(firstDay.getCourtScheduleId())
                            ? firstDay.getCourtScheduleId().toString() : null);
            final LocalDate anchorDate = virtualAnchor
                    .map(nd -> nonNull(nd.getStartTime()) ? nd.getStartTime().toLocalDate() : null)
                    .orElseGet(() -> {
                        if (firstDay != null && nonNull(firstDay.getHearingDate())) {
                            return firstDay.getHearingDate();
                        }
                        if (!isEmpty(hearing.getHearingDays()) && nonNull(hearing.getHearingDays().get(0).getHearingDate())) {
                            return hearing.getHearingDays().get(0).getHearingDate();
                        }
                        return hearing.getStartDate();
                    });

            // courtCentreId falls back to the hearing's own selected court centre, never to a
            // court-schedule id (mirrors the fallback in handleCrownMultiDayEnrichment).
            final String fallbackCourtCentreId = hearing.getSelectedCourtCentre() != null && hearing.getSelectedCourtCentre().getId() != null
                    ? hearing.getSelectedCourtCentre().getId().toString()
                    : "";
            final String courtCentreId = hearing.getCourtCentreId() != null
                    ? hearing.getCourtCentreId().toString()
                    : fallbackCourtCentreId;

            // The block courtscheduler books is laid out over consecutive business days sized from the
            // request's DURATION alone (crownDaysNeeded deliberately ignores endDate whenever a duration
            // is present), so when non-sitting days sit inside the requested window the ask must grow to
            // still reach endDate: a caller sending only its SITTING total (the reallocate screen) would
            // otherwise book ON the non-sitting date and stop short, silently losing the last day
            // (SPRDT-1267 rework). Dropping the booked non-sitting days from the RESULT is unchanged. The
            // main courtroom and the user's start time ride along so a same-start EXTEND books its tail
            // days into the submitted room at the submitted time (SPRDT-1273/1274).
            final int bookingMinutes = bookingWindowMinutes(
                    hearing.getStartDate(), hearing.getEndDate(), hearing.getNonSittingDays(), blockDuration);
            final String mainCourtRoomId = resolveCommandCourtRoomId(hearing);
            final String userStartTimeIso = virtualAnchor
                    .map(NonDefaultDay::getStartTime)
                    .filter(Objects::nonNull)
                    .map(DateAndTimeUtils::toIsoString)
                    .orElse(null);
            final List<CourtSchedule> bookedSessions = multiDaySearchAndBook(
                    anchorCourtScheduleId,
                    bookingMinutes,
                    hearing.getHearingId().toString(),
                    courtCentreId,
                    anchorDate != null ? anchorDate.toString() : LocalDate.now().toString(),
                    hearing.getEndDate() != null ? hearing.getEndDate().toString() : null,
                    mainCourtRoomId,
                    userStartTimeIso);

            if (isEmpty(bookedSessions)) {
                LOGGER.warn("CROWN multi-day update: no sessions found for hearingId {} — marking days draft so allocation stays closed.", hearing.getHearingId());
                return markDaysDraftWhenSessionsUnresolved(hearing);
            }

            // A session booked on a non-sitting date does not become a hearing day. Dropping it HERE
            // rather than downstream is what preserves the hearing's duration: the requested total is
            // then divided across the days the hearing actually sits on, instead of being divided across
            // every booked day and losing the dropped day's share. The booking itself stays on
            // courtscheduler — a non-sitting day never pays its slots back — which is why the listing
            // call below still sends its session (listSittingDaysKeepingNonSittingBookings).
            final List<LocalDate> nonSittingDays = isEmpty(hearing.getNonSittingDays())
                    ? Collections.<LocalDate>emptyList()
                    : hearing.getNonSittingDays();
            final List<CourtSchedule> sessions = sittingSessions(bookedSessions, nonSittingDays, hearing.getHearingId());

            final LocalDate requestedStartDate = hearing.getStartDate();
            final LocalDate bookedBlockStartDate = bookedSessions.stream()
                    .map(CourtSchedule::getSessionDate)
                    .filter(d -> nonNull(d))
                    .min(LocalDate::compareTo)
                    .orElse(null);
            if (nonNull(requestedStartDate) && nonNull(bookedBlockStartDate)
                    && !requestedStartDate.equals(bookedBlockStartDate)) {
                LOGGER.warn("CROWN multi-day update: booked block starts {} but the command requested {} for hearingId {} — courtscheduler did not honour the requested window; marking days draft so allocation stays closed.",
                        bookedBlockStartDate, requestedStartDate, hearing.getHearingId());
                return markDaysDraftWhenSessionsUnresolved(hearing);
            }

            final Map<LocalDate, Integer> perDayDurations = resolvePerDayDurations(
                    sessions, hearing.getNonDefaultDays(), blockDuration);
            final List<HearingDay> expandedDays = sessions.stream().map(session -> {
                    HearingDay.Builder dayBuilder = HearingDay.hearingDay()
                            .withCourtScheduleId(fromString(session.getCourtScheduleId()))
                            .withStartTime(nonNull(session.getHearingStartTime()) ? ZonedDateTime.parse(session.getHearingStartTime()) : null)
                            .withHearingDate(session.getSessionDate())
                            .withDurationMinutes(perDayDurations.get(session.getSessionDate()))
                            .withIsDraft(session.isDraft());
                    if (nonNull(session.getCourtHouseId())) {
                        dayBuilder.withCourtCentreId(fromString(session.getCourtHouseId()));
                    }
                    if (!session.isDraft() && nonNull(session.getCourtRoomId())) {
                        dayBuilder.withCourtRoomId(fromString(session.getCourtRoomId()));
                    }
                    return dayBuilder.build();
            }).toList();

            final boolean allNonDraft = sessions.stream().noneMatch(CourtSchedule::isDraft);
            if (!allNonDraft) {
                LOGGER.info("CROWN multi-day update: isDraft=true sessions for hearingId {}. Listing in court sessions for slot deduction, allocation decided by aggregate.", hearing.getHearingId());
            }

            // UpdateHearingForListing carries no bookingReference, so no bookingId is sent - see the
            // getUpdateSlotsPayload call site above.
            enrichmentResult = listSittingDaysKeepingNonSittingBookings(hearing.getHearingId(), expandedDays,
                    bookedSessions, sessions, perDayShare(bookingMinutes, bookedSessions.size()));
        } else {
            final List<String> courtScheduleIds = hearing.getHearingDays().stream()
                    .filter(d -> nonNull(d.getCourtScheduleId()))
                    .map(d -> d.getCourtScheduleId().toString())
                    .toList();

            final List<CourtSchedule> sessions = fetchCourtSchedulesByIds(courtScheduleIds);

            if (isEmpty(sessions)) {
                LOGGER.warn("CROWN single-day update: failed to fetch court schedules for hearingId {} — marking days draft so allocation stays closed.", hearing.getHearingId());
                return markDaysDraftWhenSessionsUnresolved(hearing);
            }

            final boolean allNonDraft = sessions.stream().noneMatch(CourtSchedule::isDraft);
            final List<HearingDay> sanityCheckedDays = sanityCheckAndEnrichCrown(hearing.getHearingDays(), sessions, hearing.getHearingId());

            if (!allNonDraft) {
                LOGGER.info("CROWN single-day update: isDraft=true sessions for hearingId {}. Listing in court sessions for slot deduction, allocation decided by aggregate.", hearing.getHearingId());
            }

            // UpdateHearingForListing carries no bookingReference, so no bookingId is sent - see the
            // getUpdateSlotsPayload call site above.
            enrichmentResult = listHearingSessionsAndExtractData(hearing.getHearingId(), sanityCheckedDays, null);
        }

        final List<HearingDay> enrichedHearingDays = applyGenuineNonDefaultDayStartTimes(
                enrichmentResult.getHearingDays(), hearing.getNonDefaultDays(), hearing.getHearingId());
        final List<JudicialRole> enrichedJudiciaries = enrichmentResult.getJudiciaries();

        UpdateHearingForListing.Builder hearingBuilder = UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(hearing)
                .withHearingDays(enrichedHearingDays);

        if (isNotEmpty(hearing.getJudiciary())) {
            hearingBuilder.withJudiciary(hearing.getJudiciary());
        } else if (isNotEmpty(enrichedJudiciaries)) {
            hearingBuilder.withJudiciary(convertJudicialRoleDomainToCore(enrichedJudiciaries));
        }

        deriveCommandLevelCourtRoomFromFinalSessions(hearing, enrichedHearingDays, hearingBuilder);

        return hearingBuilder.build();
    }

    /**
     * When the raw update-hearing-for-listing payload carries the authoritative courtScheduleId + duration
     * on nonDefaultDays only (hearingDays empty — frontend's multi-day shape), seed hearingDays from
     * nonDefaultDays so the downstream multi-day vs single-day decision and multiDaySearchAndBook call have
     * authoritative input. For multi-day the seeded hearingDay's {@code durationMinutes} carries the TOTAL
     * requested duration (e.g. 1080) — the sessions returned by courtscheduler then replace this seed.
     *
     * <p>WeekCommencing payloads are excluded: they model a weekly window rather than discrete days, and
     * seeding would cause {@code recalculateDurationSequenceAndEndDatesForHearingDays} to compute an
     * endDate from the seeded day and overwrite the weekCommencing window.
     */
    private UpdateHearingForListing seedHearingDaysFromNonDefaultDaysIfEmpty(final UpdateHearingForListing hearing) {
        if (nonNull(hearing.getWeekCommencingStartDate())) {
            return hearing;
        }
        if (!isEmpty(hearing.getHearingDays()) || isEmpty(hearing.getNonDefaultDays())) {
            return hearing;
        }

        final List<HearingDay> seeded = hearing.getNonDefaultDays().stream()
                .filter(nd -> nonNull(nd.getStartTime()))
                .map(nd -> {
                    HearingDay.Builder b = HearingDay.hearingDay()
                            .withHearingDate(nd.getStartTime().toLocalDate())
                            .withStartTime(nd.getStartTime())
                            .withDurationMinutes(nd.getDuration());
                    if (nonNull(nd.getCourtCentreId())) {
                        b.withCourtCentreId(fromString(nd.getCourtCentreId()));
                    }
                    if (nonNull(nd.getRoomId())) {
                        b.withCourtRoomId(fromString(nd.getRoomId()));
                    }
                    if (nonNull(nd.getCourtScheduleId()) && !isBlank(nd.getCourtScheduleId())) {
                        b.withCourtScheduleId(fromString(nd.getCourtScheduleId()));
                    }
                    return b.build();
                })
                .toList();

        if (seeded.isEmpty()) {
            return hearing;
        }

        LOGGER.info("CROWN update: seeded {} hearingDay(s) from nonDefaultDays for hearingId {}",
                seeded.size(), hearing.getHearingId());
        return UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(hearing)
                .withHearingDays(seeded)
                .build();
    }

    /**
     * Promote any courtScheduleId supplied on nonDefaultDays onto the matching hearingDay (by date),
     * always overwriting the existing hearingDay.courtScheduleId when nonDefaultDays provides a
     * different (authoritative) value. This handles the CROWN reschedule case where the aggregate's
     * hearingDays already carry the OLD (draft) courtScheduleId from the pre-reschedule session, but
     * nonDefaultDays carries the NEW (non-draft) courtScheduleId returned by courtscheduler after the
     * reschedule. Without overwriting, the stale draft id is fetched downstream, isDraft=true is
     * propagated, and {@code Hearing.canAllocateForCrown()} is incorrectly closed.
     *
     * <p>When nonDefaultDays supplies no courtScheduleId for a given date, the existing hearingDay
     * value is preserved unchanged (no regression for non-reschedule flows).
     */
    private UpdateHearingForListing mergeCourtScheduleIdsFromNonDefaultDays(final UpdateHearingForListing hearing) {
        if (isEmpty(hearing.getNonDefaultDays()) || isEmpty(hearing.getHearingDays())) {
            return hearing;
        }

        final Map<LocalDate, UUID> courtScheduleIdByDate = hearing.getNonDefaultDays().stream()
                .filter(nd -> nonNull(nd.getCourtScheduleId()) && !isBlank(nd.getCourtScheduleId()))
                .filter(nd -> nonNull(nd.getStartTime()))
                .collect(Collectors.toMap(
                        nd -> nd.getStartTime().toLocalDate(),
                        nd -> fromString(nd.getCourtScheduleId()),
                        (first, second) -> first));

        if (courtScheduleIdByDate.isEmpty()) {
            return hearing;
        }

        final List<HearingDay> merged = hearing.getHearingDays().stream()
                .map(day -> {
                    if (isNull(day.getHearingDate())) {
                        return day;
                    }
                    final UUID fromNonDefault = courtScheduleIdByDate.get(day.getHearingDate());
                    if (fromNonDefault == null) {
                        return day;
                    }
                    if (fromNonDefault.equals(day.getCourtScheduleId())) {
                        return day;
                    }
                    LOGGER.info("CROWN update: promoting courtScheduleId {} from nonDefaultDays onto hearingDay for date {} (was: {}, hearingId {})",
                            fromNonDefault, day.getHearingDate(), day.getCourtScheduleId(), hearing.getHearingId());
                    return HearingDay.hearingDay().withValuesFrom(day).withCourtScheduleId(fromNonDefault).build();
                })
                .toList();

        return UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(hearing)
                .withHearingDays(merged)
                .build();
    }

    /**
     * The courtroom the command itself asks for — the hearing's MAIN room. Preferred source is the
     * top-level courtRoomId; the court-calendar UI also mirrors it on selectedCourtCentre.
     */
    private static String resolveCommandCourtRoomId(final UpdateHearingForListing hearing) {
        if (nonNull(hearing.getCourtRoomId())) {
            return hearing.getCourtRoomId().toString();
        }
        if (nonNull(hearing.getSelectedCourtCentre()) && nonNull(hearing.getSelectedCourtCentre().getCourtRoomId())) {
            return hearing.getSelectedCourtCentre().getCourtRoomId().toString();
        }
        return null;
    }

    /**
     * True when any part of the command names a courtroom. A Court Calendar unallocation names none:
     * the hearing, its selected court centre, its days and its nonDefaultDays are all room-less.
     */
    private static boolean carriesCourtRoom(final UpdateHearingForListing hearing) {
        if (nonNull(resolveCommandCourtRoomId(hearing))) {
            return true;
        }
        if (!isEmpty(hearing.getHearingDays())
                && hearing.getHearingDays().stream().anyMatch(d -> nonNull(d.getCourtRoomId()))) {
            return true;
        }
        return !isEmpty(hearing.getNonDefaultDays())
                && hearing.getNonDefaultDays().stream()
                .anyMatch(nd -> !isBlank(nd.getRoomId()) || nonNull(nd.getCourtRoomId()));
    }

    /**
     * Per-day durations for the booked block: a date named by a genuine (non-virtual) nonDefaultDay
     * keeps ITS duration; every other day takes at most one court day (MINUTES_IN_DAY) from what is
     * left of the requested total, in date order. The block total only sizes the BOOKING — it is not
     * preserved onto the hearing days, so a day dropped for a non-sitting date takes its minutes
     * with it instead of inflating the surviving days past a court day (a 1800-minute block whose
     * fifth day is non-sitting yields four 360-minute days, not three 480s; supersedes the
     * SPRDT-1267 even redistribution). A sub-day remainder lands on the last plain day; a day left
     * with no budget still gets a full court day as the fail-safe — never a zero-minute hearing day.
     */
    private static Map<LocalDate, Integer> resolvePerDayDurations(final List<CourtSchedule> sessions,
                                                                  final List<NonDefaultDay> nonDefaultDays,
                                                                  final int totalDuration) {
        final Map<LocalDate, Integer> genuineByDate = isEmpty(nonDefaultDays)
                ? Map.of()
                : nonDefaultDays.stream()
                        .filter(nd -> !Boolean.TRUE.equals(nd.getVirtual()))
                        .filter(nd -> nonNull(nd.getStartTime()) && nonNull(nd.getDuration()))
                        // A genuine per-day duration can never exceed one court day. Legacy callers
                        // send the block descriptor (TOTAL duration on one nonDefaultDay) WITHOUT the
                        // virtual flag — treating that total as day 1's duration would re-stamp the
                        // whole block's minutes onto a single session (mirror of isBlockDescriptor).
                        .filter(nd -> nd.getDuration() <= HearingDurationEnrichmentService.MINUTES_IN_DAY)
                        .collect(Collectors.toMap(nd -> nd.getStartTime().toLocalDate(), NonDefaultDay::getDuration, (a, b) -> a));

        final Map<LocalDate, Integer> result = new HashMap<>();
        int remaining = totalDuration;
        for (final CourtSchedule session : sessions) {
            final Integer override = genuineByDate.get(session.getSessionDate());
            if (override != null) {
                result.put(session.getSessionDate(), override);
                remaining -= override;
            }
        }
        final List<CourtSchedule> plainDays = sessions.stream()
                .filter(session -> !genuineByDate.containsKey(session.getSessionDate()))
                .sorted(Comparator.comparing(CourtSchedule::getSessionDate,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        for (final CourtSchedule session : plainDays) {
            final int capped = Math.min(HearingDurationEnrichmentService.MINUTES_IN_DAY, remaining);
            final int share = capped > 0 ? capped : HearingDurationEnrichmentService.MINUTES_IN_DAY;
            result.put(session.getSessionDate(), share);
            remaining -= share;
        }
        return result;
    }

    /**
     * Minutes the BOOKING must cover so the block still reaches the requested window's endDate when
     * non-sitting days sit inside it. The two frontend screens describe the same block in different
     * dialects: the edit screen's virtual descriptor carries the window total (non-sitting days
     * included), the reallocate screen's carries only the SITTING total — and courtscheduler sizes
     * the block from the duration alone, so a sitting-total ask books ON the non-sitting date and
     * stops short of endDate, silently losing the last day (SPRDT-1267 rework).
     *
     * <p>Each non-sitting BUSINESS day inside the window costs the block one booked day, so the ask
     * grows by exactly one court day per such date — but never beyond the window's own business-day
     * total, which is what keeps the window-total dialect unchanged (its descriptor already paid for
     * the non-sitting days; adding again would over-book) and never below the caller's total. With
     * no non-sitting day in the window the ask stays duration-derived whatever the endDate says:
     * courtscheduler, not a startDate→endDate expansion, is the authority on session count, and a
     * deliberately wide window must not buy itself a bigger block. All counts are plain arithmetic
     * over the dates — no walk — and the window is capped at {@code MAX_BLOCK_BUSINESS_DAYS}.</p>
     */
    private static int clampToRequestedWindow(final int totalDuration, final LocalDate startDate, final LocalDate endDate) {
        if (isNull(startDate) || isNull(endDate) || !endDate.equals(startDate)) {
            return totalDuration;
        }
        return Math.min(totalDuration, HearingDurationEnrichmentService.MINUTES_IN_DAY);
    }

    private static int bookingWindowMinutes(final LocalDate startDate, final LocalDate endDate,
                                            final List<LocalDate> nonSittingDays, final int totalDuration) {
        if (isNull(startDate) || isNull(endDate) || !endDate.isAfter(startDate) || isEmpty(nonSittingDays)) {
            return totalDuration;
        }
        final long nonSittingBusinessDaysInWindow = nonSittingDays.stream()
                .filter(Objects::nonNull)
                .distinct()
                .filter(day -> !day.isBefore(startDate) && !day.isAfter(endDate))
                .filter(day -> day.getDayOfWeek().getValue() <= 5)
                .count();
        if (nonSittingBusinessDaysInWindow == 0) {
            return totalDuration;
        }
        final int windowBusinessDays = Math.min(businessDaysInclusive(startDate, endDate), MAX_BLOCK_BUSINESS_DAYS);
        final long inflated = totalDuration
                + nonSittingBusinessDaysInWindow * HearingDurationEnrichmentService.MINUTES_IN_DAY;
        final long windowCap = (long) windowBusinessDays * HearingDurationEnrichmentService.MINUTES_IN_DAY;
        return (int) Math.max(totalDuration, Math.min(inflated, windowCap));
    }

    /**
     * Business (Mon–Fri) days from start to end inclusive, counted arithmetically: full weeks
     * contribute five days each, the remainder is walked day-of-week-wise (at most six steps).
     * Weekends are excluded exactly as courtscheduler's consecutive-business-day walk excludes them;
     * non-sitting days are NOT excluded — the booking deliberately covers them (they are dropped
     * from the hearing afterwards and never pay their slots back).
     */
    private static int businessDaysInclusive(final LocalDate start, final LocalDate end) {
        final long totalDays = ChronoUnit.DAYS.between(start, end) + 1;
        long businessDays = (totalDays / 7) * 5;
        final int remainder = (int) (totalDays % 7);
        final int startDow = start.getDayOfWeek().getValue();
        for (int i = 0; i < remainder; i++) {
            if (((startDow - 1 + i) % 7) + 1 <= 5) {
                businessDays++;
            }
        }
        return (int) Math.min(businessDays, Integer.MAX_VALUE);
    }

    /**
     * The single block-descriptor virtual nonDefaultDay (virtual=true AND duration &gt; one court
     * day) is the frontend's block descriptor for a CROWN update: it carries the anchor
     * courtScheduleId and the TOTAL block duration. Uniqueness and its date == startDate are
     * enforced upstream by {@code CrownNonDefaultDaysValidator}. Per-day virtual proxies
     * (duration ≤ MINUTES_IN_DAY, e.g. the court-room-change flow) deliberately do NOT qualify —
     * their durations must keep summing like any other day.
     */
    private static Optional<NonDefaultDay> virtualAnchorNonDefaultDay(final UpdateHearingForListing hearing) {
        if (isEmpty(hearing.getNonDefaultDays())) {
            return Optional.empty();
        }
        return hearing.getNonDefaultDays().stream()
                .filter(CrownNonDefaultDaysValidator::isBlockDescriptor)
                .findFirst();
    }

    private static int sumHearingDayMinutes(final List<HearingDay> hearingDays) {
        if (isEmpty(hearingDays)) {
            return 0;
        }
        return hearingDays.stream()
                .mapToInt(d -> d.getDurationMinutes() != null ? d.getDurationMinutes() : 0)
                .sum();
    }

    /**
     * The booked sessions the hearing actually sits on. A session courtscheduler booked on a
     * non-sitting date is dropped from the hearing but deliberately left booked: non-sitting days do
     * not pay their slots back. Returns the full list when filtering would leave nothing, so a payload
     * whose every booked date is non-sitting degrades to the previous behaviour instead of dividing by
     * zero.
     */
    private static List<CourtSchedule> sittingSessions(final List<CourtSchedule> bookedSessions,
                                                       final List<LocalDate> nonSittingDays,
                                                       final UUID hearingId) {
        if (isEmpty(nonSittingDays)) {
            return bookedSessions;
        }
        final List<CourtSchedule> sitting = bookedSessions.stream()
                .filter(session -> isNull(session.getSessionDate())
                        || !nonSittingDays.contains(session.getSessionDate()))
                .toList();
        if (isEmpty(sitting)) {
            LOGGER.warn("CROWN multi-day update: every booked session for hearingId {} falls on a non-sitting day — keeping the booked block as-is.", hearingId);
            return bookedSessions;
        }
        if (sitting.size() < bookedSessions.size()) {
            LOGGER.info("CROWN multi-day update: dropped {} session(s) booked on non-sitting days for hearingId {}; those slots stay booked on courtscheduler.",
                    bookedSessions.size() - sitting.size(), hearingId);
        }
        return sitting;
    }

    /**
     * A genuine (non-virtual) nonDefaultDay says "this date starts at a different time". The booked
     * sessions' own start times are applied by {@code combineSearchAndBookResponseAndListResponse},
     * so the override must run AFTER extraction: any enriched hearingDay whose date matches a genuine
     * nonDefaultDay takes that day's startTime (endTime follows from the day's duration).
     */
    private static List<HearingDay> applyGenuineNonDefaultDayStartTimes(final List<HearingDay> days,
                                                                        final List<NonDefaultDay> nonDefaultDays,
                                                                        final UUID hearingId) {
        if (isEmpty(days) || isEmpty(nonDefaultDays)) {
            return days;
        }
        final Map<LocalDate, ZonedDateTime> startTimeByDate = nonDefaultDays.stream()
                .filter(nd -> !Boolean.TRUE.equals(nd.getVirtual()))
                .filter(nd -> nonNull(nd.getStartTime()))
                .collect(Collectors.toMap(nd -> nd.getStartTime().toLocalDate(), NonDefaultDay::getStartTime, (first, second) -> first));
        if (startTimeByDate.isEmpty()) {
            return days;
        }
        return days.stream().map(day -> {
            final ZonedDateTime override = nonNull(day.getHearingDate()) ? startTimeByDate.get(day.getHearingDate()) : null;
            if (override == null || override.equals(day.getStartTime())) {
                return day;
            }
            LOGGER.info("CROWN update: applying non-default start time {} to hearingDay {} for hearingId {}",
                    override, day.getHearingDate(), hearingId);
            return HearingDay.hearingDay().withValuesFrom(day)
                    .withStartTime(override)
                    .withEndTime(nonNull(day.getDurationMinutes()) ? override.plusMinutes(day.getDurationMinutes()) : day.getEndTime())
                    .build();
        }).toList();
    }

    /**
     * Inverse of {@code HearingEnrichmentOrchestrator.stripRoomInfoIfAnyDraft} (ADR-005): a
     * schedule-only update carries a courtScheduleId but no courtroom anywhere on the command.
     * When every enriched hearingDay resolved to a FINAL (isDraft=false) session and those
     * sessions all sit in the SAME room, that room is promoted to the command level (and onto a
     * roomless selectedCourtCentre, which the handler prefers over the top-level field for
     * CROWN). Without this the handler resolves a null courtroom, calls removeCourtRoom, and
     * {@code Hearing.canAllocateForCrown()} never opens — the hearing silently stays unallocated
     * even though courtscheduler firmly booked the session.
     *
     * <p>Draft sessions can never satisfy the derivation: courtscheduler strips the room from
     * draft sessions on every query path, so a draft day is roomless here by construction — and
     * any explicitly-draft day fails the {@code allFinal} check anyway. Payload-supplied rooms
     * are never overridden.
     */
    private void deriveCommandLevelCourtRoomFromFinalSessions(final UpdateHearingForListing hearing,
                                                              final List<HearingDay> enrichedHearingDays,
                                                              final UpdateHearingForListing.Builder hearingBuilder) {
        if (commandCarriesCourtRoom(hearing) || isEmpty(enrichedHearingDays)) {
            return;
        }
        final boolean allFinalWithRoom = enrichedHearingDays.stream()
                .allMatch(d -> Boolean.FALSE.equals(d.getIsDraft()) && nonNull(d.getCourtRoomId()));
        if (!allFinalWithRoom) {
            return;
        }
        final Set<UUID> distinctRooms = enrichedHearingDays.stream()
                .map(HearingDay::getCourtRoomId)
                .collect(Collectors.toSet());
        if (distinctRooms.size() != 1) {
            LOGGER.info("CROWN update: not deriving command-level courtRoomId for hearingId {} — {} distinct rooms across final sessions",
                    hearing.getHearingId(), distinctRooms.size());
            return;
        }
        final UUID derivedCourtRoomId = distinctRooms.iterator().next();
        LOGGER.info("CROWN update: derived command-level courtRoomId {} from resolved final session(s) for hearingId {}",
                derivedCourtRoomId, hearing.getHearingId());
        hearingBuilder.withCourtRoomId(derivedCourtRoomId);

        final SelectedCourtCentre selectedCourtCentre = hearing.getSelectedCourtCentre();
        if (nonNull(selectedCourtCentre) && isNull(selectedCourtCentre.getCourtRoomId())) {
            hearingBuilder.withSelectedCourtCentre(SelectedCourtCentre.selectedCourtCentre()
                    .withValuesFrom(selectedCourtCentre)
                    .withCourtRoomId(derivedCourtRoomId)
                    .build());
        }
    }

    /**
     * Fail-safe for the CROWN update path when courtscheduler could not resolve or book the
     * requested sessions (empty search/fetch result): every hearingDay is marked draft so
     * {@code Hearing.canAllocateForCrown()} stays closed and the hearing cannot silently
     * allocate onto unverified sessions — previously the seeded days (carrying an unresolved
     * courtScheduleId and a payload room) sailed through and the read models diverged from
     * courtscheduler's bookings. courtScheduleIds are preserved for traceability;
     * {@code stripRoomInfoIfAnyDraft} (ADR-005) strips the day-level rooms downstream.
     */
    private UpdateHearingForListing markDaysDraftWhenSessionsUnresolved(final UpdateHearingForListing hearing) {
        if (isEmpty(hearing.getHearingDays())) {
            return hearing;
        }
        final List<HearingDay> guardedDays = hearing.getHearingDays().stream()
                .map(day -> HearingDay.hearingDay().withValuesFrom(day).withIsDraft(Boolean.TRUE).build())
                .toList();
        return UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(hearing)
                .withHearingDays(guardedDays)
                .build();
    }

    private static boolean commandCarriesCourtRoom(final UpdateHearingForListing hearing) {
        if (nonNull(hearing.getCourtRoomId())) {
            return true;
        }
        return nonNull(hearing.getSelectedCourtCentre()) && nonNull(hearing.getSelectedCourtCentre().getCourtRoomId());
    }

    /**
     * SPRDT-1539: a CROWN update that names a courtroom but carries no courtScheduleId books through
     * Crown search-and-book only. It used to post one MAGS search-and-book per hearing day; the MAGS
     * matcher accepts NCFL sessions only, so a Crown hearing was never booked and stayed unallocated.
     * <ul>
     *   <li>startDate on a Saturday or Sunday: 422 NO_AVAILABILITY naming that date — a Crown hearing
     *       does not start at a weekend, and the date is not moved to the next weekday.</li>
     *   <li>endDate after startDate and two or more weekdays in the window: ONE
     *       {@code crown.search.and.book} block over the window's weekdays. Weekend dates are skipped
     *       (never booked, no error); a non-sitting weekday is booked and then dropped from the
     *       hearing, as on every other Crown block route.
     *       <ul>
     *         <li>The hearing is an allocated CROWN block in the same centre and main courtroom and
     *             the update keeps its first day: a resize in place. No anchor is sent, so
     *             courtscheduler extends or shrinks the block it holds; untouched days keep their
     *             sessions and per-day courtrooms (rooms changed through
     *             change-court-room-for-multiday-hearing survive), and a new tail day with no
     *             session is courtscheduler's 422 NO_AVAILABILITY.</li>
     *         <li>Otherwise a fresh booking or a move into the main courtroom, anchored on its FINAL
     *             session on startDate. Every weekday that must sit needs a FINAL Crown AD session
     *             in the courtroom, checked before anything is booked — otherwise 422
     *             NO_AVAILABILITY naming the missing dates.</li>
     *       </ul></li>
     *   <li>endDate after startDate but one weekday in the window (a Friday start ending at the
     *       weekend): the single day below, without the weekend hearing days and nonDefaultDays.</li>
     *   <li>otherwise (single day): the Crown single-day search-and-book; courtscheduler re-books
     *       (MOVE) a hearing that already holds a booking, and answers 422 when nothing is bookable.
     *       No bookable session for a hearing that holds none: the hearing proceeds unallocated.</li>
     * </ul>
     */
    private UpdateHearingForListing handleCrownUpdateSearchAndBook(final UpdateHearingForListing hearing, final JsonEnvelope envelope) {
        final LocalDate startDate = hearing.getStartDate();
        final LocalDate endDate = resolveWindowEndDate(hearing, startDate);
        LOGGER.info("[CROWN-NOID] CROWN update without courtScheduleId - hearingId: {}, startDate: {}, endDate: {}, hearingDays: {}, nonDefaultDays: {}, nonSittingDays: {}, courtRoomId: {}",
                hearing.getHearingId(), startDate, endDate,
                isEmpty(hearing.getHearingDays()) ? 0 : hearing.getHearingDays().size(),
                isEmpty(hearing.getNonDefaultDays()) ? 0 : hearing.getNonDefaultDays().size(),
                hearing.getNonSittingDays(), hearing.getCourtRoomId());
        warnOnNonDefaultDayRoomsOutsideMainRoom(hearing);

        if (isWeekend(startDate)) {
            throw crownNoAvailability(hearing.getHearingId(), List.of(startDate),
                    "startDate " + startDate + " is a " + startDate.getDayOfWeek() + "; a Crown hearing does not start at a weekend");
        }
        if (endDate.isAfter(startDate)) {
            if (weekdaysBetween(startDate, endDate).size() > 1) {
                return bookCrownUpdateBlockWithoutCourtScheduleId(hearing, startDate, endDate, envelope);
            }
            // One weekday only: as a block it would reach courtscheduler as 360 minutes ending on
            // startDate, which courtscheduler reads as a single day; its single-day path needs a
            // source the block call never sends, so the 400 surfaced as a false 422 NO_AVAILABILITY.
            LOGGER.info("[CROWN-NOID] window {}..{} holds one weekday for hearingId {}; booking it as a single day",
                    startDate, endDate, hearing.getHearingId());
            return bookCrownUpdateSingleDayWithoutCourtScheduleId(withWeekdayDaysOnly(hearing));
        }
        return bookCrownUpdateSingleDayWithoutCourtScheduleId(hearing);
    }

    /**
     * The update without its weekend hearing days and nonDefaultDays: weekend dates are never part of
     * a Crown hearing, and their minutes would push the single-day booking past one court day.
     */
    private static UpdateHearingForListing withWeekdayDaysOnly(final UpdateHearingForListing hearing) {
        final UpdateHearingForListing.Builder builder = UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(hearing);
        if (nonNull(hearing.getHearingDays())) {
            builder.withHearingDays(hearing.getHearingDays().stream()
                    .filter(day -> isNull(dateOf(day)) || !isWeekend(dateOf(day)))
                    .toList());
        }
        if (nonNull(hearing.getNonDefaultDays())) {
            builder.withNonDefaultDays(hearing.getNonDefaultDays().stream()
                    .filter(day -> isNull(day.getStartTime()) || !isWeekend(day.getStartTime().toLocalDate()))
                    .toList());
        }
        return builder.build();
    }

    private UpdateHearingForListing bookCrownUpdateSingleDayWithoutCourtScheduleId(final UpdateHearingForListing hearing) {
        try {
            return applyCrownFallback(hearing, CrownFallbackSource.UPDATE_HEARING_FOR_LISTING);
        } catch (final CrownFallbackNoSessionException e) {
            LOGGER.error("[CROWN-NOID] single-day: no bookable Crown session for hearingId={}; proceeding unallocated: {}",
                    hearing.getHearingId(), e.getMessage());
            return hearing;
        }
    }

    private UpdateHearingForListing bookCrownUpdateBlockWithoutCourtScheduleId(final UpdateHearingForListing hearing,
                                                                               final LocalDate startDate,
                                                                               final LocalDate endDate,
                                                                               final JsonEnvelope envelope) {
        final UUID hearingId = hearing.getHearingId();
        final List<LocalDate> nonSittingDays = isEmpty(hearing.getNonSittingDays())
                ? Collections.<LocalDate>emptyList()
                : hearing.getNonSittingDays();
        final List<LocalDate> windowWeekdays = weekdaysBetween(startDate, endDate);
        final LocalDate lastWeekday = windowWeekdays.get(windowWeekdays.size() - 1);
        final List<LocalDate> mustSitWeekdays = windowWeekdays.stream()
                .filter(day -> !nonSittingDays.contains(day))
                .toList();
        final String courtRoomId = hearing.getCourtRoomId().toString();
        final int bookingMinutes = windowWeekdays.size() * HearingDurationEnrichmentService.MINUTES_IN_DAY;
        final String earliestHearingTime = userStartTimeOn(hearing, startDate);

        final NavigableMap<LocalDate, String> heldSessionIdByDate = heldCrownSessionsWhenMainRoomUnchanged(hearing, envelope);
        if (!heldSessionIdByDate.isEmpty() && startDate.equals(heldSessionIdByDate.firstKey())) {
            // A resize of the block the hearing holds. No anchor: an anchor read from the viewstore
            // can name a session a just-made room change has already released, and courtscheduler
            // takes an anchor it does not hold as a MOVE that rebooks every day in that session's
            // room. Without one it resizes in place whenever the block still starts on startDate,
            // and checks the availability of the new tail days itself.
            LOGGER.info("[CROWN-NOID] block: hearingId {} holds {} day(s) {}..{} with main courtroom {}; resize in place to {}..{} = {} minutes, no anchor, earliestHearingTime {}",
                    hearingId, heldSessionIdByDate.size(), heldSessionIdByDate.firstKey(), heldSessionIdByDate.lastKey(),
                    courtRoomId, startDate, lastWeekday, bookingMinutes, earliestHearingTime);
            final List<CourtSchedule> resizedSessions = multiDaySearchAndBook(null, bookingMinutes, hearingId.toString(),
                    hearing.getCourtCentreId().toString(), startDate.toString(), lastWeekday.toString(),
                    courtRoomId, earliestHearingTime);
            if (isEmpty(resizedSessions)) {
                throw crownNoAvailability(hearingId, mustSitWeekdays,
                        "courtscheduler returned no sessions for the block hearing " + hearingId + " holds");
            }
            return toUpdateFromBookedBlock(hearing, startDate, nonSittingDays, resizedSessions);
        }

        final String ouCode = resolveOuCode(hearing, envelope);
        if (isBlank(ouCode)) {
            LOGGER.error("[CROWN-NOID] block: no ouCode for courtCentreId {} (hearingId {}); cannot look up the FINAL anchor session — proceeding unallocated.",
                    hearing.getCourtCentreId(), hearingId);
            return hearing;
        }

        // One pre-check over the whole window: it gives the anchor (the FINAL session on startDate) and
        // every must-sit weekday without a FINAL session, so the update is rejected before anything is
        // booked. Without it courtscheduler's fresh run answers 200 with no sessions and the hearing
        // would silently stay unallocated.
        final Map<LocalDate, String> finalSessionIdByDate =
                findFinalCrownAdSessionIdsInRoom(ouCode, courtRoomId, startDate, lastWeekday, windowWeekdays.size());
        final List<LocalDate> unavailable = new ArrayList<>();
        if (!finalSessionIdByDate.containsKey(startDate)) {
            unavailable.add(startDate);
        }
        mustSitWeekdays.stream()
                .filter(day -> !finalSessionIdByDate.containsKey(day) && !unavailable.contains(day))
                .forEach(unavailable::add);
        if (!unavailable.isEmpty()) {
            throw crownNoAvailability(hearingId, unavailable.stream().sorted().toList(),
                    "no FINAL Crown AD session in courtroom " + courtRoomId);
        }

        // Every weekday of the window is booked (a non-sitting weekday too — it is dropped from the
        // hearing below and never pays its slot back); weekend dates are not part of the block.
        final String anchorSessionId = finalSessionIdByDate.get(startDate);
        final int weekdayCount = windowWeekdays.size();
        LOGGER.info("[CROWN-NOID] block: hearingId {} anchor {} on {}, {} weekday(s) {}..{} = {} minutes, courtRoomId {}, earliestHearingTime {}",
                hearingId, anchorSessionId, startDate, weekdayCount, startDate, lastWeekday,
                bookingMinutes, courtRoomId, earliestHearingTime);
        final List<CourtSchedule> bookedSessions = multiDaySearchAndBook(
                anchorSessionId,
                bookingMinutes,
                hearingId.toString(),
                hearing.getCourtCentreId().toString(),
                startDate.toString(),
                lastWeekday.toString(),
                courtRoomId,
                earliestHearingTime);

        if (isEmpty(bookedSessions)) {
            // The pre-check is looser than courtscheduler's run (which also pins the anchor's business
            // type and needs consecutive business days), so an empty answer after a passing pre-check
            // is a normal path and gets the same 422.
            throw crownNoAvailability(hearingId, mustSitWeekdays,
                    "courtscheduler found no consecutive Crown run in courtroom " + courtRoomId);
        }
        return toUpdateFromBookedBlock(hearing, startDate, nonSittingDays, bookedSessions);
    }

    /** The update carrying one hearing day per sitting session of the booked block, each in its session's courtroom. */
    private UpdateHearingForListing toUpdateFromBookedBlock(final UpdateHearingForListing hearing,
                                                           final LocalDate startDate,
                                                           final List<LocalDate> nonSittingDays,
                                                           final List<CourtSchedule> bookedSessions) {
        final UUID hearingId = hearing.getHearingId();
        final LocalDate bookedBlockStartDate = bookedSessions.stream()
                .map(CourtSchedule::getSessionDate)
                .filter(Objects::nonNull)
                .min(LocalDate::compareTo)
                .orElse(null);
        if (!startDate.equals(bookedBlockStartDate)) {
            LOGGER.warn("[CROWN-NOID] block: booked block starts {} but the command requested {} for hearingId {} — marking days draft so allocation stays closed.",
                    bookedBlockStartDate, startDate, hearingId);
            return markDaysDraftWhenSessionsUnresolved(hearing);
        }

        final List<CourtSchedule> sessions = sittingSessions(bookedSessions, nonSittingDays, hearingId).stream()
                .sorted(Comparator.comparing(CourtSchedule::getSessionDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        // One court day per sitting day: the raw per-day durations of a no-id payload (1 and 2 minutes
        // from the SPI helper) are not hearing lengths.
        final List<HearingDay> expandedDays = sessions.stream().map(session -> {
            final HearingDay.Builder dayBuilder = HearingDay.hearingDay()
                    .withCourtScheduleId(fromString(session.getCourtScheduleId()))
                    .withStartTime(nonNull(session.getHearingStartTime()) ? ZonedDateTime.parse(session.getHearingStartTime()) : null)
                    .withHearingDate(session.getSessionDate())
                    .withDurationMinutes(HearingDurationEnrichmentService.MINUTES_IN_DAY)
                    .withIsDraft(session.isDraft());
            if (nonNull(session.getCourtHouseId())) {
                dayBuilder.withCourtCentreId(fromString(session.getCourtHouseId()));
            }
            if (!session.isDraft() && nonNull(session.getCourtRoomId())) {
                dayBuilder.withCourtRoomId(fromString(session.getCourtRoomId()));
            }
            return dayBuilder.build();
        }).toList();

        // UpdateHearingForListing carries no bookingReference, so no bookingId is sent.
        final EnrichmentResult enrichmentResult = listSittingDaysKeepingNonSittingBookings(hearingId, expandedDays,
                bookedSessions, sessions, HearingDurationEnrichmentService.MINUTES_IN_DAY);
        final List<HearingDay> enrichedHearingDays = applyGenuineNonDefaultDayStartTimes(
                enrichmentResult.getHearingDays(), hearing.getNonDefaultDays(), hearingId);

        final UpdateHearingForListing.Builder hearingBuilder = UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(hearing)
                .withHearingDays(enrichedHearingDays);
        if (isNotEmpty(hearing.getJudiciary())) {
            hearingBuilder.withJudiciary(hearing.getJudiciary());
        } else if (isNotEmpty(enrichmentResult.getJudiciaries())) {
            hearingBuilder.withJudiciary(convertJudicialRoleDomainToCore(enrichmentResult.getJudiciaries()));
        }
        LOGGER.info("[CROWN-NOID] block: hearingId {} booked {} sitting day(s): {}", hearingId, enrichedHearingDays.size(),
                enrichedHearingDays.stream().map(HearingDay::getHearingDate).toList());
        return hearingBuilder.build();
    }

    /**
     * The sessions the hearing holds, keyed by date, read from the listing viewstore — only when the
     * stored hearing is an allocated CROWN hearing whose court centre and main courtroom the update
     * keeps. Empty otherwise: no envelope, hearing not found or lookup failure, another jurisdiction
     * (the SPI journey starts from a MAGISTRATES hearing), unallocated (a draft block is moved onto
     * FINAL sessions, not resized), or a new centre or main courtroom (that moves every day).
     */
    private NavigableMap<LocalDate, String> heldCrownSessionsWhenMainRoomUnchanged(final UpdateHearingForListing hearing,
                                                                                   final JsonEnvelope envelope) {
        final NavigableMap<LocalDate, String> heldSessionIdByDate = new TreeMap<>();
        if (isNull(envelope) || isNull(hearing.getHearingId())) {
            return heldSessionIdByDate;
        }
        final Optional<JsonObject> storedHearing;
        try {
            storedHearing = hearingLookupService.findHearing(hearing.getHearingId(), envelope);
        } catch (final RuntimeException e) {
            LOGGER.warn("[CROWN-NOID] viewstore lookup of hearingId {} failed; booking as a new block: {}",
                    hearing.getHearingId(), e.getMessage());
            return heldSessionIdByDate;
        }
        if (storedHearing.isEmpty()) {
            return heldSessionIdByDate;
        }
        final JsonObject stored = storedHearing.get();
        final boolean sameBlockOwner = CROWN_JURISDICTION.equals(stored.getString("jurisdictionType", null))
                && stored.getBoolean("allocated", false)
                && hearing.getCourtCentreId().toString().equals(stored.getString(COURT_CENTRE_ID, null))
                && hearing.getCourtRoomId().toString().equals(stored.getString(COURT_ROOM_ID, null));
        final JsonArray storedDays = stored.containsKey(HEARING_DAYS) && !stored.isNull(HEARING_DAYS)
                ? stored.getJsonArray(HEARING_DAYS) : null;
        if (!sameBlockOwner || storedDays == null) {
            return heldSessionIdByDate;
        }
        for (final JsonValue value : storedDays) {
            if (value.getValueType() != JsonValue.ValueType.OBJECT) {
                continue;
            }
            final JsonObject day = (JsonObject) value;
            final String rawDate = day.getString(HEARING_DATE, null);
            final String courtScheduleId = day.getString(COURT_SCHEDULE_ID, null);
            if (rawDate != null && !isBlank(courtScheduleId) && !day.getBoolean("isCancelled", false)) {
                heldSessionIdByDate.put(LocalDate.parse(rawDate.length() > 10 ? rawDate.substring(0, 10) : rawDate), courtScheduleId);
            }
        }
        return heldSessionIdByDate;
    }

    /**
     * The FINAL Crown AD sessions in one courtroom over [from, to], keyed by session date (the first
     * session of a date wins). Overbooked sessions are included: a fresh Crown booking never blocks
     * on capacity, so a full session is still a session.
     */
    private Map<LocalDate, String> findFinalCrownAdSessionIdsInRoom(final String ouCode, final String courtRoomId,
                                                                    final LocalDate from, final LocalDate to,
                                                                    final int weekdays) {
        final Map<String, String> params = new HashMap<>();
        params.put(OU_CODE, ouCode);
        params.put(COURT_ROOM_ID, courtRoomId);
        params.put(SESSION_START_DATE, from.toString());
        params.put(SESSION_END_DATE, to.toString());
        params.put("status", "FINAL");
        params.put(JURISDICTION, CROWN_JURISDICTION);
        params.put(COURT_SESSION, "AD");
        params.put(PANEL, CourtSchedulerServiceAdapter.PANEL_ADULT_YOUTH);
        params.put("showOverbookedSlots", "true");
        params.put(PAGE_SIZE, String.valueOf(Math.max(50, weekdays * 10)));
        params.put(PAGE_NUMBER, "1");

        final Response response = hearingSlotsService.search(params);
        if (!isSuccess(response)) {
            LOGGER.error("[CROWN-NOID] FINAL session lookup failed with HTTP {} for courtRoomId {} {}..{}", response.getStatus(), courtRoomId, from, to);
            throw new IllegalStateException("CROWN FINAL session lookup failed with HTTP " + response.getStatus()
                    + " for courtRoomId " + courtRoomId + " " + from + ".." + to);
        }
        final JsonObject responseJson = objectToJsonObjectConverter.convert(response.getEntity());
        final JsonArray slots = responseJson == null ? null : responseJson.getJsonArray(HEARING_SLOTS);
        final Map<LocalDate, String> sessionIdByDate = new HashMap<>();
        if (slots == null) {
            return sessionIdByDate;
        }
        for (int i = 0; i < slots.size(); i++) {
            final CourtSchedule session = jsonObjectConverter.convert(slots.getJsonObject(i), CourtSchedule.class);
            if (nonNull(session) && nonNull(session.getSessionDate()) && !isBlank(session.getCourtScheduleId())
                    && !session.isDraft() && courtRoomId.equals(session.getCourtRoomId())) {
                sessionIdByDate.putIfAbsent(session.getSessionDate(), session.getCourtScheduleId());
            }
        }
        LOGGER.info("[CROWN-NOID] FINAL Crown AD sessions in courtRoomId {} {}..{}: {}", courtRoomId, from, to, sessionIdByDate.keySet().stream().sorted().toList());
        return sessionIdByDate;
    }

    private String resolveOuCode(final UpdateHearingForListing hearing, final JsonEnvelope envelope) {
        final String payloadOuCode = nonNull(hearing.getSelectedCourtCentre()) ? hearing.getSelectedCourtCentre().getOuCode() : null;
        return resolveOuCode(payloadOuCode, hearing.getCourtCentreId(), envelope);
    }

    /** The payload's ouCode when it carries one, else the court centre's ouCode from reference data. */
    private String resolveOuCode(final String payloadOuCode, final UUID courtCentreId, final JsonEnvelope envelope) {
        if (!isBlank(payloadOuCode)) {
            return payloadOuCode;
        }
        if (isNull(envelope) || isNull(courtCentreId)) {
            return null;
        }
        try {
            return courtCentreFactory.getCourtCentre(courtCentreId, envelope).getOucode();
        } catch (final RuntimeException e) {
            LOGGER.error("[CROWN-NOID] reference-data lookup of courtCentreId {} failed: {}", courtCentreId, e.getMessage());
            return null;
        }
    }

    /**
     * SPRDT-1539 (list side): a CROWN list payload with a courtroom and no courtScheduleId lands here
     * when the single-day Crown fallback could not take it first — a multi-day hearing, or one whose
     * date only exists after HearingDays enrichment. It books through Crown search-and-book only,
     * never the MAGS search-and-book (NCFL-only matcher), and fails open exactly like
     * list-court-hearing's Crown fallback: when nothing can be booked the hearing is listed
     * unallocated, because these commands come from progression's event processor, not a person.
     * <ul>
     *   <li>single day: the Crown single-day search-and-book (CROWN_FB_LIST);</li>
     *   <li>multi-day: one crown.search.and.book block anchored on the FINAL Crown AD session in the
     *       hearing's courtroom on its first day, sized by the aggregated duration.</li>
     * </ul>
     */
    private EnrichmentResult handleCrownListWithoutCourtScheduleIds(final HearingListingNeeds hearing, final JsonEnvelope envelope) {
        final List<HearingDay> days = isEmpty(hearing.getHearingDays()) ? List.of() : hearing.getHearingDays();
        final EnrichmentResult unallocated = new EnrichmentResult(new ArrayList<>(days), new ArrayList<>());
        final List<LocalDate> dates = days.stream()
                .map(CourtScheduleEnrichmentService::dateOf)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();
        final int aggregatedDuration = calculateAggregatedDuration(hearing);
        LOGGER.info("[CROWN-NOID] CROWN list without courtScheduleId - hearingId: {}, dates: {}, aggregatedDuration: {}, courtRoomId: {}",
                hearing.getId(), dates, aggregatedDuration, hearing.getCourtCentre().getRoomId());
        if (dates.isEmpty()) {
            LOGGER.warn("[CROWN-NOID] list: no hearing date for hearingId {}; listed unallocated.", hearing.getId());
            return unallocated;
        }

        if (aggregatedDuration <= HearingDurationEnrichmentService.MINUTES_IN_DAY && dates.size() == 1) {
            final HearingListingNeeds booked = applyCrownFallback(hearing, CrownFallbackSource.LIST_COURT_HEARING);
            return new EnrichmentResult(new ArrayList<>(booked.getHearingDays()), new ArrayList<>());
        }

        final LocalDate startDate = dates.get(0);
        final CourtCentre courtCentre = hearing.getCourtCentre();
        final String courtRoomId = courtCentre.getRoomId().toString();
        final String ouCode = resolveOuCode(courtCentre.getCode(), courtCentre.getId(), envelope);
        if (isBlank(ouCode)) {
            LOGGER.error("[CROWN-NOID] list: no ouCode for courtCentreId {} (hearingId {}); listed unallocated.", courtCentre.getId(), hearing.getId());
            return unallocated;
        }
        final String anchorCourtScheduleId;
        try {
            anchorCourtScheduleId = findFinalCrownAdSessionIdsInRoom(ouCode, courtRoomId, startDate, startDate, 1).get(startDate);
        } catch (final IllegalStateException e) {
            LOGGER.error("[CROWN-NOID] list: FINAL session lookup failed for hearingId {}; listed unallocated: {}", hearing.getId(), e.getMessage());
            return unallocated;
        }
        if (isBlank(anchorCourtScheduleId)) {
            LOGGER.warn("[CROWN-NOID] list: no FINAL Crown AD session in courtroom {} on {} for hearingId {}; listed unallocated.",
                    courtRoomId, startDate, hearing.getId());
            return unallocated;
        }

        final List<CourtSchedule> sessions;
        try {
            sessions = multiDaySearchAndBook(anchorCourtScheduleId, aggregatedDuration, hearing.getId().toString(),
                    courtCentre.getId().toString(), startDate.toString());
        } catch (final CrownMultiDayExtensionException e) {
            LOGGER.error("[CROWN-NOID] list: crown search-and-book rejected for hearingId {}; listed unallocated: {}", hearing.getId(), e.getMessage());
            return unallocated;
        }
        if (isEmpty(sessions)) {
            LOGGER.warn("[CROWN-NOID] list: no consecutive Crown run from {} in courtroom {} for hearingId {}; listed unallocated.",
                    startDate, courtRoomId, hearing.getId());
            return unallocated;
        }
        final List<HearingDay> expandedDays = buildHearingDaysFromMultiDaySessions(sessions, aggregatedDuration);
        return listHearingSessionsAndExtractData(hearing.getId(), expandedDays, hearing.getBookingReference());
    }

    /** The user's start time on the given date: a genuine nonDefaultDay first, else that date's hearing day. */
    private static String userStartTimeOn(final UpdateHearingForListing hearing, final LocalDate date) {
        if (!isEmpty(hearing.getNonDefaultDays())) {
            final Optional<ZonedDateTime> fromNonDefaultDay = hearing.getNonDefaultDays().stream()
                    .filter(nd -> !Boolean.TRUE.equals(nd.getVirtual()))
                    .map(NonDefaultDay::getStartTime)
                    .filter(Objects::nonNull)
                    .filter(start -> date.equals(start.toLocalDate()))
                    .findFirst();
            if (fromNonDefaultDay.isPresent()) {
                return DateAndTimeUtils.toIsoString(fromNonDefaultDay.get());
            }
        }
        if (!isEmpty(hearing.getHearingDays())) {
            return hearing.getHearingDays().stream()
                    .filter(day -> nonNull(day.getStartTime()) && date.equals(dateOf(day)))
                    .map(day -> DateAndTimeUtils.toIsoString(day.getStartTime()))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private static LocalDate dateOf(final HearingDay day) {
        if (nonNull(day.getHearingDate())) {
            return day.getHearingDate();
        }
        return nonNull(day.getStartTime()) ? day.getStartTime().toLocalDate() : null;
    }

    /** endDate, widened to the last hearing day when the days run past it; startDate when neither is set. */
    private static LocalDate resolveWindowEndDate(final UpdateHearingForListing hearing, final LocalDate startDate) {
        LocalDate end = hearing.getEndDate();
        if (!isEmpty(hearing.getHearingDays())) {
            for (final HearingDay day : hearing.getHearingDays()) {
                final LocalDate date = dateOf(day);
                if (nonNull(date) && (isNull(end) || date.isAfter(end))) {
                    end = date;
                }
            }
        }
        return isNull(end) || end.isBefore(startDate) ? startDate : end;
    }

    private static boolean isWeekend(final LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    /** Monday–Friday dates from start to end inclusive, capped at {@code MAX_BLOCK_BUSINESS_DAYS}. */
    private static List<LocalDate> weekdaysBetween(final LocalDate start, final LocalDate end) {
        final List<LocalDate> weekdays = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end) && weekdays.size() < MAX_BLOCK_BUSINESS_DAYS; day = day.plusDays(1)) {
            if (!isWeekend(day)) {
                weekdays.add(day);
            }
        }
        return weekdays;
    }

    /**
     * Per-day rooms are not honoured on this route: a nonDefaultDay naming a room other than the
     * command's courtroom is booked in the command's courtroom (per-day rooms go through
     * change-court-room-for-multiday-hearing). Room identity is the UUID {@code roomId}; the
     * nonDefaultDay's {@code courtRoomId} is the legacy integer room number and is not compared.
     */
    private static void warnOnNonDefaultDayRoomsOutsideMainRoom(final UpdateHearingForListing hearing) {
        if (isEmpty(hearing.getNonDefaultDays()) || isNull(hearing.getCourtRoomId())) {
            return;
        }
        final String mainRoom = hearing.getCourtRoomId().toString();
        hearing.getNonDefaultDays().stream()
                .filter(nd -> !isBlank(nd.getRoomId()) && !mainRoom.equalsIgnoreCase(nd.getRoomId()))
                .forEach(nd -> LOGGER.warn("[CROWN-NOID] hearingId {}: nonDefaultDay {} names courtroom {} but the update books courtroom {}",
                        hearing.getHearingId(), nd.getStartTime(), nd.getRoomId(), mainRoom));
    }

    private static CrownMultiDayExtensionException crownNoAvailability(final UUID hearingId, final List<LocalDate> dates,
                                                                       final String reason) {
        final javax.json.JsonArrayBuilder unavailableDates = createArrayBuilder();
        dates.forEach(date -> unavailableDates.add(date.toString()));
        final JsonObject body = createObjectBuilder()
                .add("errorCode", NO_AVAILABILITY)
                .add("message", reason)
                .add("unavailableDates", unavailableDates)
                .build();
        LOGGER.info("[CROWN-NOID] hearingId {} rejected with 422 NO_AVAILABILITY on {}: {}", hearingId, dates, reason);
        return new CrownMultiDayExtensionException(HttpStatus.SC_UNPROCESSABLE_ENTITY, body,
                "CROWN update for hearingId " + hearingId + " rejected: " + reason);
    }

    public static boolean isCandidateForAllocation(final HearingListingNeeds hearing) {
        //This is derived from Hearing aggregate canAllocate()
        boolean hasValidStartDateTime = nonNull(hearing.getListedStartDateTime()) || nonNull(hearing.getEarliestStartDateTime());
        boolean hasAssignedCourtRoom = nonNull(hearing.getCourtCentre()) && nonNull(hearing.getCourtCentre().getRoomId());
        boolean hasJurisdictionType = nonNull(hearing.getJurisdictionType());


        return hasJurisdictionType
                && hasValidStartDateTime
                && hasAssignedCourtRoom;
    }

    public static boolean isCandidateForAllocation(final UpdateHearingForListing hearing) {
        //This is derived from Hearing aggregate canAllocate()
        boolean hasValidStartDateTime = nonNull(hearing.getStartDate());
        boolean hasAssignedCourtRoom = nonNull(hearing.getCourtRoomId());
        boolean hasJurisdictionType = nonNull(hearing.getJurisdictionType());


        return hasJurisdictionType
                && hasValidStartDateTime
                && hasAssignedCourtRoom;
    }

    private boolean isPolice(final HearingListingNeeds hearingListingNeeds, final JsonEnvelope envelope) {
        final boolean isPolice;
        if (hearingListingNeeds.getProsecutionCases() != null) {
            isPolice = courtCentreFactory.getPoliceFlagForProsecutorId(envelope, hearingListingNeeds.getProsecutionCases()
                    .get(0).getProsecutionCaseIdentifier().getProsecutionAuthorityId().toString());
        } else {
            isPolice = false;
        }
        return isPolice;
    }

    private HearingListingNeeds checkAndUpdateListingCourtScheduler(final HearingListingNeeds hearing, final JsonEnvelope envelope) {

        if (needsCourtScheduleEnrichment(hearing)) {
            EnrichmentResult enrichmentResult;

            if (JurisdictionType.CROWN.equals(hearing.getJurisdictionType()) && anyHearingDayHasCourtScheduleId(hearing)) {
                enrichmentResult = handleCrownEnrichment(hearing);
            }
            // Case 1: All nondefault days have courtScheduleId
            else if (allHearingDaysHaveCourtScheduleId(hearing)) {
                enrichmentResult = handleDirectListingCase(hearing);
            }
            // Case 2: Has booked slots with courtScheduleId (Crown or MAGS)
            else if (hasBookedSlotsWithCourtScheduleId(hearing)) {
                enrichmentResult = handleBookedSlotsCase(hearing);
            }
            // Crown without courtScheduleIds: go directly to searchAndBook, skip provisional booking
            else if (JurisdictionType.CROWN.equals(hearing.getJurisdictionType()) && isCandidateForAllocation(hearing)) {
                LOGGER.info("CROWN hearing without courtScheduleIds, searching and booking for hearingId: {}", hearing.getId());
                enrichmentResult = handleCrownListWithoutCourtScheduleIds(hearing, envelope);
            }
            // Case 3: Has booking reference (provisional booking) — MAGS only at this point
            else if (nonNull(hearing.getBookingReference())) {
                enrichmentResult = handleProvisionalBookingCase(hearing, envelope);
            }
            // Case 4: Is candidate for allocation
            else if (isCandidateForAllocation(hearing)) {
                LOGGER.info("Hearing is candidate for allocation, so we need to search and book hearingId : {}, hearingDays : {}", hearing.getId(), log(hearing.getHearingDays()));
                enrichmentResult = handleAllocationCandidate(hearing, envelope);
            } else {
                // Default case - no enrichment possible
                enrichmentResult = new EnrichmentResult(new ArrayList<>(), new ArrayList<>());
            }

            final List<HearingDay> enrichedHearingDays = enrichmentResult.getHearingDays();
            final List<JudicialRole> enrichedDomainJudiciaries = enrichmentResult.getJudiciaries();

            List<RotaSlot> newlyPopulatedRotaSlot = null;
            if (isNotEmpty(hearing.getBookedSlots())) {
                newlyPopulatedRotaSlot = populateBookedSlots(hearing.getBookedSlots(), enrichedHearingDays);
            }
            /**in case we land in a different courtroom then requested, this should be reflected to main CourtCentre Object
             will be removed with LPT-1090 along with LPT-1355*/
            final CourtCentre.Builder courtCentreBuilder = CourtCentre.courtCentre().withValuesFrom(hearing.getCourtCentre());
            if (nonNull(enrichedHearingDays.get(0).getCourtRoomId())) {
                courtCentreBuilder.withRoomId(enrichedHearingDays.get(0).getCourtRoomId());
            }
            final CourtCentre adjustedCourtCentre = courtCentreBuilder.build();

            HearingListingNeeds.Builder hearingBuilder = HearingListingNeeds.hearingListingNeeds()
                    .withValuesFrom(hearing)
                    .withCourtCentre(adjustedCourtCentre)
                    .withHearingDays(enrichedHearingDays);
            if (isNotEmpty(newlyPopulatedRotaSlot)) {
                hearingBuilder.withBookedSlots(newlyPopulatedRotaSlot);
            }
            if (isNotEmpty(enrichedDomainJudiciaries)) {
                hearingBuilder.withJudiciary(convertJudicialRoleDomainToCore(enrichedDomainJudiciaries));
            }
            return hearingBuilder.build();
        }
        return hearing;
    }

    private static List<uk.gov.justice.core.courts.JudicialRole> convertJudicialRoleDomainToCore(final List<JudicialRole> enrichedDomainJudiciaries) {
        if (isEmpty(enrichedDomainJudiciaries)) {
            return Collections.emptyList();
        }

        return enrichedDomainJudiciaries.stream()
                .map(domainRole -> uk.gov.justice.core.courts.JudicialRole.judicialRole()
                        .withIsBenchChairman(domainRole.getIsBenchChairman().orElse(null))
                        .withIsDeputy(domainRole.getIsDeputy().orElse(null))
                        .withJudicialId(domainRole.getJudicialId())
                        .withUserId(domainRole.getUserId())
                        .withJudicialRoleType(uk.gov.justice.core.courts.JudicialRoleType.judicialRoleType()
                                .withJudicialRoleTypeId(domainRole.getJudicialRoleType().getJudicialRoleTypeId().orElse(null))
                                .withJudiciaryType(domainRole.getJudicialRoleType().getJudiciaryType())
                                .build())
                        .build())
                .toList();
    }

    private List<JudicialRole> populateJudiciaryInfoFromSlots(final Response response) {
        List<JudicialRole> judiciaryList = new ArrayList<>();
        if (isSuccess(response)) {
            final JsonObject responseJson = objectToJsonObjectConverter.convert(response.getEntity());

            if (responseJson != null && !responseJson.isEmpty()) {
                final JsonObject hearingObject = (JsonObject) responseJson.getJsonArray("hearings").get(0);
                if (hearingObject.containsKey(JUDICIARIES)) {
                    final JsonArray judiciariesArray = hearingObject.getJsonArray(JUDICIARIES);
                    if (judiciariesArray != null && !judiciariesArray.isEmpty()) {
                        for (int i = 0; i < judiciariesArray.size(); i++) {
                            JsonObject judicialRoleJson = judiciariesArray.getJsonObject(i);
                            JudicialRole judicialRole = buildJudicialRoleFromJson(judicialRoleJson);
                            judiciaryList.add(judicialRole);
                        }
                    }
                }
            }
        }
        return judiciaryList;
    }

    private static JsonObject getUpdateSlotsPayload(final UUID hearingId, final JsonArray courtScheduleIds, final UUID bookingReference) {
        final JsonObjectBuilder hearingSlotBuilder = createObjectBuilder()
                .add(HEARING_ID, hearingId.toString())
                .add(COURT_SCHEDULE_IDS, courtScheduleIds);
        // Omit rather than send null — JsonObjectBuilder.add rejects nulls, and courtscheduler
        // treats an absent bookingId as "this caller never reserved".
        if (nonNull(bookingReference)) {
            hearingSlotBuilder.add(BOOKING_ID, bookingReference.toString());
        }
        final JsonObject hearingSlotWithId = hearingSlotBuilder.build();

        final JsonArray hearingSlotsArray = createArrayBuilder()
                .add(hearingSlotWithId)
                .build();

        return createObjectBuilder()
                .add(HEARING_SLOTS, hearingSlotsArray)
                .build();
    }

    private boolean allHearingDaysHaveCourtScheduleId(HearingListingNeeds hearing) {
        return !isEmpty(hearing.getHearingDays()) &&
                hearing.getHearingDays().stream()
                        .noneMatch(day -> isNull(day.getCourtScheduleId()));
    }

    private boolean anyHearingDayHasCourtScheduleId(HearingListingNeeds hearing) {
        return !isEmpty(hearing.getHearingDays()) &&
                hearing.getHearingDays().stream()
                        .anyMatch(day -> nonNull(day.getCourtScheduleId()));
    }

    private boolean hasBookedSlotsWithCourtScheduleId(HearingListingNeeds hearing) {
        return isNotEmpty(hearing.getBookedSlots()) &&
                hearing.getBookedSlots().stream()
                        .allMatch(slot -> !isBlank(slot.getCourtScheduleId()));
    }

    private AllocationResult handleAllocationCandidate(HearingListingNeeds hearing, JsonEnvelope envelope) {
        List<HearingDay> hearingDaysBySearchAndBook = new ArrayList<>();
        List<JudicialRole> judicialRolesBySearchAndBook = new ArrayList<>();

        final ZonedDateTime effectiveStartDateTime = nonNull(hearing.getListedStartDateTime())
                ? hearing.getListedStartDateTime()
                : hearing.getEarliestStartDateTime();

        hearing.getHearingDays().forEach(hearingDay -> {
            if (isNull(hearingDay.getCourtScheduleId())) {
                // Only MAGISTRATES hearings reach here: CROWN candidates take handleCrownListWithoutCourtScheduleIds.
                final boolean isPolice = isPolice(hearing, envelope);
                HearingSlotSearchResponse hearingSlotSearchResponse = searchAndBookSlots(
                        hearing.getId().toString(),
                        hearing.getCourtCentre().getId().toString(),
                        effectiveStartDateTime.toLocalDate().toString(),
                        hearing.getCourtCentre().getRoomId().toString(),
                        hearing.getEndDate(),
                        DateAndTimeUtils.toIsoString(effectiveStartDateTime),
                        hearing.getEstimatedMinutes(),
                        isPolice
                );
                if (hearingSlotSearchResponse == null) {
                    //If you can't find by searchandBook add HearingDay as it is, it will be unallocated.
                    hearingDaysBySearchAndBook.add(hearingDay);
                } else {
                    hearingDaysBySearchAndBook.add(populateHearingDaysByHearingSlotSearch(hearingDay, hearingSlotSearchResponse));
                    // Collect judiciaries from the search response
                    if (hearingSlotSearchResponse.judiciaries() != null && !hearingSlotSearchResponse.judiciaries().isEmpty()) {
                        judicialRolesBySearchAndBook.addAll(hearingSlotSearchResponse.judiciaries());
                    }
                }
            }
        });
        return new AllocationResult(hearingDaysBySearchAndBook, judicialRolesBySearchAndBook);
    }

    private EnrichmentResult handleCrownEnrichment(final HearingListingNeeds hearing) {
        // Use aggregated duration (hearingDays / nonDefaultDays / bookedSlots / estimatedMinutes priority)
        // rather than raw estimatedMinutes — the UI has been observed to send a wrong estimatedMinutes
        // for multi-day Crown hearings, so we trust the bookedSlots sum when available.
        final int aggregatedDuration = calculateAggregatedDuration(hearing);
        final boolean isMultiDay = aggregatedDuration > HearingDurationEnrichmentService.MINUTES_IN_DAY;
        if (isMultiDay) {
            return handleCrownMultiDayEnrichment(hearing, aggregatedDuration);
        }
        return handleCrownSingleDayEnrichment(hearing);
    }

    private EnrichmentResult handleCrownSingleDayEnrichment(final HearingListingNeeds hearing) {
        LOGGER.info("CROWN single-day enrichment for hearingId: {}", hearing.getId());

        // courtScheduleIds can live on hearingDays (direct-listing shape) or on bookedSlots
        // (adhoc / MCC shape where hearingDays have not been materialised yet).
        final List<String> courtScheduleIds = collectSingleDayCourtScheduleIds(hearing);

        if (courtScheduleIds.isEmpty()) {
            LOGGER.warn("CROWN single-day: no courtScheduleId on hearingDays or bookedSlots for hearingId {}. Unchanged.", hearing.getId());
            return new EnrichmentResult(hearing.getHearingDays(), new ArrayList<>());
        }

        final List<CourtSchedule> sessions = fetchCourtSchedulesByIds(courtScheduleIds);

        if (isEmpty(sessions)) {
            LOGGER.warn("CROWN single-day: failed to fetch court schedules for hearingId {}. Returning unchanged.", hearing.getId());
            return new EnrichmentResult(hearing.getHearingDays(), new ArrayList<>());
        }

        final boolean allNonDraft = sessions.stream().noneMatch(CourtSchedule::isDraft);

        // If hearingDays is empty, materialise one from the fetched session (single-day = 1 session).
        // Otherwise preserve existing hearingDays and merge session data via sanity check.
        final List<HearingDay> preparedDays = isEmpty(hearing.getHearingDays())
                ? buildHearingDaysFromSingleDaySessions(sessions, hearing)
                : sanityCheckAndEnrichCrown(hearing.getHearingDays(), sessions, hearing.getId());

        if (!allNonDraft) {
            LOGGER.info("CROWN single-day: isDraft=true sessions for hearingId {}. Listing in court sessions for slot deduction, allocation decided by aggregate.", hearing.getId());
        }

        return listHearingSessionsAndExtractData(hearing.getId(), preparedDays, hearing.getBookingReference());
    }

    private List<String> collectSingleDayCourtScheduleIds(final HearingListingNeeds hearing) {
        final List<String> fromHearingDays = isEmpty(hearing.getHearingDays())
                ? Collections.emptyList()
                : hearing.getHearingDays().stream()
                        .filter(d -> nonNull(d.getCourtScheduleId()))
                        .map(d -> d.getCourtScheduleId().toString())
                        .toList();
        if (!fromHearingDays.isEmpty()) {
            return fromHearingDays;
        }
        return isEmpty(hearing.getBookedSlots())
                ? Collections.emptyList()
                : hearing.getBookedSlots().stream()
                        .map(RotaSlot::getCourtScheduleId)
                        .filter(id -> !isBlank(id))
                        .toList();
    }

    private List<HearingDay> buildHearingDaysFromSingleDaySessions(final List<CourtSchedule> sessions, final HearingListingNeeds hearing) {
        // For single-day we expect exactly one session. Duration resolution uses the same priority
        // as calculateAggregatedDuration: hearingDays → nonDefaultDays → bookedSlots → estimatedMinutes.
        // Previously this fell back to estimatedMinutes only, which meant CROWN adjournment / MCC
        // payloads (bookedSlots carrying courtScheduleId + duration, estimatedMinutes null/0) produced
        // a hearingDay with durationMinutes=0 that then propagated to the listHearingInCourtSessions
        // wire call and ultimately persisted 0 on allocated_listings.
        final int aggregatedDuration = calculateAggregatedDuration(hearing);
        final Integer estimatedMinutes = hearing.getEstimatedMinutes();
        final int estimatedFallback = estimatedMinutes != null ? estimatedMinutes : 0;
        final int fallbackDuration = aggregatedDuration > 0 ? aggregatedDuration : estimatedFallback;
        final List<RotaSlot> bookedSlots = hearing.getBookedSlots();
        return sessions.stream().limit(1).map(session -> {
            final ZonedDateTime sessionStartFallback = nonNull(session.getHearingStartTime())
                    ? ZonedDateTime.parse(session.getHearingStartTime())
                    : null;
            final ZonedDateTime startTime = isNotEmpty(bookedSlots)
                    ? bookedSlots.stream()
                            .filter(slot -> session.getCourtScheduleId().equals(slot.getCourtScheduleId()))
                            .map(RotaSlot::getStartTime)
                            .filter(t -> nonNull(t))
                            .findFirst()
                            .orElse(sessionStartFallback)
                    : sessionStartFallback;
            return HearingDay.hearingDay()
                    // A session resolved through the unconfirmed-booking endpoint does not always
                    // carry courtHouseId - unlike the search-by-id response, which always does. Fall
                    // back to the hearing's own court centre, which is where it is being listed
                    // anyway. Previously this was an unguarded fromString(null) -> NPE -> 500 on the
                    // whole listing request, while the courtRoomId line below was already guarded.
                    .withCourtCentreId(nonNull(session.getCourtHouseId())
                            ? fromString(session.getCourtHouseId())
                            : (nonNull(hearing.getCourtCentre()) ? hearing.getCourtCentre().getId() : null))
                    .withCourtScheduleId(fromString(session.getCourtScheduleId()))
                    .withCourtRoomId(session.isDraft() || isBlank(session.getCourtRoomId()) ? null : fromString(session.getCourtRoomId()))
                    .withStartTime(startTime)
                    .withHearingDate(session.getSessionDate())
                    .withDurationMinutes(fallbackDuration)
                    .withIsDraft(session.isDraft())
                    .build();
        }).toList();
    }

    private EnrichmentResult handleCrownMultiDayEnrichment(final HearingListingNeeds hearing, final int aggregatedDuration) {
        LOGGER.info("CROWN multi-day enrichment for hearingId: {}, aggregatedDuration: {}", hearing.getId(), aggregatedDuration);

        // Anchor off the first bookedSlot. For CROWN adjournment + MCC, courtScheduleId lives on
        // bookedSlots, not hearingDays. The scheduler expands from this anchor into N consecutive
        // sessions, each with its own courtScheduleId and sessionDate.
        final String anchorCourtScheduleId = isNotEmpty(hearing.getBookedSlots())
                ? hearing.getBookedSlots().get(0).getCourtScheduleId()
                : null;

        if (isBlank(anchorCourtScheduleId)) {
            LOGGER.error("CROWN multi-day: no bookedSlot courtScheduleId to anchor search for hearingId {}", hearing.getId());
            return new EnrichmentResult(hearing.getHearingDays(), new ArrayList<>());
        }

        // Use aggregatedDuration (bookedSlots / hearingDays / nonDefaultDays sum) not estimatedMinutes —
        // UI has been observed to submit a stale estimatedMinutes that would pick the wrong slot count.
        final RotaSlot anchorSlot = hearing.getBookedSlots().get(0);
        final String fallbackCourtCentreId = hearing.getCourtCentre() != null && hearing.getCourtCentre().getId() != null
                ? hearing.getCourtCentre().getId().toString()
                : "";
        final String anchorCourtCentreId = anchorSlot.getCourtCentreId() != null
                ? anchorSlot.getCourtCentreId()
                : fallbackCourtCentreId;
        final String fallbackHearingDate = isNotEmpty(hearing.getHearingDays()) && hearing.getHearingDays().get(0).getHearingDate() != null
                ? hearing.getHearingDays().get(0).getHearingDate().toString()
                : LocalDate.now().toString();
        final String anchorHearingDate = anchorSlot.getStartTime() != null
                ? anchorSlot.getStartTime().toLocalDate().toString()
                : fallbackHearingDate;
        final List<CourtSchedule> sessions = multiDaySearchAndBook(
                anchorCourtScheduleId,
                aggregatedDuration,
                hearing.getId().toString(),
                anchorCourtCentreId,
                anchorHearingDate);

        if (isEmpty(sessions)) {
            LOGGER.warn("CROWN multi-day: no consecutive sessions found for hearingId {}. Unallocated.", hearing.getId());
            return new EnrichmentResult(hearing.getHearingDays(), new ArrayList<>());
        }

        // Defensive: courtscheduler returned fewer sessions than the duration requires. This typically means
        // the anchor slot was not a true multi-day-capable (AD) session — often because the slot search that
        // produced the anchor omitted `isMultiday=true` / `courtSession=AD`. Log a clear warning so callers
        // can correct their slot-search parameters. We still emit whatever the scheduler gave us so the
        // mismatch surfaces in downstream assertions (caller expected N hearingDays, got M<N) rather than
        // silently succeeding with incorrect data.
        final int expectedDaysMinimum = (aggregatedDuration + HearingDurationEnrichmentService.MINUTES_IN_DAY - 1)
                / HearingDurationEnrichmentService.MINUTES_IN_DAY;
        if (sessions.size() < expectedDaysMinimum) {
            LOGGER.warn("CROWN multi-day: scheduler returned {} session(s) but duration {} requires at least {} day(s) for hearingId {}. Check hearing-slots search parameters (isMultiday=true, courtSession=AD) used to produce the anchor courtScheduleId {}.",
                    sessions.size(), aggregatedDuration, expectedDaysMinimum, hearing.getId(), anchorCourtScheduleId);
        }

        final List<HearingDay> expandedDays = buildHearingDaysFromMultiDaySessions(sessions, aggregatedDuration);

        final boolean allNonDraft = sessions.stream().noneMatch(CourtSchedule::isDraft);
        if (!allNonDraft) {
            LOGGER.info("CROWN multi-day: isDraft=true sessions for hearingId {}. Listing in court sessions for slot deduction, allocation decided by aggregate.", hearing.getId());
        }

        return listHearingSessionsAndExtractData(hearing.getId(), expandedDays, hearing.getBookingReference());
    }

    /**
     * CROWN list paths (list-court-hearing / list-next-hearings-v2) carry the bookingId courtscheduler
     * minted when the clerk picked the slot in {@code bookingReference} — the same identity magistrates
     * has always carried, not a court-schedule session id. Resolve it against courtscheduler
     * ({@code getCourtSchedulesByProvisionalBookingId}) and promote the resolved session onto a
     * bookedSlot (courtScheduleId + courtHouse/room/start) so the CourtSchedule-first flow can list and
     * allocate it.
     *
     * <p>If the bookingReference does not resolve to a session we fail fast with
     * {@link CrownFallbackInvalidRequestException} rather than silently listing the hearing unallocated.
     *
     * <p>No-op when there is no bookingReference, or a courtScheduleId is already present on
     * hearingDays/bookedSlots.
     */
    public HearingListingNeeds promoteCrownBookingReferenceToBookedSlot(final HearingListingNeeds hearing) {
        return promoteCrownBookingReferenceToBookedSlot(hearing, null);
    }

    /**
     * As {@link #promoteCrownBookingReferenceToBookedSlot(HearingListingNeeds)}, falling back to the
     * court schedule ids the command carries for the bookingReference when it no longer resolves -
     * the same fallback magistrates has in {@code handleProvisionalBookingCase}, for the same re-share.
     */
    public HearingListingNeeds promoteCrownBookingReferenceToBookedSlot(final HearingListingNeeds hearing,
                                                                       final JsonEnvelope envelope) {
        if (isNull(hearing.getBookingReference())
                || anyHearingDayHasCourtScheduleId(hearing)
                || hasBookedSlotsWithCourtScheduleId(hearing)) {
            return hearing;
        }

        final String bookingReference = hearing.getBookingReference().toString();

        // bookingReference is the bookingId courtscheduler minted when the clerk picked the slot, so it
        // resolves through the provisional booking endpoint - and ONLY that way. Crown once wrote a
        // courtScheduleId into this prompt and a second lookup used to read it that way too; both
        // writers are gone, so a reference that does not resolve as a booking is an error rather than
        // something to reinterpret. Magistrates has only ever carried a bookingId and resolves the
        // same single way.
        //
        // Only answers that actually belong to THIS booking are trusted: a bookingIds query matching
        // nothing of ours can still come back carrying somebody else's booking, and promoting that
        // would put an unrelated courtScheduleId on the bookedSlot and fail later with "Missing
        // courtScheduleIds", far harder to trace than an empty result. A session that does not name
        // its booking is trusted as-is, since older responses omit the field.
        List<CourtSchedule> sessions = courtSchedulerService.getCourtSchedulesByProvisionalBookingId(bookingReference)
                .stream()
                .filter(session -> isBlank(session.getBookingId()) || bookingReference.equals(session.getBookingId()))
                .toList();

        // A re-share deletes the previous next hearing and frees its slots before the recreated one
        // is listed, and freeing them removes the only rows that still tied this bookingReference to
        // its sessions. Progression resolved the same reference at the earlier share and replays its
        // own copy on the command; list against that rather than losing the hearing. These are ids
        // stored for THIS reference, not the reference reinterpreted as a courtScheduleId.
        if (isEmpty(sessions)) {
            final List<String> carriedIds = carriedCourtScheduleIdsFor(envelope, hearing.getBookingReference());
            if (isNotEmpty(carriedIds)) {
                LOGGER.info("CROWN bookingReference={} no longer resolves in courtscheduler for hearingId={}; "
                                + "listing against the {} courtScheduleId(s) carried on the command",
                        bookingReference, hearing.getId(), carriedIds.size());
                sessions = fetchCourtSchedulesByIds(carriedIds);
            }
        }

        if (isEmpty(sessions)) {
            LOGGER.error("{} bookingReference={} resolved to no booking for hearingId={} — the share "
                            + "succeeded for the clerk but this hearing will NOT be listed; it needs "
                            + "re-listing by hand",
                    CrownFallbackInvalidRequestException.LOG_MARKER, bookingReference, hearing.getId());
            throw new CrownFallbackInvalidRequestException(
                    "CROWN bookingReference " + bookingReference
                            + " resolved to no booking, for hearingId " + hearing.getId());
        }

        // Crown picks a single anchor session; multi-day is expanded downstream by
        // handleCrownMultiDayEnrichment from this slot, so the anchor must be the run's FIRST day.
        // Neither lookup guarantees order - the by-ids one has no ORDER BY and came back in id
        // order on STE15, anchoring a Mon-Wed run on Tuesday and listing it Tue-Thu - so take the
        // earliest session rather than the first returned.
        final CourtSchedule session = sessions.stream()
                .min(Comparator.comparing(CourtSchedule::getSessionDate,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .orElseThrow();
        final String courtScheduleId = session.getCourtScheduleId();
        final ZonedDateTime slotStartTime = nonNull(session.getHearingStartTime())
                ? ZonedDateTime.parse(session.getHearingStartTime())
                : hearing.getListedStartDateTime();
        if (isNull(slotStartTime)) {
            LOGGER.warn("CROWN list: session {} has no hearingStartTime and hearing {} has no listedStartDateTime; "
                    + "skipping bookedSlot promotion (startTime is mandatory on bookedSlots).", courtScheduleId, hearing.getId());
            return hearing;
        }
        final RotaSlot.Builder bookedSlot = RotaSlot.rotaSlot()
                .withCourtScheduleId(courtScheduleId)
                .withDuration(hearing.getEstimatedMinutes())
                .withStartTime(slotStartTime);
        if (nonNull(session.getCourtHouseId())) {
            bookedSlot.withCourtCentreId(session.getCourtHouseId());
        }
        if (!session.isDraft() && !isBlank(session.getCourtRoomId())) {
            bookedSlot.withRoomId(session.getCourtRoomId());
        }
        if (!isBlank(session.getOuCode())) {
            bookedSlot.withOucode(session.getOuCode());
        }

        LOGGER.info("CROWN list: resolved bookingReference {} to court schedule session (isDraft={}) for hearingId {}",
                courtScheduleId, session.isDraft(), hearing.getId());

        return HearingListingNeeds.hearingListingNeeds()
                .withValuesFrom(hearing)
                .withBookedSlots(List.of(bookedSlot.build()))
                .build();
    }

    private List<CourtSchedule> fetchCourtSchedulesByIds(final List<String> courtScheduleIds) {
        final Map<String, String> params = new HashMap<>();
        params.put(IDS_PARAM, String.join(",", courtScheduleIds));
        final Response response = hearingSlotsService.getCourtSchedulesById(params);

        if (response == null || !isSuccess(response)) {
            LOGGER.error("fetchCourtSchedulesByIds failed with status {}",
                    response == null ? "no response" : response.getStatus());
            return new ArrayList<>();
        }

        final JsonObject responseJson = objectToJsonObjectConverter.convert(response.getEntity());
        if (responseJson == null || responseJson.isEmpty()) {
            return new ArrayList<>();
        }

        final JsonArray schedulesArray = responseJson.getJsonArray(COURT_SCHEDULES);
        if (schedulesArray == null || schedulesArray.isEmpty()) {
            return new ArrayList<>();
        }

        final List<CourtSchedule> schedules = new ArrayList<>();
        for (int i = 0; i < schedulesArray.size(); i++) {
            final CourtSchedule cs = jsonObjectConverter.convert(schedulesArray.getJsonObject(i), CourtSchedule.class);
            schedules.add(cs);
        }
        return schedules;
    }

    private List<CourtSchedule> multiDaySearchAndBook(final String courtScheduleId, final Integer durationInMinutes, final String hearingId, final String courtCentreId, final String hearingDate) {
        return multiDaySearchAndBook(courtScheduleId, durationInMinutes, hearingId, courtCentreId, hearingDate, null, null, null);
    }

    /**
     * SPRDT-1273/1274: the update flow also transmits the requested window's {@code endDate}, the
     * command's main {@code courtRoomId} and the user-supplied {@code earliestHearingTime} so a
     * same-start resize on the courtscheduler side can book the tail days into the main courtroom
     * at the user's chosen time — existing per-day allocations (and their rooms) stay untouched. A
     * 422 with an errorCode (NO_AVAILABILITY listing the unavailable dates, INVALID_DATE_RANGE) is
     * a rejected extension and is surfaced to the caller as {@link CrownMultiDayExtensionException},
     * which the command API maps back to the UI.
     */
    @SuppressWarnings("java:S107")
    private List<CourtSchedule> multiDaySearchAndBook(final String courtScheduleId, final Integer durationInMinutes,
                                                      final String hearingId, final String courtCentreId,
                                                      final String hearingDate, final String endDate,
                                                      final String courtRoomId, final String earliestHearingTime) {
        final Map<String, String> params = new HashMap<>();
        params.put(COURT_SCHEDULE_ID, courtScheduleId);
        params.put(DURATION_MINUTES, String.valueOf(durationInMinutes));
        params.put(HEARING_ID, hearingId);
        params.put(COURT_CENTRE_ID, courtCentreId);
        params.put(HEARING_DATE, hearingDate);
        if (nonNull(endDate)) {
            params.put("endDate", endDate);
        }
        if (nonNull(courtRoomId)) {
            params.put(COURT_ROOM_ID, courtRoomId);
        }
        if (nonNull(earliestHearingTime)) {
            params.put("earliestHearingTime", earliestHearingTime);
        }
        final Response response = hearingSlotsService.multiDaySearchAndBook(params);

        if (response.getStatus() == HttpStatus.SC_UNPROCESSABLE_ENTITY) {
            final JsonObject errorBody = (response.hasEntity() && response.getEntity() instanceof JsonObject jsonBody)
                    ? jsonBody
                    : objectToJsonObjectConverter.convert(response.getEntity());
            final String errorCode = errorBody != null ? errorBody.getString("errorCode", null) : null;
            if (errorCode != null) {
                throw new CrownMultiDayExtensionException(response.getStatus(), errorBody,
                        "crown search-and-book resize rejected (" + errorCode + ") for hearingId " + hearingId);
            }
        }

        if (!isSuccess(response)) {
            LOGGER.error("multiDaySearchAndBook failed with status {} for hearingId {}", response.getStatus(), hearingId);
            return new ArrayList<>();
        }

        final JsonObject responseJson = objectToJsonObjectConverter.convert(response.getEntity());
        if (responseJson == null || responseJson.isEmpty()) {
            return new ArrayList<>();
        }

        final JsonArray schedulesArray = responseJson.getJsonArray("sessions");
        if (schedulesArray == null || schedulesArray.isEmpty()) {
            return new ArrayList<>();
        }

        final List<CourtSchedule> schedules = new ArrayList<>();
        for (int i = 0; i < schedulesArray.size(); i++) {
            final CourtSchedule cs = jsonObjectConverter.convert(schedulesArray.getJsonObject(i), CourtSchedule.class);
            schedules.add(cs);
        }
        return schedules;
    }

    private List<HearingDay> sanityCheckAndEnrichCrown(final List<HearingDay> hearingDays, final List<CourtSchedule> sessions, final UUID hearingId) {
        final Map<String, CourtSchedule> sessionsById = sessions.stream()
                .collect(Collectors.toMap(CourtSchedule::getCourtScheduleId, s -> s));

        return hearingDays.stream().map(hd -> {
            if (isNull(hd.getCourtScheduleId())) {
                return hd;
            }
            final CourtSchedule session = sessionsById.get(hd.getCourtScheduleId().toString());
            if (session == null) {
                LOGGER.error("CROWN sanity: no session for courtScheduleId {} hearingId {}", hd.getCourtScheduleId(), hearingId);
                return hd;
            }
            if (nonNull(hd.getHearingDate()) && !hd.getHearingDate().equals(session.getSessionDate())) {
                LOGGER.error("CROWN sanity: hearingDate={} but sessionDate={} for hearingId {}. Using scheduler value.",
                        hd.getHearingDate(), session.getSessionDate(), hearingId);
            }
            final HearingDay.Builder builder = HearingDay.hearingDay()
                    .withValuesFrom(hd)
                    .withHearingDate(session.getSessionDate())
                    .withIsDraft(session.isDraft());
            if (nonNull(session.getCourtHouseId())) {
                builder.withCourtCentreId(fromString(session.getCourtHouseId()));
            }
            if (session.isDraft()) {
                // Draft sessions: clear any inherited courtRoomId — room is not confirmed
                builder.withCourtRoomId(null);
            } else if (nonNull(session.getCourtRoomId())) {
                builder.withCourtRoomId(fromString(session.getCourtRoomId()));
            }
            if (nonNull(session.getHearingStartTime())) {
                builder.withStartTime(ZonedDateTime.parse(session.getHearingStartTime()));
            }
            return builder.build();
        }).toList();
    }

    /**
     * CROWN unallocation path: when any hearing day carries a {@code courtScheduleId} but no
     * {@code courtRoomId} the user has removed the room assignment. We release ALL existing
     * court-scheduler slots for this hearing and replace every hearing day with a draft
     * ({@code isDraft=true}) session at the same court centre.
     *
     * <p>Steps:
     * <ol>
     *   <li>DELETE /hearingslots/{hearingId} — release existing booked capacity.</li>
     *   <li>GET /hearingslots?status=DRAFT to find an anchor draft session with enough
     *       consecutive availability (multiday path triggered when duration &gt; 360 and
     *       jurisdiction=CROWN).</li>
     *   <li>GET /multidaysearchandbook to atomically book N consecutive draft sessions.</li>
     *   <li>Return the hearing with rebuilt hearing days pointing at the draft sessions.</li>
     * </ol>
     *
     * <p>On any failure the original hearing is returned unchanged so the aggregate can still
     * process the unallocation (the null-startTime guard in {@code assignHearingDaysV2} covers
     * the draft-day case).
     */
    public UpdateHearingForListing enrichUnallocationWithDraftSlots(final UpdateHearingForListing rawHearing,
                                                                     final JsonEnvelope envelope) {
        // Court-calendar CROWN updates carry session days in nonDefaultDays (hearingDays empty).
        // Normalise to hearingDays so all subsequent logic has a consistent view.
        final UpdateHearingForListing hearing = seedHearingDaysFromNonDefaultDaysIfEmpty(rawHearing);
        final UUID hearingId = hearing.getHearingId();
        LOGGER.info("[UNALLOC] CROWN unallocation for hearingId={}, hearingDays={}",
                hearingId, hearing.getHearingDays().size());

        // Step 1: Total duration. F4: honour the virtual block descriptor's TOTAL duration when
        // present — the frontend multi-day shape sends ONE virtual nonDefaultDay carrying the whole
        // block (e.g. 720 for a 2-day hearing), so counting seeded days (1 × 360) silently converted
        // the multiday hearing to single-day. Fall back to the larger of one court day per seeded day
        // and the seeded days' own durations.
        final int dayCount = hearing.getHearingDays().size();
        if (dayCount == 0) {
            LOGGER.warn("[UNALLOC] No hearing days for hearingId={}, returning unchanged", hearingId);
            return hearing;
        }
        final int seededDaysDuration = hearing.getHearingDays().stream()
                .mapToInt(d -> d.getDurationMinutes() != null ? d.getDurationMinutes() : HearingDurationEnrichmentService.MINUTES_IN_DAY)
                .sum();
        final int descriptorDuration = virtualAnchorNonDefaultDay(hearing)
                .map(NonDefaultDay::getDuration)
                .filter(java.util.Objects::nonNull)
                .orElse(0);
        final int totalDurationMinutes = Math.max(
                Math.max(dayCount * HearingDurationEnrichmentService.MINUTES_IN_DAY, seededDaysDuration),
                descriptorDuration);

        // Step 2: Resolve ouCode for the draft-session search
        final String ouCode;
        try {
            ouCode = getOrRetrieveOucode(hearing, envelope);
        } catch (final Exception e) {
            LOGGER.warn("[UNALLOC] Could not resolve ouCode for courtCentreId={} hearingId={} — returning unchanged",
                    hearing.getCourtCentreId(), hearingId, e);
            return hearing;
        }
        if (isBlank(ouCode)) {
            LOGGER.warn("[UNALLOC] Empty ouCode for hearingId={}, returning unchanged", hearingId);
            return hearing;
        }

        // Step 3: Find a draft anchor session with consecutive availability. F6: do NOT release the
        // hearing's existing slots up front — booking (crown search-and-book move leg) releases the
        // old allocation only once a new run is confirmed. The explicit release is a FALLBACK for
        // when the anchor search cannot see past the hearing's own booked capacity.
        final LocalDate startDate = extractFirstHearingDate(hearing);
        if (startDate == null) {
            LOGGER.warn("[UNALLOC] Cannot derive startDate for hearingId={}, returning unchanged", hearingId);
            return hearing;
        }
        String anchorCourtScheduleId = findDraftAnchorSession(ouCode, startDate, totalDurationMinutes);
        if (isBlank(anchorCourtScheduleId)) {
            LOGGER.info("[UNALLOC] No draft anchor found for hearingId={} before releasing own slots — releasing and retrying", hearingId);
            try {
                hearingSlotsService.delete(hearingId);
                LOGGER.info("[UNALLOC] Released court-scheduler slots for hearingId={}", hearingId);
            } catch (final Exception e) {
                LOGGER.warn("[UNALLOC] Could not release slots for hearingId={} — continuing", hearingId, e);
            }
            anchorCourtScheduleId = findDraftAnchorSession(ouCode, startDate, totalDurationMinutes);
        }
        if (isBlank(anchorCourtScheduleId)) {
            LOGGER.warn("[UNALLOC] No draft anchor found for hearingId={} (ouCode={}, start={}, duration={}) — returning unchanged",
                    hearingId, ouCode, startDate, totalDurationMinutes);
            return hearing;
        }

        // Step 4: Atomically book N consecutive draft sessions via multiday search-and-book
        // courtCentreId falls back to the hearing's own selected court centre, never to a
        // court-schedule id (mirrors the fallback in handleCrownMultiDayEnrichment).
        final String fallbackCourtCentreId = hearing.getSelectedCourtCentre() != null && hearing.getSelectedCourtCentre().getId() != null
                ? hearing.getSelectedCourtCentre().getId().toString()
                : "";
        final String courtCentreId = hearing.getCourtCentreId() != null
                ? hearing.getCourtCentreId().toString()
                : fallbackCourtCentreId;

        final List<CourtSchedule> draftSessions = multiDaySearchAndBook(
                anchorCourtScheduleId, totalDurationMinutes, hearingId.toString(), courtCentreId, startDate.toString());
        if (isEmpty(draftSessions)) {
            LOGGER.warn("[UNALLOC] multiDaySearchAndBook returned no sessions for hearingId={} — returning unchanged", hearingId);
            return hearing;
        }

        // Step 6: Build one hearing day per draft session.
        // Resolve the court centre UUID once, reusing the same fallback chain that was
        // already used for the multiDaySearchAndBook call (courtCentreId > selectedCourtCentre.id).
        // Draft sessions from the scheduler carry no courtHouseId, so we always need this fallback.
        final UUID resolvedCourtCentreId = !isBlank(courtCentreId) ? fromString(courtCentreId) : null;
        final int durationPerDay = totalDurationMinutes / draftSessions.size();
        final List<HearingDay> draftHearingDays = draftSessions.stream().map(session ->
                HearingDay.hearingDay()
                        .withCourtScheduleId(fromString(session.getCourtScheduleId()))
                        .withCourtCentreId(nonNull(session.getCourtHouseId())
                                ? fromString(session.getCourtHouseId())
                                : resolvedCourtCentreId)
                        .withHearingDate(session.getSessionDate())
                        .withDurationMinutes(durationPerDay)
                        .withIsDraft(true)
                        // courtRoomId is intentionally null — draft sessions have no confirmed room
                        .build()
        ).toList();

        LOGGER.info("[UNALLOC] Assigned {} draft session(s) for hearingId={}", draftSessions.size(), hearingId);

        return UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(hearing)
                .withHearingDays(draftHearingDays)
                .build();
    }

    /**
     * Calls GET /hearingslots?status=DRAFT to find an anchor court-schedule session that has
     * {@code totalDurationMinutes / MINUTES_IN_DAY} consecutive draft sessions available.
     * The multiday search path on the court-scheduler side activates when
     * {@code jurisdiction=CROWN} and {@code duration > MINUTES_IN_DAY}.
     *
     * @return the {@code courtScheduleId} of the anchor session, or {@code null} if none found.
     */
    private String findDraftAnchorSession(final String ouCode,
                                           final LocalDate startDate,
                                           final int totalDurationMinutes) {
        final Map<String, String> params = new HashMap<>();
        params.put(OU_CODE, ouCode);
        params.put(SESSION_START_DATE, startDate.toString());
        params.put(SESSION_END_DATE, startDate.plusMonths(6).toString());
        params.put("status", "DRAFT");
        params.put(JURISDICTION, CROWN_JURISDICTION);
        params.put(COURT_SESSION, "AD");
        params.put(PANEL, "ADULT");
        params.put(DURATION_MINUTES, String.valueOf(totalDurationMinutes));
        params.put(PAGE_SIZE, "1");
        params.put(PAGE_NUMBER, "1");

        final Response response = hearingSlotsService.search(params);
        if (!isSuccess(response)) {
            LOGGER.error("[UNALLOC] Draft slot search failed with HTTP {} for ouCode={}", response.getStatus(), ouCode);
            return null;
        }

        final JsonObject responseJson = objectToJsonObjectConverter.convert(response.getEntity());
        if (responseJson == null || responseJson.isEmpty()) {
            return null;
        }

        final JsonArray slots = responseJson.getJsonArray(HEARING_SLOTS);
        if (slots == null || slots.isEmpty()) {
            LOGGER.info("[UNALLOC] No draft anchor sessions for ouCode={}, start={}, duration={}", ouCode, startDate, totalDurationMinutes);
            return null;
        }

        final String courtScheduleId = slots.getJsonObject(0).getString(COURT_SCHEDULE_ID, null);
        LOGGER.info("[UNALLOC] Draft anchor courtScheduleId={} for ouCode={}", courtScheduleId, ouCode);
        return courtScheduleId;
    }

    /**
     * SPRDT-1273: the raw (no-courtScheduleId) multiday CROWN update no longer talks to the retired
     * extend-multiday-hearing endpoint. It flows through the same {@code enrichCrownUpdateHearing}
     * core as the anchored update — crown.search.and.book decides fresh-book / extend / shrink /
     * move from the hearing's own allocation state, and its 422 rejections (NO_AVAILABILITY with
     * the unavailable dates) propagate as {@link CrownMultiDayExtensionException} exactly as the
     * old endpoint's did.
     */
    public UpdateHearingForListing handleCrownMultiDayExtension(final UpdateHearingForListing hearing) {
        LOGGER.info("CROWN raw multiday update for hearingId={}, startDate={}, endDate={} — routing through crown.search.and.book",
                hearing.getHearingId(), hearing.getStartDate(), hearing.getEndDate());
        return enrichCrownUpdateHearing(hearing);
    }

    private List<HearingDay> buildHearingDaysFromMultiDaySessions(final List<CourtSchedule> sessions, final int aggregatedDuration) {
        final int daysNeeded = sessions.size();
        final int durationPerDay = aggregatedDuration / daysNeeded;

        return sessions.stream().map(session -> {
            final HearingDay.Builder builder = HearingDay.hearingDay()
                    .withCourtCentreId(fromString(session.getCourtHouseId()))
                    .withCourtScheduleId(fromString(session.getCourtScheduleId()))
                    .withStartTime(nonNull(session.getSessionStartTime()) ? session.getSessionStartTime().toInstant().atZone(ZoneOffset.UTC) : null)
                    .withHearingDate(session.getSessionDate())
                    .withDurationMinutes(durationPerDay)
                    .withIsDraft(session.isDraft());
            if (nonNull(session.getCourtRoomId())) {
                builder.withCourtRoomId(fromString(session.getCourtRoomId()));
            }
            return builder.build();
        }).toList();
    }

    private List<HearingDay> generateHearingDaysFromCourtSchedule(final List<HearingDay> hearingDays, final List<CourtSchedule> courtScheduleList, final HearingListingNeeds hearing) {
        final List<HearingDay> hearingDaysUpdatedByCourtSchedules = new ArrayList<>();
        final Map<LocalDate, HearingDay> hearingDaysMapByDate = hearingDays.stream().collect(Collectors.toMap(HearingDay::getHearingDate, HearingDay -> HearingDay));
        courtScheduleList.forEach(cs -> {
            final HearingDay existingDay = hearingDaysMapByDate.get(cs.getSessionDate());
            if (existingDay != null) {
                hearingDaysUpdatedByCourtSchedules.add(HearingDay.hearingDay()
                        .withValuesFrom(existingDay)
                        .withCourtScheduleId(fromString(cs.getCourtScheduleId()))
                        .withCourtRoomId(fromString(cs.getCourtRoomId()))
                        .withStartTime(resolveBookedStartTime(cs, existingDay, hearing))
                        .build());
            } else {
                hearingDaysUpdatedByCourtSchedules.add(HearingDay.hearingDay()
                        .withCourtCentreId(fromString(cs.getCourtHouseId()))
                        .withCourtScheduleId(fromString(cs.getCourtScheduleId()))
                        .withCourtRoomId(fromString(cs.getCourtRoomId()))
                        .withStartTime(resolveBookedStartTime(cs, null, hearing))
                        .withHearingDate(cs.getSessionDate())
                        .withDurationMinutes(hearing.getEstimatedMinutes())
                        .build());
            }
        });
        return hearingDaysUpdatedByCourtSchedules;
    }

    /**
     * The time of day this hearing day should be listed at.
     *
     * <p>{@code hearingStartTime} is the clerk's own pick and is the only right answer, but it is
     * a property of the booking, not of the session: the unconfirmed-booking endpoint reads it off
     * the reservation row, and the search-by-id endpoint - which has no booking to read - never
     * returns it. So the field is populated when a bookingReference still resolves and null when
     * handleProvisionalBookingCase has had to fall back to resolving the sessions by id, which is
     * exactly the case a re-share produces. This used to be an unguarded
     * {@code ZonedDateTime.parse}, so that case was an NPE rather than a listing.
     *
     * <p>Falls back to the time the hearing day already carries (set from the result's own next
     * hearing details, before this enrichment runs), then to the session's start. Both are
     * approximations of a time the clerk chose and no longer survives anywhere, so the fallback is
     * logged: the hearing is listed, on the right day in the right room, but its start time is
     * derived rather than the booked one.
     */
    private ZonedDateTime resolveBookedStartTime(final CourtSchedule cs, final HearingDay existingDay, final HearingListingNeeds hearing) {
        if (nonNull(cs.getHearingStartTime())) {
            return ZonedDateTime.parse(cs.getHearingStartTime());
        }
        if (nonNull(existingDay) && nonNull(existingDay.getStartTime())) {
            LOGGER.warn("session {} carries no hearingStartTime for hearingId {}; listing it at the "
                            + "hearing day's own start time - the booked start time did not survive",
                    cs.getCourtScheduleId(), hearing.getId());
            return existingDay.getStartTime();
        }
        if (nonNull(cs.getSessionStartTime())) {
            LOGGER.warn("session {} carries no hearingStartTime for hearingId {} and the hearing day has "
                            + "no start time either; listing it at the session start",
                    cs.getCourtScheduleId(), hearing.getId());
            return cs.getSessionStartTime().toInstant().atZone(ZoneOffset.UTC);
        }
        LOGGER.warn("session {} carries no start time of any kind for hearingId {}; listing it without one",
                cs.getCourtScheduleId(), hearing.getId());
        return null;
    }

    /**
     * Checks if the input hearing has courtScheduleId on hearingDays or bookedSlots.
     * Used by the orchestrator to decide enrichment order for CROWN.
     */
    public static boolean hasCourtScheduleIdOnInput(final HearingListingNeeds hearing) {
        final boolean onHearingDays = !isEmpty(hearing.getHearingDays())
                && hearing.getHearingDays().stream().anyMatch(d -> nonNull(d.getCourtScheduleId()));
        final boolean onBookedSlots = isNotEmpty(hearing.getBookedSlots())
                && hearing.getBookedSlots().stream().anyMatch(s -> !isBlank(s.getCourtScheduleId()));
        return onHearingDays || onBookedSlots;
    }

    static boolean needsCourtScheduleEnrichment(final HearingListingNeeds hearing) {
        if (JurisdictionType.MAGISTRATES.equals(hearing.getJurisdictionType())) {
            return !isEmpty(hearing.getNonDefaultDays()) || nonNull(hearing.getBookingReference())
                    || nonNull(hearing.getBookedSlots()) || isCandidateForAllocation(hearing);
        }
        if (JurisdictionType.CROWN.equals(hearing.getJurisdictionType())) {
            return isCrownFixedDateWithCourtScheduleId(hearing)
                    || (isNull(hearing.getWeekCommencingDate()) && isCandidateForAllocation(hearing));
        }
        return false;
    }

    /**
     * Calculates the total duration for the CROWN multi-day vs single-day decision.
     * Priority: hearingDays durationMinutes → nonDefaultDays duration → bookedSlots duration → estimatedMinutes → 0.
     * bookedSlots sits above estimatedMinutes because for CROWN adjournment / MCC the bookedSlots
     * are the authoritative booked window whereas estimatedMinutes can be 0 or a per-offence value.
     */
    static int calculateAggregatedDuration(final HearingListingNeeds hearing) {
        if (isNotEmpty(hearing.getHearingDays())) {
            return hearing.getHearingDays().stream()
                    .mapToInt(d -> d.getDurationMinutes() != null ? d.getDurationMinutes() : 0)
                    .sum();
        }
        if (isNotEmpty(hearing.getNonDefaultDays())) {
            return hearing.getNonDefaultDays().stream()
                    .mapToInt(d -> d.getDuration() != null ? d.getDuration() : 0)
                    .sum();
        }
        if (isNotEmpty(hearing.getBookedSlots())) {
            final int bookedSlotsTotal = hearing.getBookedSlots().stream()
                    .mapToInt(s -> s.getDuration() != null ? s.getDuration() : 0)
                    .sum();
            if (bookedSlotsTotal > 0) {
                return bookedSlotsTotal;
            }
        }
        return hearing.getEstimatedMinutes() != null ? hearing.getEstimatedMinutes() : 0;
    }

    static int calculateAggregatedDuration(final UpdateHearingForListing hearing) {
        if (isNotEmpty(hearing.getHearingDays())) {
            return hearing.getHearingDays().stream()
                    .mapToInt(d -> d.getDurationMinutes() != null ? d.getDurationMinutes() : 0)
                    .sum();
        }
        if (isNotEmpty(hearing.getNonDefaultDays())) {
            return hearing.getNonDefaultDays().stream()
                    .mapToInt(d -> d.getDuration() != null ? d.getDuration() : 0)
                    .sum();
        }
        return 0;
    }

    private static boolean isCrownFixedDateWithCourtScheduleId(final HearingListingNeeds hearing) {
        if (nonNull(hearing.getWeekCommencingDate())) {
            return false;
        }
        return !isEmpty(hearing.getHearingDays())
                && hearing.getHearingDays().stream().anyMatch(d -> nonNull(d.getCourtScheduleId()));
    }


    protected HearingSlotSearchResponse searchAndBookSlots(final String hearingId,
                                                           final String ouCode,
                                                           final String hearingSessionDate,
                                                           final String courtRoomId,
                                                           final String hearingSessionDateSearchCutOff,
                                                           final String hearingStartTime,
                                                           final Integer durationInMinutes,
                                                           final boolean isPolice) {
        LOGGER.info("searchAndBookSlots hearingId : {}, ouCode : {}, hearingSessionDate : {}, courtRoomId : {}, hearingSessionDateSearchCutOff : {}, hearingStartTime : {}, durationInMinutes : {}",
                hearingId, ouCode, hearingSessionDate, courtRoomId, hearingSessionDateSearchCutOff, hearingStartTime, durationInMinutes);

        final Map<String, String> queryParams = new HashMap<>();
        //mandatory params
        queryParams.put(HEARING_ID, hearingId);
        queryParams.put(COURT_CENTRE_ID, ouCode);
        queryParams.put(HEARING_DATE, hearingSessionDate);
        queryParams.put(IS_POLICE, String.valueOf(isPolice));
        queryParams.put(DURATION_MINUTES, String.valueOf(durationInMinutes));
        //optional params
        if (nonNull(courtRoomId)) queryParams.put(COURT_ROOM_ID, courtRoomId);
        if (nonNull(hearingSessionDateSearchCutOff))
            queryParams.put(HEARING_SESSION_DATE_CUT_OFF, hearingSessionDateSearchCutOff);
        if (nonNull(hearingStartTime) && !hearingStartTime.isEmpty())
            queryParams.put(HEARING_START_TIME, hearingStartTime);

        final Response searchAndBookResponse = hearingSlotsService.searchBookSlots(queryParams);

        if (HttpStatus.SC_OK == searchAndBookResponse.getStatus()) {
            final JsonObject responseJson = objectToJsonObjectConverter.convert(searchAndBookResponse.getEntity());
            if (responseJson == null || responseJson.isEmpty()) {
                LOGGER.error("searchAndBookResponse from listingCourtScheduler returned an empty response for params : {} ", queryParams);
                return null;
            }
            final String bookedHearingId = responseJson.containsKey(HEARING_ID) && !responseJson.isNull(HEARING_ID)
                    ? responseJson.getString(HEARING_ID) : null;
            final JsonArray sessionsArray = responseJson.getJsonArray("sessions");
            if (sessionsArray == null || sessionsArray.isEmpty()) {
                LOGGER.error("searchAndBookResponse from listingCourtScheduler returned no sessions for params : {} ", queryParams);
                return null;
            }
            final JsonObject sessionJson = sessionsArray.getJsonObject(0);
            final String bookedCourtScheduleId = sessionJson.containsKey(COURT_SCHEDULE_ID) && !sessionJson.isNull(COURT_SCHEDULE_ID)
                    ? sessionJson.getString(COURT_SCHEDULE_ID) : null;
            final String bookedCourtRoomId = sessionJson.containsKey(COURT_ROOM_ID) && !sessionJson.isNull(COURT_ROOM_ID)
                    ? sessionJson.getString(COURT_ROOM_ID) : null;
            // Wire emits SESSION_START_TIME (CourtSchedule.sessionStartTime) for the booked session
            final String bookedSessionStartTime = sessionJson.containsKey(SESSION_START_TIME) && !sessionJson.isNull(SESSION_START_TIME)
                    ? sessionJson.getString(SESSION_START_TIME) : null;
            // Duration is not in the CourtSchedule element; use durationInMinutes from the request
            final Integer duration = durationInMinutes;
            // Wire emits "draft" (Jackson strips is- from isDraft getter)
            final Boolean isDraft;
            if (sessionJson.containsKey("draft")) {
                isDraft = sessionJson.getBoolean("draft");
            } else if (sessionJson.containsKey(IS_DRAFT)) {
                isDraft = sessionJson.getBoolean(IS_DRAFT);
            } else {
                isDraft = Boolean.FALSE;
            }

            // Extract judiciaries if present
            List<JudicialRole> judiciaries = new ArrayList<>();
            if (sessionJson.containsKey(JUDICIARIES)) {
                final JsonArray judiciariesArray = sessionJson.getJsonArray(JUDICIARIES);
                if (judiciariesArray != null && !judiciariesArray.isEmpty()) {
                    for (int i = 0; i < judiciariesArray.size(); i++) {
                        JsonObject judicialRoleJson = judiciariesArray.getJsonObject(i);
                        JudicialRole judicialRole = buildJudicialRoleFromJson(judicialRoleJson);
                        judiciaries.add(judicialRole);
                    }
                }
            }

            return new HearingSlotSearchResponse(bookedHearingId, bookedCourtScheduleId, bookedCourtRoomId, bookedSessionStartTime, duration, judiciaries, isDraft);
        }

        String responsePayload = "";
        if (searchAndBookResponse.hasEntity()) {
            responsePayload = searchAndBookResponse.getEntity().toString();
        }
        LOGGER.error("searchAndBookResponse from listingCourtScheduler returned an error : {} with status {}", responsePayload, searchAndBookResponse.getStatus());
        return null;
    }

    //This should be called only if you're sure you will get a session.(There's a UI validation)
    private HearingSlotSearchResponse getFirstAvailableSlot(final UpdateHearingForListing updateHearingForListing, final HearingDay hearingDay, final JsonEnvelope envelope, final boolean isMultiDay) {
        LOGGER.info("getFirstAvailableSlot for hearingDay: {}", hearingDay.getHearingDate());
        final Map<String, String> queryParams = new HashMap<>();
        if (isMultiDay){
            queryParams.put(COURT_SESSION, "AD");
            queryParams.put("isSlotBased", Boolean.FALSE.toString());
        } else {
            queryParams.put(HEARING_START_TIME, hearingDay.getStartTime().toString());
        }
        queryParams.put(COURT_ROOM_ID, hearingDay.getCourtRoomId().toString());
        queryParams.put(OU_CODE, getOrRetrieveOucode(updateHearingForListing, envelope));
        queryParams.put(SESSION_START_DATE, hearingDay.getHearingDate().toString());
        queryParams.put(SESSION_END_DATE, hearingDay.getHearingDate().toString());
        queryParams.put(PANEL, "ADULT,YOUTH");
        queryParams.put(JURISDICTION, updateHearingForListing.getJurisdictionType().toString());
        queryParams.put("showOverbookedSlots",Boolean.TRUE.toString());
        queryParams.put(PAGE_NUMBER, "1");
        queryParams.put(PAGE_SIZE, "1");

        final Response searchResponse = hearingSlotsService.search(queryParams);

        if (isSuccess(searchResponse)) {
            final JsonObject responseJson = objectToJsonObjectConverter.convert(searchResponse.getEntity());
            if (responseJson == null || responseJson.isEmpty()) {
                LOGGER.error("Search response returned empty for params: {}", queryParams);
                throw new IllegalStateException("No available slots found for the given criteria");
            }

            // Assuming the response has an array of slots, take the first one
            final JsonArray slotsArray = responseJson.getJsonArray(HEARING_SLOTS);
            if (slotsArray == null || slotsArray.isEmpty()) {
                LOGGER.error("No slots found in response for params: {}", queryParams);
                throw new IllegalStateException("No available slots found for the given criteria");
            }

            final JsonObject firstSlot = slotsArray.getJsonObject(0);
            final String courtScheduleId = firstSlot.getString(COURT_SCHEDULE_ID);
            final String courtRoomId = firstSlot.getString(COURT_ROOM_ID);
            final String sessionStartTime = firstSlot.getString(SESSION_START_TIME);

            // Extract judiciaries if present
            List<JudicialRole> judiciaries = new ArrayList<>();
            if (responseJson.containsKey(JUDICIARIES)) {
                final JsonArray judiciariesArray = responseJson.getJsonArray(JUDICIARIES);
                if (judiciariesArray != null && !judiciariesArray.isEmpty()) {
                    for (int i = 0; i < judiciariesArray.size(); i++) {
                        JsonObject judicialRoleJson = judiciariesArray.getJsonObject(i);
                        JudicialRole judicialRole = buildJudicialRoleFromJson(judicialRoleJson);
                        judiciaries.add(judicialRole);
                    }
                }
            }

            final Boolean isDraft = firstSlot.containsKey(IS_DRAFT) && firstSlot.getBoolean(IS_DRAFT);

            return new HearingSlotSearchResponse(null, courtScheduleId, courtRoomId, sessionStartTime, hearingDay.getDurationMinutes(), judiciaries, isDraft);
        } else {
            String responsePayload = "";
            if (searchResponse.hasEntity()) {
                responsePayload = searchResponse.getEntity().toString();
            }
            LOGGER.error("Search available slots failed with status: {} and response: {}", searchResponse.getStatus(), responsePayload);
            throw new IllegalStateException("Failed to search available slots");
        }
    }

    private String getOrRetrieveOucode(final UpdateHearingForListing updateHearingForListing, final JsonEnvelope envelope) {
        return nonNull(updateHearingForListing.getSelectedCourtCentre()) ? updateHearingForListing.getSelectedCourtCentre().getOuCode() : courtCentreFactory.getCourtCentre(updateHearingForListing.getCourtCentreId(), envelope).getOucode();
    }

    private HearingDay populateHearingDaysByHearingSlotSearch(final HearingDay hearingDay, final HearingSlotSearchResponse hearingSlotSearchResponse) {
        final ZonedDateTime startTime = nonNull(hearingDay.getStartTime()) ? hearingDay.getStartTime() : ZonedDateTime.parse(hearingSlotSearchResponse.sessionStartTime()).withZoneSameInstant(ZoneOffset.UTC);
        final Integer duration = hearingDay.getDurationMinutes();
        final ZonedDateTime endTime = startTime.plusMinutes(duration);

        return HearingDay.hearingDay()
                .withValuesFrom(hearingDay)
                .withCourtRoomId(fromString(hearingSlotSearchResponse.courtRoomId()))
                .withCourtScheduleId(fromString(hearingSlotSearchResponse.courtScheduleId()))
                .withStartTime(startTime)
                .withDurationMinutes(duration)
                .withEndTime(endTime)
                .withIsDraft(hearingSlotSearchResponse.isDraft())
                .build();
    }

    private List<HearingDay> combineSearchAndBookResponseAndListResponse(final Response response, final List<HearingDay> requestedHearingDays) {
        final List<HearingDay> newlyPopulatedHearingDays = new ArrayList<>();
        final List<ListUpdateHearing> listUpdateHearings = new ArrayList<>();
        if (!isSuccess(response)) {
            throw new RuntimeException("Cannot combine SearchAndBookResponseAndListResponse because search & list call failed with status %s ".formatted(response.getStatus()));
        }
        final JsonObject responseJson = objectToJsonObjectConverter.convert(response.getEntity());

        final JsonArray listUpdateHearingResponse = responseJson != null
                ? responseJson.getJsonArray("hearings")
                : null;
        if (isNotEmpty(listUpdateHearingResponse)) {
            for (int i = 0; i < listUpdateHearingResponse.size(); i++) {
                ListUpdateHearing listUpdateHearing = jsonObjectConverter.
                        convert(listUpdateHearingResponse.getJsonObject(i), ListUpdateHearing.class);
                listUpdateHearings.add(listUpdateHearing);
            }
        } else {
            LOGGER.error("listUpdateHearingResponse from listingCourtScheduler returned an invalid response Error : {}", responseJson);
        }
        /** for each record in requestedHearingDays
         try to find a match in listResults by courtscheduleid,
         if you have a missing courtscheduleId then log and throw an error
         otherwise populate HearingDay and add to newlyPopulatedHearingDays*/
        Map<String, ListUpdateHearing> listUpdateHearingMap = listUpdateHearings.stream()
                .collect(Collectors.toMap(
                        ListUpdateHearing::getCourtScheduleId,
                        hearing -> hearing
                ));

        // Check if all requested courtScheduleIds are present
        List<String> missingCourtScheduleIds = new ArrayList<>();
        for (HearingDay requestedHearingDay : requestedHearingDays) {
            String courtScheduleId = requestedHearingDay.getCourtScheduleId().toString();
            if (!listUpdateHearingMap.containsKey(courtScheduleId)) {
                missingCourtScheduleIds.add(courtScheduleId);
            }
        }

        // If any courtScheduleIds are missing, log and throw error with all missing IDs
        if (isNotEmpty(missingCourtScheduleIds)) {
            LOGGER.error("Missing courtScheduleIds in listUpdateHearings: {}", missingCourtScheduleIds);
            throw new IllegalStateException("Missing courtScheduleIds in listUpdateHearings: " + missingCourtScheduleIds);
        }

        // All courtScheduleIds are present, now populate the HearingDay objects
        for (HearingDay requestedHearingDay : requestedHearingDays) {
            String courtScheduleId = requestedHearingDay.getCourtScheduleId().toString();
            ListUpdateHearing matchingHearing = listUpdateHearingMap.get(courtScheduleId);
            final ZonedDateTime startTime = ZonedDateTime.parse(matchingHearing.getHearingStartTime()).withZoneSameInstant(ZoneOffset.UTC);

            newlyPopulatedHearingDays.add(HearingDay.hearingDay()
                    .withValuesFrom(requestedHearingDay)
                    .withCourtScheduleId(fromString(matchingHearing.getCourtScheduleId()))
                    .withStartTime(startTime)
                    .withDurationMinutes(matchingHearing.getDuration())
                    .withEndTime(startTime.plusMinutes(matchingHearing.getDuration()))
                    .build());
        }

        return newlyPopulatedHearingDays;
    }

    private static boolean isSuccess(final Response response) {
        return HttpStatus.SC_ACCEPTED == response.getStatus() || HttpStatus.SC_OK == response.getStatus();
    }

    static List<RotaSlot> populateBookedSlots(final List<RotaSlot> bookedSlots, final List<HearingDay> hearingDays) {
        List<RotaSlot> newlyPopulatedRotaSlots = new ArrayList<>();
        for (RotaSlot listUpdateHearing : bookedSlots) {
            for (HearingDay hearingDay : hearingDays) {
                final boolean centreMatch = nonNull(listUpdateHearing.getCourtCentreId()) && nonNull(hearingDay.getCourtCentreId())
                        && listUpdateHearing.getCourtCentreId().equals(hearingDay.getCourtCentreId().toString());
                final boolean roomMatch = isNull(listUpdateHearing.getRoomId()) || isNull(hearingDay.getCourtRoomId())
                        || listUpdateHearing.getRoomId().equals(hearingDay.getCourtRoomId().toString());
                final boolean timeMatch = nonNull(listUpdateHearing.getStartTime()) && nonNull(hearingDay.getStartTime())
                        && listUpdateHearing.getStartTime().isEqual(hearingDay.getStartTime());
                final boolean durationMatch = nonNull(listUpdateHearing.getDuration()) && nonNull(hearingDay.getDurationMinutes())
                        && listUpdateHearing.getDuration().equals(hearingDay.getDurationMinutes());
                if (centreMatch && roomMatch && timeMatch && durationMatch) {
                    RotaSlot.Builder slotBuilder = RotaSlot.rotaSlot()
                            .withValuesFrom(listUpdateHearing)
                            .withCourtScheduleId(nonNull(hearingDay.getCourtScheduleId()) ? hearingDay.getCourtScheduleId().toString() : listUpdateHearing.getCourtScheduleId())
                            .withStartTime(hearingDay.getStartTime())
                            .withDuration(hearingDay.getDurationMinutes());
                    if (nonNull(hearingDay.getCourtRoomId())) {
                        slotBuilder.withRoomId(hearingDay.getCourtRoomId().toString());
                    }
                    newlyPopulatedRotaSlots.add(slotBuilder.build());
                }
            }
        }
        return newlyPopulatedRotaSlots;
    }

    /**
     * Common method to list hearing sessions and extract enrichment data
     */
    private EnrichmentResult listHearingSessionsAndExtractData(final UUID hearingId, final List<HearingDay> hearingDays, final UUID bookingReference) {
        final JsonArray courtScheduleIds = slotsToJsonStringConverter.convertHearingDaysToCourtScheduleIdsJson(hearingDays);
        final JsonObject updateSlotsPayload = getUpdateSlotsPayload(hearingId, courtScheduleIds, bookingReference);
        final Response response = hearingSlotsService.listHearingInCourtSessions(updateSlotsPayload);

        final List<HearingDay> enrichedHearingDays = combineSearchAndBookResponseAndListResponse(response, hearingDays);
        final List<JudicialRole> enrichedJudiciaries = populateJudiciaryInfoFromSlots(response);

        return new EnrichmentResult(enrichedHearingDays, enrichedJudiciaries);
    }

    /**
     * Lists a booked CROWN block and returns the enrichment of its SITTING days only.
     *
     * <p>list.hearings-in-sessions REPLACES the hearing's whole allocation on courtscheduler with the
     * sessions it is sent. A session booked on a non-sitting date is therefore listed as well, at
     * {@code nonSittingDayMinutes}, and only then dropped from the result: left out, its booking was
     * released, and a later update that removes the non-sitting day found the block's end unchanged
     * and could not bring the day back (STE ccm-22 hearing 78460625).</p>
     */
    private EnrichmentResult listSittingDaysKeepingNonSittingBookings(final UUID hearingId,
                                                                      final List<HearingDay> sittingDays,
                                                                      final List<CourtSchedule> bookedSessions,
                                                                      final List<CourtSchedule> sittingSessions,
                                                                      final int nonSittingDayMinutes) {
        final Set<String> sittingIds = sittingSessions.stream()
                .map(CourtSchedule::getCourtScheduleId)
                .collect(Collectors.toSet());
        final List<HearingDay> nonSittingHolds = bookedSessions.stream()
                .filter(session -> !sittingIds.contains(session.getCourtScheduleId()))
                .map(session -> HearingDay.hearingDay()
                        .withCourtScheduleId(fromString(session.getCourtScheduleId()))
                        .withStartTime(nonNull(session.getHearingStartTime()) ? ZonedDateTime.parse(session.getHearingStartTime()) : null)
                        .withHearingDate(session.getSessionDate())
                        .withDurationMinutes(nonSittingDayMinutes)
                        .withIsDraft(session.isDraft())
                        .build())
                .toList();
        if (nonSittingHolds.isEmpty()) {
            return listHearingSessionsAndExtractData(hearingId, sittingDays, null);
        }

        LOGGER.info("CROWN multi-day update: listing {} non-sitting day session(s) {} with the block for hearingId {} so their bookings are kept; they are not hearing days.",
                nonSittingHolds.size(), nonSittingHolds.stream().map(HearingDay::getHearingDate).toList(), hearingId);
        final List<HearingDay> listed = new ArrayList<>(sittingDays);
        listed.addAll(nonSittingHolds);
        final EnrichmentResult listedResult = listHearingSessionsAndExtractData(hearingId, listed, null);

        final Set<UUID> nonSittingIds = nonSittingHolds.stream()
                .map(HearingDay::getCourtScheduleId)
                .collect(Collectors.toSet());
        final List<HearingDay> sittingResult = listedResult.getHearingDays().stream()
                .filter(day -> !nonSittingIds.contains(day.getCourtScheduleId()))
                .toList();
        return new EnrichmentResult(sittingResult, listedResult.getJudiciaries());
    }

    /** One booked day's share of the block's booking minutes — the split courtscheduler books with. */
    private static int perDayShare(final int bookingMinutes, final int bookedDays) {
        return bookedDays > 0 ? Math.max(1, bookingMinutes / bookedDays) : bookingMinutes;
    }

    /**
     * Case 1: Handle hearings where all hearing days already have court schedule IDs
     */
    private EnrichmentResult handleDirectListingCase(final HearingListingNeeds hearing) {
        LOGGER.info("All hearingdays have courtScheduleId, so we can list them directly hearingId : {}, hearingDays : {}",
                hearing.getId(), hearing.getHearingDays());
        return listHearingSessionsAndExtractData(hearing.getId(), hearing.getHearingDays(), hearing.getBookingReference());
    }

    /**
     * Case 2: Handle hearings with provisional booking reference
     */
    private EnrichmentResult handleProvisionalBookingCase(final HearingListingNeeds hearing, final JsonEnvelope envelope) {
        LOGGER.info("Hearing has booking reference, so we can list them directly hearingId : {}, bookingReference : {}",
                hearing.getId(), hearing.getBookingReference());

        List<CourtSchedule> courtScheduleList = courtSchedulerService.getCourtSchedulesByProvisionalBookingId(hearing.getBookingReference().toString());

        // A re-share frees the previous hearing's slots before the new one is listed, and freeing
        // them removes the only rows that still tied this bookingReference to its sessions - so
        // the lookup above comes back empty for a reference the clerk picked perfectly well.
        // Progression resolved the same reference before the release and replays its own copy on
        // the command; resolve the sessions by id from that instead of losing the hearing.
        if (isEmpty(courtScheduleList)) {
            final List<String> carriedIds = carriedCourtScheduleIdsFor(envelope, hearing.getBookingReference());
            if (isNotEmpty(carriedIds)) {
                LOGGER.info("bookingReference={} no longer resolves in courtscheduler for hearingId={}; "
                                + "listing against the {} courtScheduleId(s) carried on the command",
                        hearing.getBookingReference(), hearing.getId(), carriedIds.size());
                courtScheduleList = fetchCourtSchedulesByIds(carriedIds);
            }
        }

        // Same guard Crown has in promoteCrownBookingReferenceToBookedSlot, for the same reason.
        // generateHearingDaysFromCourtSchedule is driven entirely by this list - it uses the
        // hearing's own days only as a lookup map - so an empty list yields no hearing days, which
        // serialises as "courtScheduleIds": [] and courtscheduler rejects it with
        //   #/hearingSlots/0/courtScheduleIds: expected minimum item count: 1, found: 0
        // That 400 is unhandled, so it leaves listing as a 500, fails the caller's "expected 202"
        // check and lands the message on the DLQ - carrying no hint that a booking was missing.
        //
        // Reached now only when the carried map has nothing for this reference either. Fail here
        // instead, naming the reference. This does not save the hearing: it is lost either way
        // until the booking is restored. It makes the loss greppable in one line ([LISTING-LOST])
        // rather than something to trace back across three services.
        if (isEmpty(courtScheduleList)) {
            LOGGER.error("{} bookingReference={} resolved to no booking for hearingId={} — the share "
                            + "succeeded for the clerk but this hearing will NOT be listed; it needs "
                            + "re-listing by hand",
                    CrownFallbackInvalidRequestException.LOG_MARKER, hearing.getBookingReference(), hearing.getId());
            throw new CrownFallbackInvalidRequestException(
                    "MAGISTRATES bookingReference " + hearing.getBookingReference()
                            + " resolved to no booking, for hearingId " + hearing.getId());
        }

        final List<HearingDay> hearingDaysFromProvisionalBooking = generateHearingDaysFromCourtSchedule(hearing.getHearingDays(), courtScheduleList, hearing);

        return listHearingSessionsAndExtractData(hearing.getId(), hearingDaysFromProvisionalBooking, hearing.getBookingReference());
    }

    /**
     * The court schedule ids the command itself carries for {@code bookingReference}, or an empty
     * list when it carries none.
     *
     * <p>Read off the envelope rather than taken as a parameter because the map is a property of
     * the whole command, not of the one hearing being enriched, and only this branch has ever
     * needed it - threading it through the orchestrator and both other enrichment services would
     * put it in four signatures to be used in one place.
     *
     * <p>Absent on every command except {@code listing.list-next-hearings-v2}, absent on that one
     * too until a progression carrying the field is deployed, and populated there only for
     * references progression had already resolved and stored at an earlier share - so a booking
     * that genuinely expired before it was ever shared has no entry here and still fails loudly.
     * An empty result is therefore ordinary, and the caller falls through to the behaviour that
     * existed before.
     */
    private List<String> carriedCourtScheduleIdsFor(final JsonEnvelope envelope, final UUID bookingReference) {
        if (envelope == null || bookingReference == null) {
            return new ArrayList<>();
        }
        final JsonObject payload = envelope.payloadAsJsonObject();
        if (payload == null) {
            return new ArrayList<>();
        }
        final JsonArray carried = payload.getJsonArray(BOOKING_REFERENCES_WITH_COURT_SCHEDULE_IDS);
        if (carried == null) {
            return new ArrayList<>();
        }
        final String wanted = bookingReference.toString();
        final List<String> courtScheduleIds = new ArrayList<>();
        for (int i = 0; i < carried.size(); i++) {
            final JsonObject entry = carried.getJsonObject(i);
            if (!wanted.equals(entry.getString(BOOKING_ID, null))) {
                continue;
            }
            final JsonArray ids = entry.getJsonArray(COURT_SCHEDULE_IDS);
            if (ids != null) {
                for (int j = 0; j < ids.size(); j++) {
                    courtScheduleIds.add(ids.getString(j));
                }
            }
        }
        return courtScheduleIds;
    }

    /**
     * Case 3: Handle hearings with booked slots that have court schedule IDs
     */
    private EnrichmentResult handleBookedSlotsCase(final HearingListingNeeds hearing) {
        LOGGER.info("Hearing has booked slots with courtScheduleId, so we can list them directly hearingId : {}, bookedSlots : {}",
                hearing.getId(), hearing.getBookedSlots());
        // bookedSlots are converted to HearingDays on HearingDaysEnrichment
        return listHearingSessionsAndExtractData(hearing.getId(), hearing.getHearingDays(), hearing.getBookingReference());
    }

    private JudicialRole buildJudicialRoleFromJson(final JsonObject judicialRoleJson) {
        // Extract fields from JSON and map to domain model
        UUID judicialId = UUID.fromString(judicialRoleJson.getString("judiciaryId"));
        String judiciaryType = judicialRoleJson.getString("judiciaryType");
        boolean benchChairman = judicialRoleJson.getBoolean("benchChairman", false);
        boolean deputy = judicialRoleJson.getBoolean("deputy", false);

        // Create JudicialRoleType
        JudicialRoleType roleType = JudicialRoleType.judicialRoleType()
                .withJudiciaryType(judiciaryType)
                .build();

        // Build the JudicialRole
        return JudicialRole.judicialRole()
                .withJudicialId(judicialId)
                .withUserId(judicialId) // Using judiciaryId as userId as that's what we have
                .withJudicialRoleType(roleType)
                .withIsBenchChairman(Optional.of(benchChairman))
                .withIsDeputy(Optional.of(deputy))
                .build();
    }

    /**
     * Inner class to hold both hearing days and judiciaries from enrichment processing
     */
    private static class EnrichmentResult {
        private final List<HearingDay> hearingDays;
        private final List<JudicialRole> judiciaries;

        public EnrichmentResult(List<HearingDay> hearingDays, List<JudicialRole> judiciaries) {
            this.hearingDays = hearingDays != null ? hearingDays : new ArrayList<>();
            this.judiciaries = judiciaries != null ? judiciaries : new ArrayList<>();
        }

        public List<HearingDay> getHearingDays() {
            return hearingDays;
        }

        public List<JudicialRole> getJudiciaries() {
            return judiciaries;
        }
    }

    /**
     * Inner class to hold both hearing days and judiciaries from allocation candidate processing
     */
    private static class AllocationResult extends EnrichmentResult {
        public AllocationResult(List<HearingDay> hearingDays, List<JudicialRole> judiciaries) {
            super(hearingDays, judiciaries);
        }
    }

    // ─── CROWN fallback search-and-book ──────────────────────────────────────────
    // Called when a CROWN hearing arrives with no courtScheduleId on hearingDays, bookedSlots,
    // or nonDefaultDays (i.e. a "naked" Crown payload). Delegates to the courtscheduler's
    // /crownfallbacksearchandbook/hearingslots endpoint, which relaxes MAGS rota matching and
    // picks any session at the courtCentre + hearingDate. Draft preference follows the allocated/
    // unallocated semantic: courtRoomId supplied -> prefer non-draft; courtRoomId omitted -> draft.

    private HearingListingNeeds applyCrownFallback(final HearingListingNeeds hearing,
                                                    final CrownFallbackSource fallbackSource) {
        final int aggregatedDuration = calculateAggregatedDuration(hearing);
        if (aggregatedDuration > HearingDurationEnrichmentService.MINUTES_IN_DAY) {
            LOGGER.error("{} multi-day CROWN hearingId={} arrived with no anchor courtScheduleId "
                            + "(aggregatedDuration={}) — this hearing will NOT be listed",
                    CrownFallbackInvalidRequestException.LOG_MARKER, hearing.getId(), aggregatedDuration);
            throw new CrownFallbackInvalidRequestException(
                    "Multi-day CROWN hearing arrived without an anchor courtScheduleId (hearingId="
                            + hearing.getId() + ", aggregatedDuration=" + aggregatedDuration
                            + "). Upstream must supply courtScheduleIds for multi-day Crown bookings.");
        }

        final CourtCentre courtCentre = hearing.getCourtCentre();
        if (courtCentre == null || courtCentre.getId() == null) {
            LOGGER.warn("[CROWN-FB] Cannot invoke fallback for hearingId={}: courtCentre missing id. Returning unchanged.",
                    hearing.getId());
            return hearing;
        }

        final LocalDate hearingDate = extractFirstHearingDate(hearing);
        if (hearingDate == null) {
            LOGGER.warn("[CROWN-FB] Cannot invoke fallback for hearingId={}: no hearingDate derivable. Returning unchanged.",
                    hearing.getId());
            return hearing;
        }

        final Optional<UUID> courtRoomId = Optional.ofNullable(courtCentre.getRoomId());
        final Optional<String> earliestHearingTime = Optional.ofNullable(hearing.getListedStartDateTime())
                .map(ZonedDateTime::toString);
        final int durationInMinutes = aggregatedDuration > 0 ? aggregatedDuration : 1;

        final CrownFallbackResult result;
        try {
            result = courtSchedulerServiceAdapter.crownFallbackSearchAndBook(
                    hearing.getId(),
                    courtCentre.getId(),
                    hearingDate,
                    durationInMinutes,
                    courtRoomId,
                    earliestHearingTime,
                    fallbackSource,
                    // SPRDT-1283: centre metadata from the payload lets courtscheduler auto-create a
                    // session even at a centre with no existing session to copy metadata from.
                    Optional.ofNullable(courtCentre.getCode()),
                    Optional.ofNullable(courtCentre.getName()),
                    Optional.ofNullable(courtCentre.getRoomName()));
        } catch (final CrownFallbackNoSessionException e) {
            // Fail open for list flows: an unbookable session must not reject the command — the hearing
            // proceeds unallocated (legacy list-court-hearing semantics) and can be allocated later.
            LOGGER.error("[CROWN-FB] No bookable session for hearingId={} (source={}); proceeding unallocated: {}",
                    hearing.getId(), fallbackSource, e.getMessage());
            return hearing;
        }

        LOGGER.info("[CROWN-FB] hearingId={} booked courtScheduleId={} isDraft={} overbooked={} source={}",
                hearing.getId(), result.courtScheduleId(), result.isDraft(), result.overbooked(), result.source());

        final List<HearingDay> enrichedHearingDays = buildHearingDaysFromCrownFallback(hearing, result, durationInMinutes);
        final HearingListingNeeds.Builder builder = HearingListingNeeds.hearingListingNeeds()
                .withValuesFrom(hearing)
                .withHearingDays(enrichedHearingDays);

        if (Boolean.FALSE.equals(result.isDraft()) && result.courtRoomId() != null) {
            // SPRDT-1274: result.courtRoomId() IS the booked session's room UUID now. The previous
            // nameUUIDFromBytes("room-" + ...) synthesis was written for the legacy Integer room
            // number (and lay dormant while the Integer parse nulled the field for every real
            // UUID room); hashing a UUID again fabricates a room id that exists nowhere.
            final CourtCentre adjustedCourtCentre = CourtCentre.courtCentre()
                    .withValuesFrom(courtCentre)
                    .withRoomId(result.courtRoomId())
                    .build();
            builder.withCourtCentre(adjustedCourtCentre);
        }

        return builder.build();
    }

    private UpdateHearingForListing applyCrownFallback(final UpdateHearingForListing hearing,
                                                        final CrownFallbackSource fallbackSource) {
        // Unblocked by Option C: endpoint now uses courtCentreId only, which UpdateHearingForListing carries
        // directly via getCourtCentreId(). No ouCode lookup needed.
        final int aggregatedDuration = calculateAggregatedDuration(hearing);
        if (aggregatedDuration > HearingDurationEnrichmentService.MINUTES_IN_DAY) {
            LOGGER.error("{} multi-day CROWN update for hearingId={} arrived with no anchor "
                            + "courtScheduleId (aggregatedDuration={}) — this hearing will NOT be listed",
                    CrownFallbackInvalidRequestException.LOG_MARKER, hearing.getHearingId(), aggregatedDuration);
            throw new CrownFallbackInvalidRequestException(
                    "Multi-day CROWN update hearing arrived without an anchor courtScheduleId (hearingId="
                            + hearing.getHearingId() + ", aggregatedDuration=" + aggregatedDuration + ").");
        }

        if (hearing.getCourtCentreId() == null) {
            LOGGER.warn("[CROWN-FB] Cannot invoke fallback for update hearingId={}: courtCentreId missing. Returning unchanged.",
                    hearing.getHearingId());
            return hearing;
        }

        final LocalDate hearingDate = extractFirstHearingDate(hearing);
        if (hearingDate == null) {
            LOGGER.warn("[CROWN-FB] Cannot invoke fallback for update hearingId={}: no hearingDate derivable. Returning unchanged.",
                    hearing.getHearingId());
            return hearing;
        }

        final Optional<UUID> courtRoomId = Optional.ofNullable(hearing.getCourtRoomId());
        final Optional<String> earliestHearingTime = !isEmpty(hearing.getHearingDays())
                && hearing.getHearingDays().get(0).getStartTime() != null
                ? Optional.of(hearing.getHearingDays().get(0).getStartTime().toString())
                : Optional.empty();
        final int durationInMinutes = aggregatedDuration > 0 ? aggregatedDuration : 1;

        final CrownFallbackResult result = courtSchedulerServiceAdapter.crownFallbackSearchAndBook(
                hearing.getHearingId(),
                hearing.getCourtCentreId(),
                hearingDate,
                durationInMinutes,
                courtRoomId,
                earliestHearingTime,
                fallbackSource,
                // SPRDT-1283: the update payload carries no centre names; selectedCourtCentre's
                // ouCode (when present) still lets a never-seeded centre auto-create.
                Optional.ofNullable(hearing.getSelectedCourtCentre()).map(SelectedCourtCentre::getOuCode),
                Optional.empty(),
                Optional.empty());

        LOGGER.info("[CROWN-FB] update hearingId={} booked courtScheduleId={} isDraft={} overbooked={} source={}",
                hearing.getHearingId(), result.courtScheduleId(), result.isDraft(), result.overbooked(), result.source());

        final List<HearingDay> enrichedHearingDays = buildHearingDaysFromCrownFallback(hearing, result, durationInMinutes);
        return UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(hearing)
                .withHearingDays(enrichedHearingDays)
                .build();
    }

    private static List<HearingDay> buildHearingDaysFromCrownFallback(final UpdateHearingForListing hearing,
                                                                       final CrownFallbackResult result,
                                                                       final int durationInMinutes) {
        // SPRDT-1274: the viewstore keeps the USER-supplied start time (the same value sent to
        // courtscheduler as earliestHearingTime) even when it sits outside the booked session's
        // hours — the session's own time is only the fallback.
        final ZonedDateTime userStartTime = !isEmpty(hearing.getHearingDays())
                ? hearing.getHearingDays().get(0).getStartTime()
                : null;
        // SPRDT-1539: an older courtscheduler answers an already-booked hearing with the id only (no
        // sessionDate); the requested date then stands in rather than a dateless hearing day.
        final LocalDate sessionDate = nonNull(result.sessionDate()) ? result.sessionDate() : extractFirstHearingDate(hearing);
        final HearingDay.Builder dayBuilder = HearingDay.hearingDay()
                .withCourtScheduleId(result.courtScheduleId())
                .withHearingDate(sessionDate)
                .withStartTime(userStartTime != null ? userStartTime : result.sessionStartTime())
                .withDurationMinutes(durationInMinutes)
                .withIsDraft(Boolean.TRUE.equals(result.isDraft()));
        if (hearing.getCourtCentreId() != null) {
            dayBuilder.withCourtCentreId(hearing.getCourtCentreId());
        }
        // SPRDT-1274: courtscheduler now returns the session's room UUID — inject it so the hearing
        // day carries the courtroom. Draft sessions stay roomless (ADR-005).
        if (!Boolean.TRUE.equals(result.isDraft()) && result.courtRoomId() != null) {
            dayBuilder.withCourtRoomId(result.courtRoomId());
        }
        return List.of(dayBuilder.build());
    }

    private static LocalDate extractFirstHearingDate(final UpdateHearingForListing hearing) {
        if (hearing.getStartDate() != null) {
            return hearing.getStartDate();
        }
        if (!isEmpty(hearing.getHearingDays())) {
            final HearingDay first = hearing.getHearingDays().get(0);
            if (first.getHearingDate() != null) {
                return first.getHearingDate();
            }
            if (first.getStartTime() != null) {
                return first.getStartTime().toLocalDate();
            }
        }
        return null;
    }

    private static List<HearingDay> buildHearingDaysFromCrownFallback(final HearingListingNeeds hearing,
                                                                       final CrownFallbackResult result,
                                                                       final int durationInMinutes) {
        // SPRDT-1274: same viewstore rule as the update overload — the user-supplied time
        // (listedStartDateTime, also sent as earliestHearingTime) wins over the session's time.
        ZonedDateTime userStartTime = hearing.getListedStartDateTime();
        if (userStartTime == null && !isEmpty(hearing.getHearingDays())) {
            userStartTime = hearing.getHearingDays().get(0).getStartTime();
        }
        final HearingDay.Builder dayBuilder = HearingDay.hearingDay()
                .withCourtScheduleId(result.courtScheduleId())
                .withHearingDate(result.sessionDate())
                .withStartTime(userStartTime != null ? userStartTime : result.sessionStartTime())
                .withDurationMinutes(durationInMinutes)
                .withIsDraft(Boolean.TRUE.equals(result.isDraft()));
        if (hearing.getCourtCentre() != null && hearing.getCourtCentre().getId() != null) {
            dayBuilder.withCourtCentreId(hearing.getCourtCentre().getId());
        }
        if (!Boolean.TRUE.equals(result.isDraft()) && result.courtRoomId() != null) {
            dayBuilder.withCourtRoomId(result.courtRoomId());
        }
        return List.of(dayBuilder.build());
    }

    /**
     * True when a hearing date is derivable from the raw list payload (listedStartDateTime or a
     * hearingDay date/startTime). The Crown fallback books by courtCentre + date, so without a
     * derivable date it cannot act and the payload must keep the legacy enrichment order, where
     * HearingDays enrichment constructs the days before court-schedule enrichment runs.
     */
    static boolean canDeriveCrownFallbackHearingDate(final HearingListingNeeds hearing) {
        return extractFirstHearingDate(hearing) != null;
    }

    private static LocalDate extractFirstHearingDate(final HearingListingNeeds hearing) {
        if (hearing.getListedStartDateTime() != null) {
            return hearing.getListedStartDateTime().toLocalDate();
        }
        if (!isEmpty(hearing.getHearingDays())) {
            final HearingDay first = hearing.getHearingDays().get(0);
            if (first.getHearingDate() != null) {
                return first.getHearingDate();
            }
            if (first.getStartTime() != null) {
                return first.getStartTime().toLocalDate();
            }
        }
        return null;
    }

}
