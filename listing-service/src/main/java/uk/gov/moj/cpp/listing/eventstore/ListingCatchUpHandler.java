package uk.gov.moj.cpp.listing.eventstore;

import static uk.gov.justice.services.core.annotation.Component.EVENT_LISTENER;
import static uk.gov.justice.services.core.annotation.ServiceComponentLocation.LOCAL;

import uk.gov.hmcts.cp.eventstore.relay.CatchUpHandler;
import uk.gov.hmcts.cp.eventstore.relay.RelayedEvent;
import uk.gov.hmcts.cp.eventstore.relay.StreamStatus;
import uk.gov.moj.cpp.listing.aggregate.ViewstoreSupplementProjector;
import uk.gov.justice.services.core.dispatcher.DispatcherCache;
import uk.gov.justice.services.messaging.JsonEnvelope;

import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Re-entry catch-up for listing (doc/DESIGN.md §6, D22): applies one event a WildFly deployment wrote while Spring
 * Boot was not running. {@code viewstore_supplement} is brought up to date for every event, as in the command
 * transaction; the event listener runs only where the event is its stream's next position, as WildFly's own
 * catch-up would, so events WildFly's listener already applied are not applied twice.
 * <p>A hearing deleted under WildFly has no row left to copy into its tombstone; its properties are then taken
 * from the latest event in its stream that carried the whole hearing (an approximation, recorded in §6).
 */
public class ListingCatchUpHandler implements CatchUpHandler {

    private final ViewstoreSupplementProjector viewstoreSupplementProjector;
    private final StreamStatus streamStatus;
    private final DispatcherCache dispatcherCache;
    private final Set<String> listenerEvents;
    private final ObjectMapper objectMapper;

    public ListingCatchUpHandler(final ViewstoreSupplementProjector viewstoreSupplementProjector, final StreamStatus streamStatus,
                                 final DispatcherCache dispatcherCache, final Set<String> listenerEvents, final ObjectMapper objectMapper) {
        this.viewstoreSupplementProjector = viewstoreSupplementProjector;
        this.streamStatus = streamStatus;
        this.dispatcherCache = dispatcherCache;
        this.listenerEvents = listenerEvents;
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(final RelayedEvent event, final EventLogReader eventLog) {
        final JsonEnvelope envelope = ListingEventPublisher.envelope(event);
        viewstoreSupplementProjector.project(envelope, () -> hearingFromStream(event, eventLog));
        if (streamStatus.applyIfNext(event.event().streamId(), event.event().positionInStream())
                && listenerEvents.contains(event.event().name())) {
            dispatcherCache.dispatcherFor(EVENT_LISTENER, LOCAL).dispatch(envelope);
        }
    }

    private JsonNode hearingFromStream(final RelayedEvent event, final EventLogReader eventLog) {
        final List<RelayedEvent> stream = eventLog.stream(event.event().streamId(), event.eventNumber());
        final String id = event.event().streamId().toString();
        for (int i = stream.size() - 1; i >= 0; i--) {
            final JsonNode hearing = read(stream.get(i).event().payload()).path("hearing");
            if (hearing.isObject() && id.equals(hearing.path("id").asText())) {
                return hearing;
            }
        }
        return null;
    }

    private JsonNode read(final String json) {
        try {
            return objectMapper.readTree(json);
        } catch (final JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
