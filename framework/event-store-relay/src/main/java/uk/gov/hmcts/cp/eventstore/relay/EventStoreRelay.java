package uk.gov.hmcts.cp.eventstore.relay;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Copies committed outbox rows into the framework's event store, numbers them, publishes them and deletes them
 * (doc/DESIGN.md §6); and, at start-up, catches up on what a WildFly deployment wrote meanwhile.
 * <p>Several pods each run a relay against the same databases. A run holds the framework's advisory lock (42) on
 * one event-store connection from before it reads the outbox and {@code MAX(event_number)} until it has published
 * and deleted the outbox rows of its last batch, so relays on all pods (and a stray WildFly numbering job) take turns:
 * no event is copied or numbered twice, numbers stay contiguous and topic order follows {@code event_number}.
 * The start-up catch-up takes the same lock, so pods starting together catch up one after another. It needs a
 * direct or session-pooled connection. Only the relay's own thread runs it, never a request thread (D33).
 */
public class EventStoreRelay {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventStoreRelay.class);

    private final DataSource eventStoreDataSource;
    private final JdbcTemplate viewstore;
    private final TransactionTemplate viewstoreTransaction;
    private final RelayState state;
    private final EventPublisher publisher;
    private final RelaySettings settings;

    public EventStoreRelay(final DataSource eventStoreDataSource, final JdbcTemplate viewstore, final TransactionTemplate viewstoreTransaction,
                           final EventPublisher publisher, final RelaySettings settings) {
        this.eventStoreDataSource = eventStoreDataSource;
        this.viewstore = viewstore;
        // always a transaction of its own, never one the caller happens to have open
        this.viewstoreTransaction = new TransactionTemplate(viewstoreTransaction.getTransactionManager());
        this.viewstoreTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.state = new RelayState(viewstore, settings.name());
        this.publisher = publisher;
        this.settings = settings;
    }

    public RelayState state() {
        return state;
    }

    /** Rows waiting in the outbox (viewstore only; needs no event-store connection). */
    public long pending() {
        final Long count = viewstore.queryForObject("select count(*) from event_outbox", Long.class);
        return count == null ? 0 : count;
    }

    /** Under the lock, relays batch after batch until the outbox is empty; returns the number of events relayed. */
    public int relayAll() {
        return withLock(store -> {
            int total = 0;
            int relayed;
            while ((relayed = relayBatch(store)) > 0) {
                total += relayed;
            }
            return total;
        });
    }

    /** One batch: write and number, commit, publish, delete the outbox rows. */
    private int relayBatch(final EventStore store) throws SQLException {
        // read under the lock, in a transaction of its own (see the constructor), so a relay on another pod that
        // held the lock before us has already deleted what it relayed
        final List<OutboxEvent> batch = viewstoreTransaction.execute(tx -> viewstore.query(
                "select id, event_id, stream_id, position_in_stream, name, metadata, payload, date_created from event_outbox order by id limit ?",
                (rs, n) -> new OutboxEvent(rs.getLong("id"), rs.getObject("event_id", UUID.class),
                        rs.getObject("stream_id", UUID.class), rs.getLong("position_in_stream"), rs.getString("name"),
                        rs.getString("metadata"), rs.getString("payload"), rs.getTimestamp("date_created").toInstant()),
                settings.batchSize()));
        if (batch == null || batch.isEmpty()) {
            return 0;
        }
        final List<RelayedEvent> relayed = write(store, batch);
        relayed.forEach(publisher::publish);
        final long highest = relayed.stream().mapToLong(RelayedEvent::eventNumber).max().orElse(0);
        final Long[] ids = batch.stream().map(OutboxEvent::outboxId).toArray(Long[]::new);
        viewstoreTransaction.executeWithoutResult(tx -> {
            viewstore.update("delete from event_outbox where id = any(?)", (Object) ids);
            state.moveTo(highest);
        });
        return batch.size();
    }

    private List<RelayedEvent> write(final EventStore store, final List<OutboxEvent> batch) throws SQLException {
        return inTransaction(store, () -> {
            long number = store.maxEventNumber();
            final List<RelayedEvent> relayed = new ArrayList<>();
            for (final OutboxEvent event : batch) {
                store.insertStream(event.streamId(), Timestamp.from(event.createdAt()));
                final Optional<RelayedEvent> existing = store.find(event.eventId());
                if (existing.isPresent()) {
                    // copied before a crash: keep its numbers, publish it again (at least once, as WildFly)
                    final RelayedEvent stored = existing.get();
                    if (!stored.event().streamId().equals(event.streamId()) || stored.event().positionInStream() != event.positionInStream()
                            || stored.eventNumber() < 0) {
                        throw new EventStoreDivergedException("event " + event.eventId() + " is in event_log at a different stream position");
                    }
                    relayed.add(new RelayedEvent(event, stored.eventNumber(), stored.previousEventNumber()));
                    continue;
                }
                try {
                    store.insertEvent(event, number + 1, number);
                } catch (final DuplicateKeyException e) {
                    throw new EventStoreDivergedException("event_log already has another event at stream " + event.streamId()
                            + " position " + event.positionInStream() + " (event " + event.eventId() + ")", e);
                }
                relayed.add(new RelayedEvent(event, number + 1, number));
                number++;
            }
            return relayed;
        });
    }

    /**
     * Start-up, before traffic: finish what WildFly left (unnumbered rows, {@code publish_queue}), then hand every
     * {@code event_log} row after the watermark to {@code handler}, in {@code event_number} order. With watermark 0
     * this is the one-off backfill at the first cutover.
     */
    public int catchUp(final CatchUpHandler handler) {
        return withLock(store -> {
            final long highest = store.maxEventNumber();
            if (state.watermark() > highest) {
                // event_log is behind what this relay has handled: it was emptied (test stacks do this between
                // tests). Never happens to a production event store, which is append-only.
                LOGGER.warn("event-store catch-up: watermark {} is beyond MAX(event_number) {}; event_log was reset, watermark moved back",
                        state.watermark(), highest);
                viewstoreTransaction.executeWithoutResult(tx -> state.moveTo(highest));
            }
            finishWildFlyWork(store);
            final CatchUpHandler.EventLogReader reader = store::stream;
            int total = 0;
            List<RelayedEvent> batch;
            while (!(batch = store.after(state.watermark(), settings.batchSize())).isEmpty()) {
                final List<RelayedEvent> events = batch;
                viewstoreTransaction.executeWithoutResult(tx -> {
                    events.forEach(event -> handler.handle(event, reader));
                    state.moveTo(events.get(events.size() - 1).eventNumber());
                });
                total += events.size();
            }
            if (total > 0) {
                LOGGER.info("event-store catch-up: applied {} events written by another runtime, watermark now {}", total, state.watermark());
            }
            return total;
        });
    }

    private void finishWildFlyWork(final EventStore store) throws SQLException {
        final List<UUID> numbered = inTransaction(store, () -> {
            final List<UUID> ids = new ArrayList<>();
            long number = store.maxEventNumber();
            List<UUID> batch;
            while (!(batch = store.unnumbered(settings.batchSize())).isEmpty()) {
                for (final UUID id : batch) {
                    store.number(id, number + 1, number);
                    number++;
                    ids.add(id);
                }
            }
            return ids;
        });
        final List<RelayedEvent> unpublished = store.unpublished(numbered);
        for (final RelayedEvent event : unpublished) {
            publisher.publish(event);
            store.markPublished(event.event().eventId());
        }
        if (!numbered.isEmpty() || !unpublished.isEmpty()) {
            LOGGER.info("event-store catch-up: numbered {} and published {} events another runtime left unfinished", numbered.size(), unpublished.size());
        }
    }

    /** The framework's old queueing triggers on event_log would re-queue every relayed row; refuse to run with them. */
    public void checkNoQueueingTriggers() {
        withLock(store -> {
            final List<String> triggers = store.queueingTriggers();
            if (!triggers.isEmpty()) {
                throw new IllegalStateException("event_log has triggers " + triggers + " calling update_publish_queue()/update_pre_publish_queue(): "
                        + "every relayed event would be queued and published again by WildFly. Drop them before enabling the relay.");
            }
            return 0;
        });
    }

    /** Runs {@code work} on one event-store connection holding lock 42, waiting for the lock if another relay has it. */
    private <T> T withLock(final StoreWork<T> work) {
        try (Connection connection = eventStoreDataSource.getConnection()) {
            connection.setAutoCommit(true);
            final EventStore store = new EventStore(connection);
            store.lock(settings.lockKey());
            try {
                return work.run(store);
            } finally {
                store.unlock(settings.lockKey());
            }
        } catch (final SQLException e) {
            throw new IllegalStateException("event store: " + e.getMessage(), e);
        }
    }

    /** Runs {@code work} in one event-store transaction on the locked connection. */
    private static <T> T inTransaction(final EventStore store, final TransactionWork<T> work) throws SQLException {
        final Connection connection = store.connection();
        connection.setAutoCommit(false);
        try {
            final T result = work.run();
            connection.commit();
            return result;
        } catch (final SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    @FunctionalInterface
    private interface StoreWork<T> {
        T run(EventStore store) throws SQLException;
    }

    @FunctionalInterface
    private interface TransactionWork<T> {
        T run() throws SQLException;
    }
}
