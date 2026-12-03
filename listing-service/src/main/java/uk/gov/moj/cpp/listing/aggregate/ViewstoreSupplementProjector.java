package uk.gov.moj.cpp.listing.aggregate;

import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.moj.cpp.listing.persistence.entity.Hearing;
import uk.gov.moj.cpp.listing.persistence.repository.HearingRepository;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

import jakarta.json.JsonObject;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The aggregate state the rest of the viewstore does not hold (doc/DESIGN.md §5), kept in {@code viewstore_supplement}
 * per (stream, aggregate): current state only, not an event log. Read only by {@link ViewStoreAggregateService} when
 * it rebuilds an aggregate, never by a query. Called by {@link ViewStoreEventSource}
 * for every event, in the command's transaction, <b>before</b> the event listener handles it. Each case below
 * mirrors the aggregate's own {@code apply} for that event (named in its comment):
 * <ul>
 *     <li>{@code Hearing} — a tombstone: the five events whose listener hard-deletes the hearing row keep its
 *     last properties here, so the aggregate of a deleted or duplicate hearing is rebuilt as it was; and the
 *     offences that came by {@code OffenceAdded} ({@code OffenceIds.isNewOffence}, which no listener projects);</li>
 *     <li>{@code PublishCourtListRequestAggregate} — {@code weekCommencing} of the request;</li>
 *     <li>{@code SeedHearingAggregate} — its next-hearing maps (no listener projects them).</li>
 * </ul>
 */
public class ViewstoreSupplementProjector {

    static final String HEARING = "Hearing";
    static final String PUBLISH_COURT_LIST_REQUEST = "PublishCourtListRequestAggregate";
    static final String SEED_HEARING = "SeedHearingAggregate";

    private final JdbcTemplate jdbcTemplate;
    private final HearingRepository hearingRepository;
    private final ObjectMapper objectMapper;

    public ViewstoreSupplementProjector(final JdbcTemplate jdbcTemplate, final HearingRepository hearingRepository, final ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.hearingRepository = hearingRepository;
        this.objectMapper = objectMapper;
    }

    public void project(final JsonEnvelope event) {
        project(event, () -> null);
    }

    /**
     * As {@link #project(JsonEnvelope)}; {@code propertiesIfRowGone} gives a hearing's properties when its row has
     * already been deleted, which happens only when catching up on events another runtime applied (§6).
     */
    public void project(final JsonEnvelope event, final Supplier<JsonNode> propertiesIfRowGone) {
        final UUID streamId = event.metadata().streamId().orElseThrow();
        final JsonObject payload = event.payloadAsJsonObject();
        switch (event.metadata().name()) {
            // Hearing.onHearingMarkedAsDuplicate / onAllocatedHearingDeleted / onUnallocatedHearingDeleted: duplicate = true
            case "listing.events.hearing-marked-as-duplicate", "listing.events.allocated-hearing-deleted",
                 "listing.events.unallocated-hearing-deleted" -> tombstone(streamId, "duplicate", propertiesIfRowGone);
            // Hearing.onHearingDeleted: deleted = true when it is this hearing (isDeletingMergedUnAllocatedHearing)
            case "listing.events.hearing-deleted" -> {
                if (streamId.toString().equals(payload.getString("hearingIdToBeDeleted"))) {
                    tombstone(streamId, "deleted", propertiesIfRowGone);
                }
            }
            // no apply handler: the aggregate stays live, only the row goes
            case "listing.events.court-application-hearing-deleted" -> tombstone(streamId, null, propertiesIfRowGone);
            // Hearing.onOffenceAdded: the offence is "new" (EventToDomainConverter.buildOffenceIdsForNewOffence)
            case "listing.events.offence-added" -> updateHearing(streamId, hearing -> {
                final ArrayNode added = newOffences(hearing);
                removeOffence(added, payload.getJsonObject("offence").getString("id"));
                added.addObject().put("caseId", payload.getString("caseId")).put("defendantId", payload.getString("defendantId"))
                        .put("offenceId", payload.getJsonObject("offence").getString("id"));
            });
            // Hearing.onOffenceDeleted
            case "listing.events.offence-deleted" -> updateHearing(streamId, hearing -> removeOffence(newOffences(hearing), payload.getString("offenceId")));
            // Hearing.onHearingListed / onHearingAllocatedForListing(V2) rebuild the offence ids without the flag
            case "listing.events.hearing-listed", "listing.events.hearing-allocated-for-listing",
                 "listing.events.hearing-allocated-for-listing-v2" -> {
                if (state(streamId, HEARING).map(hearing -> !newOffences((ObjectNode) hearing).isEmpty()).orElse(false)) {
                    updateHearing(streamId, hearing -> newOffences(hearing).removeAll());
                }
            }
            // PublishCourtListRequestAggregate.recordCourtListRequested
            case "listing.event.publish-court-list-requested" ->
                    save(streamId, PUBLISH_COURT_LIST_REQUEST, objectMapper.createObjectNode().put("weekCommencing", payload.getBoolean("weekCommencing")));
            // SeedHearingAggregate.onNextHearingRequested / onUnscheduledNextHearingRequested
            case "listing.events.next-hearing-requested", "listing.events.unscheduled-next-hearing-requested" ->
                    updateSeed(streamId, seed -> addToDay(seed, "seeded", payload.getString("hearingDay"), payload.getJsonObject("hearing").getString("id")));
            // SeedHearingAggregate.onUpdateExistingHearingRequested
            case "listing.events.update-existing-hearing-requested" ->
                    updateSeed(streamId, seed -> addToDay(seed, "existing", payload.getString("hearingDay"), payload.getString("hearingId")));
            // SeedHearingAggregate.onDeleteNextHearingRequested
            case "listing.events.delete-next-hearing-requested" -> updateSeed(streamId, seed -> {
                ((ObjectNode) seed.get("seeded")).remove(payload.getString("hearingDay"));
                replaced(seed, payload.getString("seedingHearingId"), payload.getString("hearingId"));
            });
            // SeedHearingAggregate.onRemoveOffencesFromExistingHearingRequested: its
            // existingHearingIdsMapForHearingDay.remove(<a UUID>) on a String-keyed map removes nothing — kept as is
            case "listing.events.remove-offences-from-existing-hearing-requested" ->
                    updateSeed(streamId, seed -> replaced(seed, payload.getString("seedingHearingId"), payload.getString("hearingId")));
            // SeedHearingAggregate.onNextHearingReplaced
            case "listing.events.next-hearing-replaced" ->
                    updateSeed(streamId, seed -> addUnique((ArrayNode) seed.get("current"), payload.getString("newHearingId")));
            default -> {
                // nothing the viewstore lacks
            }
        }
    }

    public Optional<JsonNode> state(final UUID streamId, final String aggregate) {
        return jdbcTemplate.query("select state from viewstore_supplement where stream_id = ? and aggregate = ?",
                        (rs, rowNum) -> rs.getString(1), streamId, aggregate)
                .stream().findFirst().map(this::read);
    }

    private void tombstone(final UUID hearingId, final String flag, final Supplier<JsonNode> propertiesIfRowGone) {
        final Hearing row = hearingRepository.findBy(hearingId);
        final JsonNode properties = row != null ? row.getProperties() : propertiesIfRowGone.get();
        if (properties == null) {
            return;
        }
        updateHearing(hearingId, hearing -> {
            hearing.set("properties", properties);
            if (flag != null) {
                hearing.put(flag, true);
            }
        });
    }

    private void updateHearing(final UUID hearingId, final Consumer<ObjectNode> change) {
        final ObjectNode hearing = (ObjectNode) state(hearingId, HEARING).orElseGet(objectMapper::createObjectNode);
        change.accept(hearing);
        save(hearingId, HEARING, hearing);
    }

    private static ArrayNode newOffences(final ObjectNode hearing) {
        return hearing.has("newOffences") ? (ArrayNode) hearing.get("newOffences") : hearing.putArray("newOffences");
    }

    private static void removeOffence(final ArrayNode offences, final String offenceId) {
        for (int i = offences.size() - 1; i >= 0; i--) {
            if (offences.get(i).path("offenceId").asText().equals(offenceId)) {
                offences.remove(i);
            }
        }
    }

    private void updateSeed(final UUID streamId, final Consumer<ObjectNode> change) {
        final ObjectNode seed = (ObjectNode) state(streamId, SEED_HEARING).orElseGet(() -> {
            final ObjectNode empty = objectMapper.createObjectNode();
            empty.putObject("seeded");
            empty.putObject("existing");
            empty.putArray("previous");
            empty.putArray("current");
            return empty;
        });
        change.accept(seed);
        save(streamId, SEED_HEARING, seed);
    }

    private static void addToDay(final ObjectNode seed, final String map, final String hearingDay, final String hearingId) {
        final ObjectNode days = (ObjectNode) seed.get(map);
        addUnique(days.has(hearingDay) ? (ArrayNode) days.get(hearingDay) : days.putArray(hearingDay), hearingId);
    }

    /** previous/current bookkeeping shared by onDeleteNextHearingRequested and onRemoveOffencesFromExistingHearingRequested. */
    private static void replaced(final ObjectNode seed, final String seedingHearingId, final String hearingId) {
        seed.put("seedingHearingId", seedingHearingId);
        final ArrayNode current = (ArrayNode) seed.get("current");
        final ArrayNode previous = (ArrayNode) seed.get("previous");
        if (contains(current, hearingId)) {
            previous.removeAll();
            current.removeAll();
        }
        addUnique(previous, hearingId);
    }

    private static void addUnique(final ArrayNode set, final String value) {
        if (!contains(set, value)) {
            set.add(value);
        }
    }

    private static boolean contains(final ArrayNode set, final String value) {
        for (final JsonNode element : set) {
            if (element.asText().equals(value)) {
                return true;
            }
        }
        return false;
    }

    private void save(final UUID streamId, final String aggregate, final JsonNode state) {
        jdbcTemplate.update("insert into viewstore_supplement (stream_id, aggregate, state) values (?, ?, cast(? as jsonb)) "
                + "on conflict (stream_id, aggregate) do update set state = excluded.state", streamId, aggregate, write(state));
    }

    private String write(final JsonNode state) {
        try {
            return objectMapper.writeValueAsString(state);
        } catch (final JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private JsonNode read(final String state) {
        try {
            return objectMapper.readTree(state);
        } catch (final JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
