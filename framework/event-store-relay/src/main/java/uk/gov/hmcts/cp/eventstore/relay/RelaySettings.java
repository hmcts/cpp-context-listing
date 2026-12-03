package uk.gov.hmcts.cp.eventstore.relay;

import java.time.Duration;

/**
 * @param name         the relay's row in {@code event_relay_state} (the context name, e.g. {@code listing})
 * @param enabled      keep the event store in sync (listing: {@code LISTING_WILDFLY_ROLLBACK_SUPPORT})
 * @param source       {@code stream_status.source} of the context's event listener (the event source name)
 * @param component    {@code stream_status.component} of the context's event listener ({@code EVENT_LISTENER})
 * @param batchSize    events per relay or catch-up batch
 * @param pollInterval how often the poller looks for crash leftovers
 * @param lockKey      the framework's advisory lock key: must stay 42 ({@code EventNumberLinker.ADVISORY_LOCK_KEY})
 */
public record RelaySettings(String name, boolean enabled, String source, String component, int batchSize,
                            Duration pollInterval, long lockKey) {

    public static final long FRAMEWORK_LOCK_KEY = 42L;

    public static RelaySettings of(final String name, final boolean enabled, final String source) {
        return new RelaySettings(name, enabled, source, "EVENT_LISTENER", 500, Duration.ofSeconds(5), FRAMEWORK_LOCK_KEY);
    }

    public RelaySettings withBatchSize(final int size) {
        return new RelaySettings(name, enabled, source, component, size, pollInterval, lockKey);
    }

    public RelaySettings withPollInterval(final Duration interval) {
        return new RelaySettings(name, enabled, source, component, batchSize, interval, lockKey);
    }
}
