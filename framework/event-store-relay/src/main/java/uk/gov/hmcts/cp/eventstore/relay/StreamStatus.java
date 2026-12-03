package uk.gov.hmcts.cp.eventstore.relay;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The framework event listener's {@code stream_status} row for each stream (viewstore). Spring Boot keeps it as
 * WildFly's listener would, so a WildFly deployment finds every stream up to date after a rollback:
 * {@code position}, {@code latest_known_position} and {@code is_up_to_date} move together.
 * <p>Must be called inside the viewstore transaction: the row lock taken by {@link #nextPosition} orders
 * concurrent commands on the same stream until that transaction ends.
 */
public class StreamStatus {

    private final JdbcTemplate viewstore;
    private final String source;
    private final String component;

    public StreamStatus(final JdbcTemplate viewstore, final String source, final String component) {
        this.viewstore = viewstore;
        this.source = source;
        this.component = component;
    }

    /** Locks the stream's row, moves it on by one and returns the new position (1 for a new stream). */
    public long nextPosition(final UUID streamId) {
        ensureRow(streamId);
        final Long position = viewstore.queryForObject("update stream_status set position = position + 1, "
                + "latest_known_position = greatest(latest_known_position, position + 1), is_up_to_date = true, updated_at = now() "
                + "where stream_id = ? and source = ? and component = ? returning position", Long.class, streamId, source, component);
        return position == null ? 0 : position;
    }

    /**
     * Moves the stream to {@code position} when that is its next one, as the framework's listener does before it
     * dispatches an event. Returns {@code false}, changing nothing, when the stream is already there or further
     * (the event was applied before) or behind a gap.
     */
    public boolean applyIfNext(final UUID streamId, final long position) {
        if (position == 1) {
            ensureRow(streamId);
        }
        return viewstore.update("update stream_status set position = ?, latest_known_position = greatest(latest_known_position, ?), "
                        + "is_up_to_date = true, updated_at = now() where stream_id = ? and source = ? and component = ? and position = ?",
                position, position, streamId, source, component, position - 1) == 1;
    }

    /** The stream's current position, 0 when it has none. */
    public long position(final UUID streamId) {
        return viewstore.query("select position from stream_status where stream_id = ? and source = ? and component = ?",
                (rs, n) -> rs.getLong(1), streamId, source, component).stream().findFirst().orElse(0L);
    }

    private void ensureRow(final UUID streamId) {
        viewstore.update("insert into stream_status (stream_id, position, source, component, updated_at, latest_known_position, is_up_to_date) "
                + "values (?, 0, ?, ?, now(), 0, true) on conflict do nothing", streamId, source, component);
    }

    /** {@code true} when the viewstore has the framework's {@code stream_status} table. */
    public boolean tableExists() {
        return Boolean.TRUE.equals(viewstore.queryForObject("select to_regclass('stream_status') is not null", Boolean.class));
    }
}
