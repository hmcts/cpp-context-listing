package uk.gov.moj.cpp.listing.aggregate;

import static java.lang.String.format;
import static uk.gov.moj.cpp.listing.config.JmsRuntimeConfiguration.PRIVATE_EVENT_TOPIC;
import static uk.gov.justice.services.core.annotation.Component.EVENT_LISTENER;
import static uk.gov.justice.services.core.annotation.ServiceComponentLocation.LOCAL;
import static uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom;
import static uk.gov.justice.services.messaging.JsonEnvelope.metadataFrom;

import uk.gov.hmcts.cp.eventstore.relay.OutboxEvent;
import uk.gov.hmcts.cp.eventstore.relay.OutboxWriter;
import uk.gov.justice.services.core.dispatcher.DispatcherCache;
import uk.gov.justice.services.eventsourcing.source.core.EventSource;
import uk.gov.justice.services.eventsourcing.source.core.EventStream;
import uk.gov.justice.services.eventsourcing.source.core.Tolerance;
import uk.gov.justice.services.eventsourcing.source.core.exception.EventStreamException;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.Metadata;
import uk.gov.justice.services.messaging.MetadataBuilder;
import uk.gov.justice.services.messaging.jms.JmsEnvelopeSender;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * The framework's {@code EventSource}, with aggregates built from the viewstore (doc/DESIGN.md §5): the command
 * handlers are unchanged ({@code getStreamById} + {@code append}); what {@code append} does is not.
 * <ol>
 *     <li>each event gets the metadata the framework's {@code EventAppender} gave it: the stream id, the position
 *     (with rollback support on, from the stream's {@code stream_status} row, locked) and the source {@code listing};</li>
 *     <li>{@link ViewstoreSupplementProjector} records what the viewstore lacks, then the event listener handles it at
 *     once, in the command's transaction: the viewstore is current when the command commits, and a listener
 *     failure rolls the command back;</li>
 *     <li>with rollback support on (§6), the event is written to {@code event_outbox} in the same commit and the
 *     event-store relay stores, numbers and publishes it on {@code listing.event}; with it off, it is published
 *     on {@code listing.event} after commit and nothing is stored.</li>
 * </ol>
 * Aggregates are not rebuilt from events: {@code ViewStoreAggregateService} builds them from the viewstore.
 */
public class ViewStoreEventSource implements EventSource {

    static final String EVENT_SOURCE_NAME = "listing";

    private final DispatcherCache dispatcherCache;
    private final JmsEnvelopeSender jmsEnvelopeSender;
    private final ViewstoreSupplementProjector viewstoreSupplementProjector;
    private final Set<String> listenerEvents;
    private final OutboxWriter outboxWriter;

    /** @param outboxWriter keeps the event store in sync (rollback support on, §6), or {@code null} to publish directly */
    public ViewStoreEventSource(final DispatcherCache dispatcherCache, final JmsEnvelopeSender jmsEnvelopeSender,
                                final ViewstoreSupplementProjector viewstoreSupplementProjector, final Set<String> listenerEvents,
                                final OutboxWriter outboxWriter) {
        this.dispatcherCache = dispatcherCache;
        this.jmsEnvelopeSender = jmsEnvelopeSender;
        this.viewstoreSupplementProjector = viewstoreSupplementProjector;
        this.listenerEvents = listenerEvents;
        this.outboxWriter = outboxWriter;
    }

    @Override
    public EventStream getStreamById(final UUID streamId) {
        return new ViewStoreEventStream(streamId);
    }

    @Override
    public Stream<EventStream> getStreams() {
        throw new UnsupportedOperationException("listing never reads events back (doc/DESIGN.md §5)");
    }

    @Override
    public Stream<EventStream> getStreamsFrom(final long position) {
        throw new UnsupportedOperationException("listing never reads events back (doc/DESIGN.md §5)");
    }

    private long append(final UUID streamId, final Stream<JsonEnvelope> events) throws EventStreamException {
        final List<JsonEnvelope> envelopes = events.toList();
        if (envelopes.stream().anyMatch(event -> event.metadata().position().isPresent())) {
            throw new EventStreamException(format("Failed to append to stream %s. Version must be empty.", streamId));
        }
        final List<JsonEnvelope> stamped = envelopes.stream().map(event -> stamp(streamId, event)).toList();
        for (final JsonEnvelope event : stamped) {
            viewstoreSupplementProjector.project(event);
            if (listenerEvents.contains(event.metadata().name())) {
                dispatcherCache.dispatcherFor(EVENT_LISTENER, LOCAL).dispatch(event);
            }
        }
        if (outboxWriter != null) {
            // the relay stores, numbers and publishes them after commit (§6)
            outboxWriter.write(stamped.stream().map(event -> outboxEvent(streamId, event)).toList());
        } else {
            OutboxWriter.afterCommit(() -> stamped.forEach(event -> jmsEnvelopeSender.send(event, PRIVATE_EVENT_TOPIC)));
        }
        return stamped.size();
    }

    /** As the framework's {@code EventAppender}: stream id, then (with the event store kept) the position, then the source. */
    private JsonEnvelope stamp(final UUID streamId, final JsonEnvelope event) {
        MetadataBuilder metadata = metadataFrom(event.metadata()).withStreamId(streamId);
        if (outboxWriter != null) {
            metadata = metadata.withVersion(outboxWriter.nextPosition(streamId));
        }
        return envelopeFrom(metadata.withSource(EVENT_SOURCE_NAME), event.payloadAsJsonObject());
    }

    private static OutboxEvent outboxEvent(final UUID streamId, final JsonEnvelope event) {
        final Metadata metadata = event.metadata();
        return OutboxEvent.pending(metadata.id(), streamId, metadata.position().orElseThrow(), metadata.name(),
                metadata.asJsonObject().toString(), event.payloadAsJsonObject().toString(),
                metadata.createdAt().orElseThrow(() -> new IllegalArgumentException("createdAt field missing in envelope")).toInstant());
    }

    private class ViewStoreEventStream implements EventStream {

        private final UUID id;

        ViewStoreEventStream(final UUID id) {
            this.id = id;
        }

        @Override
        public long append(final Stream<JsonEnvelope> events) throws EventStreamException {
            return ViewStoreEventSource.this.append(id, events);
        }

        @Override
        public long append(final Stream<JsonEnvelope> events, final Tolerance tolerance) throws EventStreamException {
            return ViewStoreEventSource.this.append(id, events);
        }

        @Override
        public long appendAfter(final Stream<JsonEnvelope> events, final long version) throws EventStreamException {
            return ViewStoreEventSource.this.append(id, events);
        }

        @Override
        public UUID getId() {
            return id;
        }

        @Override
        public String getName() {
            return EVENT_SOURCE_NAME;
        }

        @Override
        public Stream<JsonEnvelope> read() {
            throw new UnsupportedOperationException("listing never reads events back (doc/DESIGN.md §5)");
        }

        @Override
        public Stream<JsonEnvelope> readFrom(final long version) {
            throw new UnsupportedOperationException("listing never reads events back (doc/DESIGN.md §5)");
        }

        @Override
        public Stream<JsonEnvelope> readFrom(final long version, final int pageSize) {
            throw new UnsupportedOperationException("listing never reads events back (doc/DESIGN.md §5)");
        }

        @Override
        public long size() {
            throw new UnsupportedOperationException("listing never reads events back (doc/DESIGN.md §5)");
        }

        @Override
        public long getPosition() {
            throw new UnsupportedOperationException("listing never reads events back (doc/DESIGN.md §5)");
        }
    }
}
