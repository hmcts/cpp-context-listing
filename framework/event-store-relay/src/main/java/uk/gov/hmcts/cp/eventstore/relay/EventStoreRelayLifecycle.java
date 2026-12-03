package uk.gov.hmcts.cp.eventstore.relay;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

/**
 * Runs the relay for the life of the application (doc/DESIGN.md §6, D22, D24).
 * <ul>
 *     <li><b>Start</b> (phase {@value #PHASE}: before the web server and the JMS listeners, so nothing is handled
 *     before it finishes). Enabled: refuse to start if sync was ever stopped or the event store has queueing
 *     triggers; run the re-entry catch-up; then relay, on its own thread, after every commit and on a poller. Disabled: copy and
 *     publish whatever is left in the outbox, then record, once, that sync stopped.</li>
 *     <li><b>Stop</b> (after the web server and JMS listeners): drain the outbox.</li>
 * </ul>
 */
public class EventStoreRelayLifecycle implements SmartLifecycle {

    public static final int PHASE = Integer.MIN_VALUE + 1000;

    private static final Logger LOGGER = LoggerFactory.getLogger(EventStoreRelayLifecycle.class);

    private final EventStoreRelay relay;
    private final StreamStatus streamStatus;
    private final CatchUpHandler catchUpHandler;
    private final RelaySettings settings;
    private final AtomicBoolean pending = new AtomicBoolean();
    private volatile ScheduledExecutorService executor;
    private volatile boolean running;

    public EventStoreRelayLifecycle(final EventStoreRelay relay, final StreamStatus streamStatus, final CatchUpHandler catchUpHandler,
                                    final RelaySettings settings) {
        this.relay = relay;
        this.streamStatus = streamStatus;
        this.catchUpHandler = catchUpHandler;
        this.settings = settings;
    }

    @Override
    public void start() {
        if (settings.enabled()) {
            relay.state().syncStoppedAt().ifPresent(at -> {
                throw new IllegalStateException("Keeping the event store in sync was turned off at event_number " + at
                        + "; event_log has been missing events since then, so it cannot be turned back on. "
                        + "Start with rollback support off.");
            });
            if (!streamStatus.tableExists()) {
                throw new IllegalStateException("The viewstore has no stream_status table (the framework's event-buffer schema, created by "
                        + "WildFly's viewstore Liquibase job). Keeping the event store in sync needs it; run that job, or start with "
                        + "rollback support off.");
            }
            relay.checkNoQueueingTriggers();
            // catch up first: relaying our own leftovers numbers them after anything WildFly wrote and moves the
            // watermark past it. (Leftovers from before a WildFly run conflict with its positions and stop the
            // relay as a divergence: the runbook empties the outbox before WildFly starts.)
            relay.catchUp(catchUpHandler);
            relay.relayAll();
            executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
                final Thread thread = new Thread(runnable, "event-store-relay");
                thread.setDaemon(true);
                return thread;
            });
            executor.scheduleWithFixedDelay(this::pollQuietly, settings.pollInterval().toMillis(), settings.pollInterval().toMillis(),
                    TimeUnit.MILLISECONDS);
        } else {
            final int drained = relay.pending() > 0 ? relay.relayAll() : 0;
            relay.state().stopSync();
            LOGGER.info("event-store sync is off: drained {} outbox events; sync stopped at event_number {}", drained,
                    relay.state().syncStoppedAt().orElse(0));
        }
        running = true;
    }

    /**
     * After a command commits: asks the relay thread to run soon. The committing (request) thread never relays and
     * never waits for the lock (D33); commits that arrive while a run is already queued share it.
     */
    public void requestRun() {
        final ScheduledExecutorService current = executor;
        if (current != null && pending.compareAndSet(false, true)) {
            current.execute(() -> {
                pending.set(false);
                pollQuietly();
            });
        }
    }

    private void pollQuietly() {
        try {
            relay.relayAll();
        } catch (final RuntimeException e) {
            LOGGER.error("event-store relay failed; it retries on the next commit or poll", e);
        }
    }

    @Override
    public void stop() {
        final ScheduledExecutorService current = executor;
        if (current != null) {
            current.shutdown();
            try {
                current.awaitTermination(30, TimeUnit.SECONDS);
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            final int drained = relay.relayAll();
            LOGGER.info("event-store relay stopped; drained {} outbox events", drained);
        }
        executor = null;
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return PHASE;
    }
}
