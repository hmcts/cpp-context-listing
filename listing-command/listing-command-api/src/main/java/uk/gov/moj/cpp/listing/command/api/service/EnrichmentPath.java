package uk.gov.moj.cpp.listing.command.api.service;

/**
 * The enrichment routes a hearing can take, logged once per decision as
 * {@code enrichment path=<name> ... reason="<reason>"} by {@link EnrichmentLog#path}. Search Log
 * Analytics on {@code path=<name>} to find every hearing that took a route.
 */
public enum EnrichmentPath {

    // HearingEnrichmentOrchestrator: list-court-hearing
    MAGS_LIST("magistrates: hearing days, then duration, then court schedule"),
    CROWN_LIST_COURT_SCHEDULE_FIRST("court schedule first, then hearing days, then duration"),
    CROWN_LIST_LEGACY("hearing days, then duration, then court schedule"),

    // HearingEnrichmentOrchestrator: update-hearing-for-listing
    MAGS_UPDATE("magistrates: hearing days, then duration, then court schedule"),
    CROWN_UNALLOCATION("every day has a courtScheduleId and at least one has lost its courtRoomId: re-book against draft sessions"),
    CROWN_WITH_COURT_SCHEDULE_ID("courtScheduleId submitted on hearingDays or nonDefaultDays: resolve the chosen sessions"),
    CROWN_RAW_MULTI_DAY("no courtScheduleId and multi-day duration: courtscheduler books the multi-day block"),
    CROWN_UPDATE_DEFAULT("hearing days, then duration, then court schedule"),

    // CourtScheduleEnrichmentService: CROWN court schedule first
    CROWN_LIST_MULTI_DAY("aggregated duration exceeds one day: multi-day search-and-book from the first session"),
    CROWN_LIST_SINGLE_DAY("aggregated duration fits one day: list in the submitted court sessions"),

    // CourtScheduleEnrichmentService: CROWN update without courtScheduleId
    CROWN_UPDATE_SEARCH_AND_BOOK("no courtScheduleId on any hearing day and the hearing is an allocation candidate: search and book"),
    CROWN_UPDATE_NO_SCHEDULING("no courtScheduleId on any hearing day and not an allocation candidate: court schedule enrichment skipped"),

    // CourtScheduleEnrichmentService: list-court-hearing cases
    LIST_DIRECT("every hearing day has a courtScheduleId: list the days directly"),
    LIST_PROVISIONAL_BOOKING("booking reference present: resolve the provisional booking and list it"),
    LIST_BOOKED_SLOTS("bookedSlots carry a courtScheduleId: list the slots directly"),
    CROWN_LIST_SEARCH_AND_BOOK("no courtScheduleId and the hearing is an allocation candidate: search and book, no provisional booking"),
    LIST_ALLOCATION_CANDIDATE("no courtScheduleId, booked slots or booking reference, but an allocation candidate: search and book");

    private final String reason;

    EnrichmentPath(final String reason) {
        this.reason = reason;
    }

    public String reason() {
        return reason;
    }
}
