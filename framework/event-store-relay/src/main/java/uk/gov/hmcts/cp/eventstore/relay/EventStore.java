package uk.gov.hmcts.cp.eventstore.relay;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

/**
 * The framework's event store tables, on one connection to the event-store database: every statement, the
 * advisory lock included, runs on that connection, because the lock belongs to its database session. The
 * statements are the framework's own (17.104: {@code EventInsertionStrategy}, {@code EventStreamJdbcRepository},
 * {@code LinkEventsInEventLogDatabaseAccess}, {@code AdvisoryLockDataAccess}) except that the relay writes
 * {@code event_number}, {@code previous_event_number}, {@code is_published} and {@code event_status} itself.
 */
class EventStore {

    private static final String COLUMNS = "id, stream_id, position_in_stream, name, metadata, payload, date_created, event_number, previous_event_number";

    /** An {@code event_log} row; {@code eventNumber} is -1 when the row has none yet. */
    private static final RowMapper<RelayedEvent> EVENT = (rs, n) -> {
        final OutboxEvent event = new OutboxEvent(null, rs.getObject("id", UUID.class), rs.getObject("stream_id", UUID.class),
                rs.getLong("position_in_stream"), rs.getString("name"), rs.getString("metadata"), rs.getString("payload"),
                rs.getTimestamp("date_created").toInstant());
        final long number = rs.getLong("event_number");
        final boolean numbered = !rs.wasNull();
        return new RelayedEvent(event, numbered ? number : -1, rs.getLong("previous_event_number"));
    };

    private static final ResultSetExtractor<Void> IGNORE = rs -> null;

    private final Connection connection;
    private final JdbcTemplate jdbc;

    EventStore(final Connection connection) {
        this.connection = connection;
        this.jdbc = new JdbcTemplate(new SingleConnectionDataSource(connection, true));
    }

    Connection connection() {
        return connection;
    }

    void lock(final long key) {
        jdbc.query("select pg_advisory_lock(?)", IGNORE, key);
    }

    void unlock(final long key) {
        jdbc.query("select pg_advisory_unlock(?)", IGNORE, key);
    }

    long maxEventNumber() {
        return jdbc.queryForObject("select coalesce(max(event_number), 0) from event_log", Long.class);
    }

    void insertStream(final UUID streamId, final Timestamp created) {
        jdbc.update("INSERT INTO event_stream (stream_id, date_created, active) values (?, ?, true) ON CONFLICT DO NOTHING", streamId, created);
    }

    Optional<RelayedEvent> find(final UUID id) {
        return jdbc.query("select " + COLUMNS + " from event_log where id = ?", EVENT, id).stream().findFirst();
    }

    /** Fails with {@code DuplicateKeyException} when a different event already holds the stream position: a divergence. */
    void insertEvent(final OutboxEvent event, final long eventNumber, final long previousEventNumber) {
        jdbc.update("""
                INSERT INTO event_log (id, stream_id, position_in_stream, name, metadata, payload, date_created,
                    event_number, previous_event_number, is_published, event_status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, 'HEALTHY')""",
                event.eventId(), event.streamId(), event.positionInStream(), event.name(), event.metadata(), event.payload(),
                Timestamp.from(event.createdAt()), eventNumber, previousEventNumber);
    }

    List<UUID> unnumbered(final int limit) {
        return jdbc.queryForList("SELECT id FROM event_log WHERE event_number IS NULL ORDER BY date_created LIMIT ?", UUID.class, limit);
    }

    void number(final UUID id, final long eventNumber, final long previousEventNumber) {
        jdbc.update("UPDATE event_log SET event_number = ?, previous_event_number = ? WHERE id = ?", eventNumber, previousEventNumber, id);
    }

    /** Events WildFly numbered or queued but did not publish, in event_number order. */
    List<RelayedEvent> unpublished(final List<UUID> alsoThese) throws SQLException {
        return jdbc.query("select " + COLUMNS + " from event_log where id in (select event_log_id from publish_queue) or id = any(?) "
                + "order by event_number", EVENT, connection.createArrayOf("uuid", alsoThese.toArray()));
    }

    void markPublished(final UUID id) {
        jdbc.update("DELETE FROM publish_queue WHERE event_log_id = ?", id);
        jdbc.update("UPDATE event_log SET is_published = TRUE WHERE id = ?", id);
    }

    List<RelayedEvent> after(final long eventNumber, final int limit) {
        return jdbc.query("select " + COLUMNS + " from event_log where event_number > ? order by event_number limit ?", EVENT, eventNumber, limit);
    }

    List<RelayedEvent> stream(final UUID streamId, final long toEventNumber) {
        return jdbc.query("select " + COLUMNS + " from event_log where stream_id = ? and event_number <= ? order by position_in_stream",
                EVENT, streamId, toEventNumber);
    }

    /** Triggers on event_log that call the framework's old queueing functions (they would re-queue every row). */
    List<String> queueingTriggers() {
        return jdbc.queryForList("""
                select t.tgname from pg_trigger t join pg_proc p on p.oid = t.tgfoid
                where t.tgrelid = 'event_log'::regclass and not t.tgisinternal
                  and p.proname in ('update_publish_queue', 'update_pre_publish_queue')""", String.class);
    }
}
