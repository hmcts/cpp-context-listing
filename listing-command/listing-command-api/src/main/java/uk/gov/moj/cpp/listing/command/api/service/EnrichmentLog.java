package uk.gov.moj.cpp.listing.command.api.service;

import static uk.gov.moj.cpp.listing.common.logging.LogFormat.compact;
import static uk.gov.moj.cpp.listing.common.logging.OutboundHeaders.correlationForLog;

import uk.gov.justice.listing.commands.HearingDay;
import uk.gov.justice.listing.commands.HearingListingNeeds;
import uk.gov.justice.listing.commands.NonDefaultDay;
import uk.gov.justice.listing.commands.UpdateHearingForListing;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

import javax.json.Json;
import javax.json.JsonArrayBuilder;
import javax.json.JsonObject;
import javax.json.JsonObjectBuilder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One-line log records that let a single hearing update be followed through enrichment:
 *
 * <pre>
 * update-hearing-for-listing received correlationId=.. summary={..}
 * enrichment path=CROWN_WITH_COURT_SCHEDULE_ID correlationId=.. hearingId=.. reason=".."
 * enrichment detail step=CROWN_UPDATE_NO_COURT_SCHEDULE_ID correlationId=.. hearingId=.. detail=".."
 * -> courtscheduler.crown.search.and.book correlationId=.. hearingId=.. request={..}     (HearingSlotsService)
 * &lt;- courtscheduler.crown.search.and.book status=200 correlationId=.. response={..}     (HearingSlotsService)
 * enrichment result correlationId=.. hearingId=.. result={..}
 * </pre>
 *
 * <p>Summaries carry scheduling fields only (ids, dates, durations, rooms, sessions), never case,
 * defendant or note content, so they are safe to log at INFO. They are capped at
 * {@link #SUMMARY_MAX_LENGTH} characters, and building one never throws: a log line must not fail the
 * request it describes.
 */
public final class EnrichmentLog {

    private static final Logger LOGGER = LoggerFactory.getLogger(EnrichmentLog.class);
    private static final String NONE = "none";
    private static final String UNAVAILABLE = "unavailable";
    private static final String COURT_CENTRE_ID = "courtCentreId";
    private static final String COURT_ROOM_ID = "courtRoomId";

    /** Room for the scheduling fields of a hearing of about 25 days; longer summaries are truncated. */
    static final int SUMMARY_MAX_LENGTH = 8000;

    private EnrichmentLog() {
    }

    /**
     * Logs which enrichment path a hearing takes and why. Log once per routing decision.
     */
    public static void path(final EnrichmentPath path, final Object hearingId) {
        if (LOGGER.isInfoEnabled()) {
            LOGGER.info("enrichment path={} {} hearingId={} reason=\"{}\"", path, correlationForLog(), hearingId, path.reason());
        }
    }

    /**
     * As {@link #path(EnrichmentPath, Object)}, with the values behind the decision appended to the reason.
     */
    public static void path(final EnrichmentPath path, final Object hearingId, final String detail) {
        if (LOGGER.isInfoEnabled()) {
            LOGGER.info("enrichment path={} {} hearingId={} reason=\"{}; {}\"", path, correlationForLog(), hearingId, path.reason(), detail);
        }
    }

    /**
     * Logs the inputs of a step inside a path already logged by {@link #path}, so a search on
     * {@code path=} still finds exactly one line per decision.
     */
    public static void detail(final String step, final Object hearingId, final String detail) {
        if (LOGGER.isInfoEnabled()) {
            LOGGER.info("enrichment detail step={} {} hearingId={} detail=\"{}\"", step, correlationForLog(), hearingId, detail);
        }
    }

    public static void result(final UpdateHearingForListing hearing) {
        if (LOGGER.isInfoEnabled() && hearing != null) {
            LOGGER.info("enrichment result {} hearingId={} result={}", correlationForLog(), hearing.getHearingId(), summary(hearing));
        }
    }

    public static void result(final HearingListingNeeds hearing) {
        if (LOGGER.isInfoEnabled() && hearing != null) {
            LOGGER.info("enrichment result {} hearingId={} result={}", correlationForLog(), hearing.getId(), summary(hearing));
        }
    }

    /**
     * Scheduling fields of an update command as compact JSON.
     */
    public static String summary(final UpdateHearingForListing hearing) {
        if (hearing == null) {
            return NONE;
        }
        try {
            return compact(updateSummary(hearing), SUMMARY_MAX_LENGTH);
        } catch (RuntimeException e) {
            return UNAVAILABLE;
        }
    }

    private static JsonObject updateSummary(final UpdateHearingForListing hearing) {
        final JsonObjectBuilder builder = Json.createObjectBuilder();
        add(builder, "hearingId", hearing.getHearingId());
        add(builder, "jurisdictionType", hearing.getJurisdictionType());
        add(builder, COURT_CENTRE_ID, hearing.getCourtCentreId());
        add(builder, COURT_ROOM_ID, hearing.getCourtRoomId());
        add(builder, "startDate", hearing.getStartDate());
        add(builder, "endDate", hearing.getEndDate());
        add(builder, "weekCommencingStartDate", hearing.getWeekCommencingStartDate());
        add(builder, "weekCommencingEndDate", hearing.getWeekCommencingEndDate());
        add(builder, "weekCommencingDurationInWeeks", hearing.getWeekCommencingDurationInWeeks());
        add(builder, "type", hearing.getType() == null ? null : hearing.getType().getId());
        addHearingDays(builder, hearing.getHearingDays());
        addNonDefaultDays(builder, hearing.getNonDefaultDays());
        if (hearing.getNonSittingDays() != null && !hearing.getNonSittingDays().isEmpty()) {
            builder.add("nonSittingDays", strings(hearing.getNonSittingDays()));
        }
        return builder.build();
    }

    /**
     * Scheduling fields of a list-court-hearing request as compact JSON.
     */
    public static String summary(final HearingListingNeeds hearing) {
        if (hearing == null) {
            return NONE;
        }
        try {
            return compact(listSummary(hearing), SUMMARY_MAX_LENGTH);
        } catch (RuntimeException e) {
            return UNAVAILABLE;
        }
    }

    private static JsonObject listSummary(final HearingListingNeeds hearing) {
        final JsonObjectBuilder builder = Json.createObjectBuilder();
        add(builder, "hearingId", hearing.getId());
        add(builder, "jurisdictionType", hearing.getJurisdictionType());
        add(builder, COURT_CENTRE_ID, hearing.getCourtCentre() == null ? null : hearing.getCourtCentre().getId());
        add(builder, COURT_ROOM_ID, hearing.getCourtCentre() == null ? null : hearing.getCourtCentre().getRoomId());
        add(builder, "listedStartDateTime", hearing.getListedStartDateTime());
        add(builder, "endDate", hearing.getEndDate());
        add(builder, "estimatedMinutes", hearing.getEstimatedMinutes());
        add(builder, "bookingReference", hearing.getBookingReference());
        add(builder, "weekCommencingStartDate", hearing.getWeekCommencingDate() == null ? null : hearing.getWeekCommencingDate().getStartDate());
        add(builder, "type", hearing.getType() == null ? null : hearing.getType().getId());
        addHearingDays(builder, hearing.getHearingDays());
        if (hearing.getNonDefaultDays() != null && !hearing.getNonDefaultDays().isEmpty()) {
            builder.add("nonDefaultDays", hearing.getNonDefaultDays().size());
        }
        if (hearing.getBookedSlots() != null && !hearing.getBookedSlots().isEmpty()) {
            builder.add("bookedSlots", hearing.getBookedSlots().size());
        }
        if (hearing.getNonSittingDays() != null && !hearing.getNonSittingDays().isEmpty()) {
            builder.add("nonSittingDays", strings(hearing.getNonSittingDays()));
        }
        return builder.build();
    }

    private static void addHearingDays(final JsonObjectBuilder builder, final List<HearingDay> hearingDays) {
        if (hearingDays == null) {
            return;
        }
        builder.add("hearingDays", hearingDays.size());
        final JsonArrayBuilder days = Json.createArrayBuilder();
        hearingDays.stream().filter(Objects::nonNull).forEach(day -> {
            final JsonObjectBuilder dayBuilder = Json.createObjectBuilder();
            add(dayBuilder, "date", day.getHearingDate());
            add(dayBuilder, "sequence", day.getSequence());
            add(dayBuilder, "startTime", day.getStartTime());
            add(dayBuilder, "endTime", day.getEndTime());
            add(dayBuilder, "durationMinutes", day.getDurationMinutes());
            add(dayBuilder, "courtScheduleId", day.getCourtScheduleId());
            add(dayBuilder, COURT_CENTRE_ID, day.getCourtCentreId());
            add(dayBuilder, COURT_ROOM_ID, day.getCourtRoomId());
            add(dayBuilder, "isDraft", day.getIsDraft());
            days.add(dayBuilder);
        });
        builder.add("hearingDayDetails", days);
    }

    private static void addNonDefaultDays(final JsonObjectBuilder builder, final List<NonDefaultDay> nonDefaultDays) {
        if (nonDefaultDays == null || nonDefaultDays.isEmpty()) {
            return;
        }
        final JsonArrayBuilder days = Json.createArrayBuilder();
        nonDefaultDays.stream().filter(Objects::nonNull).forEach(day -> {
            final JsonObjectBuilder dayBuilder = Json.createObjectBuilder();
            add(dayBuilder, "startTime", day.getStartTime());
            add(dayBuilder, "duration", day.getDuration());
            add(dayBuilder, "courtScheduleId", day.getCourtScheduleId());
            add(dayBuilder, COURT_ROOM_ID, day.getCourtRoomId());
            days.add(dayBuilder);
        });
        builder.add("nonDefaultDays", days);
    }

    private static JsonArrayBuilder strings(final Collection<?> values) {
        final JsonArrayBuilder array = Json.createArrayBuilder();
        values.stream().filter(Objects::nonNull).map(Object::toString).forEach(array::add);
        return array;
    }

    private static void add(final JsonObjectBuilder builder, final String key, final Object value) {
        if (value == null) {
            return;
        }
        if (value instanceof Integer number) {
            builder.add(key, number);
        } else if (value instanceof Boolean flag) {
            builder.add(key, flag);
        } else {
            builder.add(key, value.toString());
        }
    }
}
