package uk.gov.hmcts.cp.eventstore.relay;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The consumer half of the relay's at-least-once delivery (doc/DESIGN.md §6): the relay publishes an event again
 * when it crashed after publishing and before deleting the outbox row, and a private-event processor, unlike a
 * listener, has no position check to drop the copy. Before handling an event the processor records its id here,
 * in the same viewstore transaction as its work; the second delivery finds the id and is skipped.
 * <p>Concurrent deliveries of one event: the second insert waits for the first transaction, then skips if it
 * committed and handles the event if it rolled back (a failed attempt leaves no row, so redelivery still retries).
 * Rows older than {@code retention} are deleted, at most once per {@code retention / 24}: a relay re-publishes
 * within seconds of restarting, so a short history is enough.
 */
public class ProcessedEvents {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessedEvents.class);

    private final JdbcTemplate viewstore;
    private final String component;
    private final Duration retention;
    private final Clock clock;
    private final AtomicReference<Instant> nextPurge;

    public ProcessedEvents(final JdbcTemplate viewstore, final String component, final Duration retention) {
        this(viewstore, component, retention, Clock.systemUTC());
    }

    ProcessedEvents(final JdbcTemplate viewstore, final String component, final Duration retention, final Clock clock) {
        this.viewstore = viewstore;
        this.component = component;
        this.retention = retention;
        this.clock = clock;
        this.nextPurge = new AtomicReference<>(Instant.MIN);
    }

    /**
     * Records the event as handled by this component; {@code true} the first time, {@code false} for a copy. Call
     * inside the transaction that does the work.
     */
    public boolean firstDelivery(final UUID eventId, final String eventName) {
        purgeIfDue();
        final boolean first = viewstore.update("insert into event_relay_processed (event_id, component, processed_at) values (?, ?, now()) "
                + "on conflict do nothing", eventId, component) == 1;
        if (!first) {
            LOGGER.warn("{} already handled event {} ({}): duplicate delivery skipped", component, eventId, eventName);
        }
        return first;
    }

    private void purgeIfDue() {
        final Instant now = clock.instant();
        final Instant due = nextPurge.get();
        if (now.isBefore(due) || !nextPurge.compareAndSet(due, now.plus(retention.dividedBy(24)))) {
            return;
        }
        final int purged = viewstore.update("delete from event_relay_processed where component = ? and processed_at < ?",
                component, Timestamp.from(now.minus(retention)));
        LOGGER.debug("{}: purged {} processed-event ids older than {}", component, purged, retention);
    }
}
