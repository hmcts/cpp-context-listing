package uk.gov.hmcts.cp.eventstore.relay;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Called by the context's event source in the command transaction: takes each event's stream position and
 * writes the command's outbox rows, in the same commit as the viewstore. After that commit the relay is asked to run.
 */
public class OutboxWriter {

    private final JdbcTemplate viewstore;
    private final StreamStatus streamStatus;
    private final Runnable wakeRelay;

    public OutboxWriter(final JdbcTemplate viewstore, final StreamStatus streamStatus, final Runnable wakeRelay) {
        this.viewstore = viewstore;
        this.streamStatus = streamStatus;
        this.wakeRelay = wakeRelay;
    }

    /** The stream's next position, under its row lock until the transaction ends. */
    public long nextPosition(final UUID streamId) {
        return streamStatus.nextPosition(streamId);
    }

    /** Writes one command's events, in order, in one batch; the relay is asked to run once, after the commit. */
    public void write(final List<OutboxEvent> events) {
        if (events.isEmpty()) {
            return;
        }
        viewstore.batchUpdate("insert into event_outbox (event_id, stream_id, position_in_stream, name, metadata, payload, date_created) "
                + "values (?, ?, ?, ?, ?, ?, ?)", events, events.size(), (statement, event) -> {
            statement.setObject(1, event.eventId());
            statement.setObject(2, event.streamId());
            statement.setLong(3, event.positionInStream());
            statement.setString(4, event.name());
            statement.setString(5, event.metadata());
            statement.setString(6, event.payload());
            statement.setTimestamp(7, Timestamp.from(event.createdAt()));
        });
        afterCommit(wakeRelay);
    }

    /** Runs {@code action} after the current transaction commits, never after a rollback; at once when there is none. */
    public static void afterCommit(final Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
