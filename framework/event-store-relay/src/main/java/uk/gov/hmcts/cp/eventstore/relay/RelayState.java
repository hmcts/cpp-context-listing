package uk.gov.hmcts.cp.eventstore.relay;

import java.util.OptionalLong;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The relay's row in {@code event_relay_state} (viewstore): the watermark, i.e. the highest {@code event_number}
 * this runtime has handled, and the one-way "sync stopped" marker.
 */
public class RelayState {

    private final JdbcTemplate viewstore;
    private final String name;

    public RelayState(final JdbcTemplate viewstore, final String name) {
        this.viewstore = viewstore;
        this.name = name;
    }

    public long watermark() {
        ensureRow();
        final Long value = viewstore.queryForObject("select last_event_number from event_relay_state where name = ?", Long.class, name);
        return value == null ? 0 : value;
    }

    /**
     * Sets the watermark. Only called under the relay's advisory lock, where event numbers are assigned in
     * increasing order, so this is the highest number handled.
     */
    public void moveTo(final long eventNumber) {
        ensureRow();
        viewstore.update("update event_relay_state set last_event_number = ?, updated_at = now() where name = ?", eventNumber, name);
    }

    public OptionalLong syncStoppedAt() {
        ensureRow();
        return viewstore.query("select sync_stopped_at from event_relay_state where name = ? and sync_stopped_at is not null",
                (rs, n) -> rs.getLong(1), name).stream().mapToLong(Long::longValue).findFirst();
    }

    /** Records, once, the event number at which keeping the event store in sync stopped. */
    public void stopSync() {
        ensureRow();
        viewstore.update("update event_relay_state set sync_stopped_at = last_event_number, updated_at = now() "
                + "where name = ? and sync_stopped_at is null", name);
    }

    private void ensureRow() {
        viewstore.update("insert into event_relay_state (name) values (?) on conflict do nothing", name);
    }
}
