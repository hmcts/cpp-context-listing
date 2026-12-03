package uk.gov.moj.cpp.listing.aggregate;

import static java.util.UUID.fromString;
import static uk.gov.moj.cpp.listing.aggregate.ViewstoreSupplementProjector.HEARING;
import static uk.gov.moj.cpp.listing.aggregate.ViewstoreSupplementProjector.PUBLISH_COURT_LIST_REQUEST;
import static uk.gov.moj.cpp.listing.aggregate.ViewstoreSupplementProjector.SEED_HEARING;

import uk.gov.justice.domain.aggregate.Aggregate;
import uk.gov.justice.listing.commands.HearingListingNeeds;
import uk.gov.justice.listing.event.PublishCourtListRequested;
import uk.gov.justice.listing.events.CourtApplicationAddedToHearing;
import uk.gov.justice.listing.events.CreatedListingNote;
import uk.gov.justice.listing.events.DeleteNextHearingRequested;
import uk.gov.justice.listing.events.HearingAddedToCase;
import uk.gov.justice.listing.events.HearingDeleted;
import uk.gov.justice.listing.events.HearingListed;
import uk.gov.justice.listing.events.HearingMarkedAsDuplicate;
import uk.gov.justice.listing.events.HearingResultStatusUpdated;
import uk.gov.justice.listing.events.JudiciaryAssignedToHearing;
import uk.gov.justice.listing.events.NextHearingReplaced;
import uk.gov.justice.listing.events.NextHearingRequested;
import uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing;
import uk.gov.justice.listing.events.Offence;
import uk.gov.justice.listing.events.OffenceAdded;
import uk.gov.justice.listing.events.PublicListNoteChangedForHearing;
import uk.gov.justice.listing.events.UpdateExistingHearingRequested;
import uk.gov.justice.listing.events.VideoLinkDetailsAssignedForHearing;
import uk.gov.moj.cpp.listing.domain.aggregate.Application;
import uk.gov.moj.cpp.listing.domain.aggregate.Case;
import uk.gov.moj.cpp.listing.domain.aggregate.Hearing;
import uk.gov.moj.cpp.listing.domain.aggregate.ListingNote;
import uk.gov.moj.cpp.listing.domain.aggregate.PublishCourtListRequestAggregate;
import uk.gov.moj.cpp.listing.domain.aggregate.SeedHearingAggregate;
import uk.gov.justice.services.core.aggregate.AggregateService;
import uk.gov.justice.services.eventsourcing.source.core.EventStream;
import uk.gov.moj.cpp.listing.persistence.entity.Notes;
import uk.gov.moj.cpp.listing.persistence.repository.HearingRepository;
import uk.gov.moj.cpp.listing.persistence.repository.NotesRepository;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.commons.lang3.StringUtils;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The framework's {@code AggregateService}, with <b>no event store</b> (doc/DESIGN.md §5): an aggregate is built
 * from the viewstore instead of from its event stream. The aggregate classes are unchanged — each loader below
 * feeds the aggregate's own {@code apply(...)} the events that put it in the state the viewstore records
 * (e.g. a {@code HearingListed} made from the hearing row's {@code properties}, which hold that event's
 * {@code Hearing} as the listeners keep it), so every command method runs on the state it would have had.
 * What the viewstore does not hold comes from {@link ViewstoreSupplementProjector}. Per-aggregate findings and the
 * known differences: doc/DESIGN.md §5.
 */
public class ViewStoreAggregateService implements AggregateService {

    private final HearingRepository hearingRepository;
    private final NotesRepository notesRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ViewstoreSupplementProjector viewstoreSupplementProjector;
    private final ObjectMapper objectMapper;

    public ViewStoreAggregateService(final HearingRepository hearingRepository, final NotesRepository notesRepository,
                                     final JdbcTemplate jdbcTemplate, final ViewstoreSupplementProjector viewstoreSupplementProjector,
                                     final ObjectMapper objectMapper) {
        this.hearingRepository = hearingRepository;
        this.notesRepository = notesRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.viewstoreSupplementProjector = viewstoreSupplementProjector;
        this.objectMapper = objectMapper;
    }

    @Override
    public <T extends Aggregate> T get(final EventStream stream, final Class<T> clazz) {
        final UUID id = stream.getId();
        final Aggregate aggregate;
        if (clazz == Hearing.class) {
            aggregate = hearing(id);
        } else if (clazz == Case.class) {
            aggregate = prosecutionCase(id);
        } else if (clazz == Application.class) {
            aggregate = application(id);
        } else if (clazz == ListingNote.class) {
            aggregate = listingNote(id);
        } else if (clazz == PublishCourtListRequestAggregate.class) {
            aggregate = publishCourtListRequest(id);
        } else if (clazz == SeedHearingAggregate.class) {
            aggregate = seedHearing(id);
        } else {
            throw new IllegalArgumentException("no viewstore loader for aggregate " + clazz.getName());
        }
        return clazz.cast(aggregate);
    }

    /**
     * The hearing row's {@code properties} (or, for a hearing whose row was deleted, the tombstone's copy) as
     * {@code HearingListed}, then the fields {@code onHearingListed} does not set, from their own events.
     */
    private Hearing hearing(final UUID hearingId) {
        final Hearing hearing = new Hearing();
        final Optional<JsonNode> row = Optional.ofNullable(hearingRepository.findBy(hearingId))
                .map(uk.gov.moj.cpp.listing.persistence.entity.Hearing::getProperties);
        final Optional<JsonNode> state = viewstoreSupplementProjector.state(hearingId, HEARING);
        final Optional<JsonNode> tombstone = row.isPresent() ? Optional.empty() : state.filter(s -> s.has("properties"));
        final Optional<JsonNode> properties = row.or(() -> tombstone.map(s -> s.get("properties")));
        if (properties.isEmpty()) {
            return hearing;
        }
        // offences that came by OffenceAdded (isNewOffence): listed without them, then added by their own event
        final ObjectNode listedProperties = properties.get().deepCopy();
        final List<Object> newOffences = new ArrayList<>();
        state.map(s -> s.path("newOffences")).ifPresent(added -> added.forEach(offence ->
                takeOffence(listedProperties, offence).ifPresent(json -> newOffences.add(OffenceAdded.offenceAdded()
                        .withHearingId(hearingId)
                        .withCaseId(fromString(offence.get("caseId").asText()))
                        .withDefendantId(fromString(offence.get("defendantId").asText()))
                        .withOffence(treeToValue(json, Offence.class))
                        .build()))));
        final uk.gov.justice.listing.events.Hearing listed = treeToValue(listedProperties, uk.gov.justice.listing.events.Hearing.class);
        final List<Object> events = new ArrayList<>();
        events.add(HearingListed.hearingListed().withHearing(listed).build());
        events.addAll(newOffences);
        if (listed.getJudiciaryAssignmentSource() != null && listed.getJudiciary() != null) {
            events.add(JudiciaryAssignedToHearing.judiciaryAssignedToHearing().withHearingId(hearingId)
                    .withJudiciary(listed.getJudiciary()).withJudiciaryAssignmentSource(listed.getJudiciaryAssignmentSource()).build());
        }
        if (Boolean.TRUE.equals(listed.getHasVideoLink())) {
            events.add(VideoLinkDetailsAssignedForHearing.videoLinkDetailsAssignedForHearing().withHearingId(hearingId)
                    .withHasVideoLink(true).withVideoLinkDetails(listed.getPublicListNote()).build());
        } else if (listed.getPublicListNote() != null) {
            events.add(PublicListNoteChangedForHearing.publicListNoteChangedForHearing().withHearingId(hearingId)
                    .withPublicListNote(listed.getPublicListNote()).build());
        }
        if (listed.getNonDefaultDays() != null
                && listed.getNonDefaultDays().stream().anyMatch(day -> StringUtils.isNotEmpty(day.getCourtScheduleId()))) {
            events.add(NonDefaultDaysAssignedToHearing.nonDefaultDaysAssignedToHearing().withHearingId(hearingId)
                    .withNonDefaultDays(listed.getNonDefaultDays()).build());
        }
        if (properties.get().path("resulted").asBoolean()) {
            events.add(HearingResultStatusUpdated.hearingResultStatusUpdated().withHearingId(hearingId).build());
        }
        tombstone.ifPresent(dead -> {
            if (dead.path("duplicate").asBoolean()) {
                events.add(HearingMarkedAsDuplicate.hearingMarkedAsDuplicate().withHearingId(hearingId).build());
            }
            if (dead.path("deleted").asBoolean()) {
                events.add(HearingDeleted.hearingDeleted().withHearingIdToBeDeleted(hearingId).build());
            }
        });
        return replay(hearing, events);
    }

    /**
     * Removes the offence from its defendant in {@code listedCases} and returns it — unless it is the defendant's
     * only offence: {@code onHearingListed} drops a defendant without offences, and the aggregate only ever added
     * a new offence to a defendant it had, so then it stays listed (and is not flagged new).
     */
    private static Optional<JsonNode> takeOffence(final ObjectNode properties, final JsonNode added) {
        for (final JsonNode listedCase : properties.path("listedCases")) {
            if (!listedCase.path("id").asText().equals(added.get("caseId").asText())) {
                continue;
            }
            for (final JsonNode defendant : listedCase.path("defendants")) {
                if (defendant.path("id").asText().equals(added.get("defendantId").asText()) && defendant.path("offences").size() > 1) {
                    final ArrayNode offences = (ArrayNode) defendant.get("offences");
                    for (int i = 0; i < offences.size(); i++) {
                        if (offences.get(i).path("id").asText().equals(added.get("offenceId").asText())) {
                            return Optional.of(offences.remove(i));
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** {@code Case.hearingIds}: the hearings the case is listed in. */
    private Case prosecutionCase(final UUID caseId) {
        final List<Object> events = new ArrayList<>();
        jdbcTemplate.queryForList("select distinct hearing_id from listed_cases where case_id = ? order by hearing_id", UUID.class, caseId)
                .forEach(hearingId -> events.add(HearingAddedToCase.hearingAddedToCase().withCaseId(caseId).withHearingId(hearingId).build()));
        return replay(new Case(), events);
    }

    /** {@code Application.hearingIds}: the hearings the application is listed in. */
    private Application application(final UUID applicationId) {
        final List<Object> events = new ArrayList<>();
        jdbcTemplate.queryForList("select distinct hearing_id from court_applications where application_id = ? order by hearing_id", UUID.class, applicationId)
                .forEach(hearingId -> events.add(CourtApplicationAddedToHearing.courtApplicationAddedToHearing()
                        .withApplicationId(applicationId).withHearingId(hearingId).build()));
        return replay(new Application(), events);
    }

    /** {@code ListingNote.exists}: the note row. */
    private ListingNote listingNote(final UUID noteId) {
        final List<Object> events = new ArrayList<>();
        final Notes note = notesRepository.findOptionalById(noteId);
        if (note != null) {
            events.add(CreatedListingNote.createdListingNote().withId(noteId).withCourtRoomId(note.getCourtRoomId())
                    .withHearingDate(note.getDate().toString()).withNoteDescription(note.getNote()).build());
        }
        return replay(new ListingNote(), events);
    }

    /** {@code PublishCourtListRequestAggregate.weekCommencing}, from the request ({@link ViewstoreSupplementProjector}). */
    private PublishCourtListRequestAggregate publishCourtListRequest(final UUID requestId) {
        final List<Object> events = new ArrayList<>();
        viewstoreSupplementProjector.state(requestId, PUBLISH_COURT_LIST_REQUEST).ifPresent(state -> events.add(
                PublishCourtListRequested.publishCourtListRequested().withPublishCourtListRequestId(requestId)
                        .withWeekCommencing(state.path("weekCommencing").asBoolean()).build()));
        return replay(new PublishCourtListRequestAggregate(), events);
    }

    /**
     * {@code SeedHearingAggregate}'s maps ({@link ViewstoreSupplementProjector}), each restored by the event that fills
     * it: seeded/existing by hearing day; previous (and the seeding hearing) by a delete for a day that has no
     * seeded hearings, so that it removes nothing; current last, so that no delete clears it.
     */
    private SeedHearingAggregate seedHearing(final UUID seedingHearingId) {
        final List<Object> events = new ArrayList<>();
        viewstoreSupplementProjector.state(seedingHearingId, SEED_HEARING).ifPresent(state -> {
            fields(state.get("seeded")).forEachRemaining(day -> day.getValue().forEach(hearingId -> events.add(
                    NextHearingRequested.nextHearingRequested().withHearingDay(day.getKey())
                            .withHearing(HearingListingNeeds.hearingListingNeeds().withId(fromString(hearingId.asText())).build()).build())));
            fields(state.get("existing")).forEachRemaining(day -> day.getValue().forEach(hearingId -> events.add(
                    UpdateExistingHearingRequested.updateExistingHearingRequested().withHearingDay(day.getKey())
                            .withHearingId(fromString(hearingId.asText())).build())));
            final UUID seedingHearing = state.hasNonNull("seedingHearingId") ? fromString(state.get("seedingHearingId").asText()) : null;
            state.get("previous").forEach(hearingId -> events.add(DeleteNextHearingRequested.deleteNextHearingRequested()
                    .withHearingDay(noSeededDay(state)).withHearingId(fromString(hearingId.asText())).withSeedingHearingId(seedingHearing).build()));
            state.get("current").forEach(hearingId -> events.add(NextHearingReplaced.nextHearingReplaced()
                    .withNewHearingId(fromString(hearingId.asText())).withSeedingHearingId(seedingHearing).build()));
        });
        return replay(new SeedHearingAggregate(), events);
    }

    private static String noSeededDay(final JsonNode state) {
        String day = "none";
        while (state.get("seeded").has(day)) {
            day = day + "-";
        }
        return day;
    }

    private static Iterator<Map.Entry<String, JsonNode>> fields(final JsonNode node) {
        return node.properties().iterator();
    }

    private static <T extends Aggregate> T replay(final T aggregate, final List<Object> events) {
        events.forEach(aggregate::apply);
        return aggregate;
    }

    private <T> T treeToValue(final JsonNode json, final Class<T> type) {
        try {
            return objectMapper.treeToValue(json, type);
        } catch (final JsonProcessingException e) {
            throw new IllegalStateException("cannot read " + type.getSimpleName() + " from the viewstore", e);
        }
    }
}
