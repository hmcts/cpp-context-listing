package uk.gov.moj.cpp.listing.command.api.service;

import static java.util.Collections.emptyList;
import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static org.apache.commons.collections.CollectionUtils.isEmpty;
import static org.apache.commons.lang3.StringUtils.isBlank;

import uk.gov.justice.listing.commands.HearingDay;
import uk.gov.justice.listing.commands.NonDefaultDay;
import uk.gov.justice.listing.commands.UpdateHearingForListing;
import uk.gov.justice.services.adapter.rest.exception.BadRequestException;
import uk.gov.moj.cpp.listing.domain.CourtSchedule;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.json.JsonArray;
import javax.json.JsonNumber;
import javax.json.JsonObject;
import javax.json.JsonString;
import javax.json.JsonValue;

final class CrownWeekCommencingUpdateRules {

    static final int DEFAULT_DURATION_IN_WEEKS = 1;

    private static final String HEARING_DAYS = "hearingDays";
    private static final String COURT_SCHEDULE_ID = "courtScheduleId";
    private static final String WEEK_COMMENCING_START_DATE = "weekCommencingStartDate";
    private static final String WEEK_COMMENCING_END_DATE = "weekCommencingEndDate";
    private static final String WEEK_COMMENCING_DURATION_IN_WEEKS = "weekCommencingDurationInWeeks";

    private CrownWeekCommencingUpdateRules() {
    }

    static List<String> requestedCourtScheduleIds(final UpdateHearingForListing hearing) {
        final Set<String> ids = new LinkedHashSet<>();
        if (!isEmpty(hearing.getNonDefaultDays())) {
            hearing.getNonDefaultDays().stream()
                    .map(NonDefaultDay::getCourtScheduleId)
                    .filter(id -> !isBlank(id))
                    .forEach(ids::add);
        }
        if (!isEmpty(hearing.getHearingDays())) {
            hearing.getHearingDays().stream()
                    .map(HearingDay::getCourtScheduleId)
                    .filter(id -> nonNull(id))
                    .map(Object::toString)
                    .forEach(ids::add);
        }
        return List.copyOf(ids);
    }

    static boolean hasWeekCommencingFields(final UpdateHearingForListing hearing) {
        return nonNull(hearing.getWeekCommencingStartDate()) || nonNull(hearing.getWeekCommencingEndDate());
    }

    static UpdateHearingForListing decidedBySession(final UpdateHearingForListing hearing) {
        if (!hasWeekCommencingFields(hearing) || requestedCourtScheduleIds(hearing).isEmpty()) {
            return hearing;
        }
        final LocalDate sessionDay = firstSessionDay(hearing);
        final LocalDate startDate = nonNull(hearing.getStartDate()) ? hearing.getStartDate() : sessionDay;
        final LocalDate endDate = nonNull(hearing.getEndDate()) ? hearing.getEndDate() : startDate;
        return UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(hearing)
                .withWeekCommencingStartDate(null)
                .withWeekCommencingEndDate(null)
                .withWeekCommencingDurationInWeeks(null)
                .withStartDate(startDate)
                .withEndDate(endDate)
                .withNonSittingDays(isNull(hearing.getNonSittingDays()) ? emptyList() : hearing.getNonSittingDays())
                .build();
    }

    static Optional<CourtSchedule> singleWeekCommencingSession(final UpdateHearingForListing hearing,
                                                               final List<CourtSchedule> sessions) {
        if (isEmpty(sessions) || sessions.stream().noneMatch(CourtSchedule::isWeekCommencing)) {
            return Optional.empty();
        }
        final List<String> requestedIds = requestedCourtScheduleIds(hearing);
        if (requestedIds.size() != 1 || sessions.size() != 1) {
            throw rejected(hearing, "a week commencing session cannot be combined with another session");
        }
        if (!everyDayCarriesTheSession(hearing) || dayCount(hearing.getNonDefaultDays()) > 1 || dayCount(hearing.getHearingDays()) > 1) {
            throw rejected(hearing, "a week commencing hearing has exactly one session day");
        }
        if (longestDayMinutes(hearing) > HearingDurationEnrichmentService.MINUTES_IN_DAY) {
            throw rejected(hearing, "a week commencing session cannot take more than one court day");
        }
        return Optional.of(sessions.get(0));
    }

    static UpdateHearingForListing asUnallocatedWeekCommencing(final UpdateHearingForListing enriched,
                                                               final CourtSchedule session,
                                                               final Optional<JsonObject> storedHearing) {
        final Optional<JsonObject> sameSessionHearing = storedHearing
                .filter(stored -> storedCourtScheduleIds(stored).contains(session.getCourtScheduleId()));

        final LocalDate startDate = sameSessionHearing
                .flatMap(stored -> storedDate(stored, WEEK_COMMENCING_START_DATE))
                .orElse(session.getSessionDate());
        final int durationInWeeks = sameSessionHearing
                .flatMap(CrownWeekCommencingUpdateRules::storedDurationInWeeks)
                .orElse(DEFAULT_DURATION_IN_WEEKS);
        final LocalDate endDate = sameSessionHearing
                .flatMap(stored -> storedDate(stored, WEEK_COMMENCING_END_DATE))
                .orElse(startDate.plusWeeks(durationInWeeks).minusDays(1));

        final List<HearingDay> daysWithoutRoom = isEmpty(enriched.getHearingDays())
                ? emptyList()
                : enriched.getHearingDays().stream()
                        .map(day -> HearingDay.hearingDay().withValuesFrom(day).withCourtRoomId(null).build())
                        .toList();

        return UpdateHearingForListing.updateHearingForListing()
                .withValuesFrom(enriched)
                .withWeekCommencingStartDate(startDate)
                .withWeekCommencingEndDate(endDate)
                .withWeekCommencingDurationInWeeks(durationInWeeks)
                .withStartDate(null)
                .withEndDate(null)
                .withCourtRoomId(null)
                .withSelectedCourtCentre(null)
                .withCourtCentreId(courtCentreId(enriched))
                .withNonDefaultDays(emptyList())
                .withNonSittingDays(emptyList())
                .withHearingDays(daysWithoutRoom)
                .build();
    }

    static boolean isStoredAsWeekCommencing(final Optional<JsonObject> storedHearing) {
        return storedHearing.flatMap(stored -> storedDate(stored, WEEK_COMMENCING_START_DATE)).isPresent();
    }

    private static UUID courtCentreId(final UpdateHearingForListing hearing) {
        if (nonNull(hearing.getSelectedCourtCentre()) && nonNull(hearing.getSelectedCourtCentre().getId())) {
            return hearing.getSelectedCourtCentre().getId();
        }
        return hearing.getCourtCentreId();
    }

    private static boolean everyDayCarriesTheSession(final UpdateHearingForListing hearing) {
        final boolean nonDefaultDaysCarryIt = isEmpty(hearing.getNonDefaultDays())
                || hearing.getNonDefaultDays().stream().noneMatch(day -> isBlank(day.getCourtScheduleId()));
        final boolean hearingDaysCarryIt = isEmpty(hearing.getHearingDays())
                || hearing.getHearingDays().stream().noneMatch(day -> isNull(day.getCourtScheduleId()));
        return nonDefaultDaysCarryIt && hearingDaysCarryIt;
    }

    private static int dayCount(final List<?> days) {
        return isEmpty(days) ? 0 : days.size();
    }

    private static int longestDayMinutes(final UpdateHearingForListing hearing) {
        final int longestNonDefaultDay = isEmpty(hearing.getNonDefaultDays()) ? 0
                : hearing.getNonDefaultDays().stream()
                        .map(NonDefaultDay::getDuration)
                        .filter(duration -> nonNull(duration))
                        .mapToInt(Integer::intValue)
                        .max().orElse(0);
        final int longestHearingDay = isEmpty(hearing.getHearingDays()) ? 0
                : hearing.getHearingDays().stream()
                        .map(HearingDay::getDurationMinutes)
                        .filter(duration -> nonNull(duration))
                        .mapToInt(Integer::intValue)
                        .max().orElse(0);
        return Math.max(longestNonDefaultDay, longestHearingDay);
    }

    private static LocalDate firstSessionDay(final UpdateHearingForListing hearing) {
        if (!isEmpty(hearing.getNonDefaultDays())) {
            final Optional<LocalDate> fromNonDefaultDay = hearing.getNonDefaultDays().stream()
                    .filter(day -> !isBlank(day.getCourtScheduleId()) && nonNull(day.getStartTime()))
                    .map(day -> day.getStartTime().toLocalDate())
                    .findFirst();
            if (fromNonDefaultDay.isPresent()) {
                return fromNonDefaultDay.get();
            }
        }
        if (!isEmpty(hearing.getHearingDays())) {
            return hearing.getHearingDays().stream()
                    .filter(day -> nonNull(day.getCourtScheduleId()) && nonNull(day.getHearingDate()))
                    .map(HearingDay::getHearingDate)
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private static List<String> storedCourtScheduleIds(final JsonObject storedHearing) {
        if (!storedHearing.containsKey(HEARING_DAYS) || storedHearing.isNull(HEARING_DAYS)) {
            return emptyList();
        }
        final JsonArray days = storedHearing.getJsonArray(HEARING_DAYS);
        return days.getValuesAs(JsonObject.class).stream()
                .filter(day -> day.containsKey(COURT_SCHEDULE_ID) && !day.isNull(COURT_SCHEDULE_ID))
                .map(day -> day.getString(COURT_SCHEDULE_ID))
                .toList();
    }

    private static Optional<LocalDate> storedDate(final JsonObject storedHearing, final String field) {
        if (!storedHearing.containsKey(field) || storedHearing.isNull(field)) {
            return Optional.empty();
        }
        final String value = storedHearing.getString(field);
        return isBlank(value) ? Optional.empty() : Optional.of(LocalDate.parse(value));
    }

    private static Optional<Integer> storedDurationInWeeks(final JsonObject storedHearing) {
        final JsonValue value = storedHearing.get(WEEK_COMMENCING_DURATION_IN_WEEKS);
        if (value instanceof JsonNumber) {
            return Optional.of(((JsonNumber) value).intValue());
        }
        if (value instanceof JsonString && !isBlank(((JsonString) value).getString())) {
            return Optional.of(Integer.valueOf(((JsonString) value).getString().trim()));
        }
        return Optional.empty();
    }

    private static BadRequestException rejected(final UpdateHearingForListing hearing, final String reason) {
        return new BadRequestException("CROWN update-hearing-for-listing: " + reason + " for hearingId " + hearing.getHearingId());
    }
}
