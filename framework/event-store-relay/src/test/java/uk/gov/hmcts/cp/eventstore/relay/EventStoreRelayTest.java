package uk.gov.hmcts.cp.eventstore.relay;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import uk.gov.hmcts.cp.eventstore.relay.test.FrameworkSchemas;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class EventStoreRelayTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static DataSource viewstoreDataSource;
    static DataSource eventStoreDataSource;
    JdbcTemplate viewstore;
    JdbcTemplate eventStore;
    TransactionTemplate viewstoreTx;
    final List<RelayedEvent> published = new ArrayList<>();
    final RelaySettings settings = RelaySettings.of("listing", true, "listing").withBatchSize(2);

    @BeforeAll
    static void databases() {
        viewstoreDataSource = FrameworkSchemas.database(POSTGRES, "viewstore");
        eventStoreDataSource = FrameworkSchemas.database(POSTGRES, "eventstore");
        FrameworkSchemas.createStreamStatus(new JdbcTemplate(viewstoreDataSource));
        FrameworkSchemas.createRelayTables(new JdbcTemplate(viewstoreDataSource));
        FrameworkSchemas.createEventStore(new JdbcTemplate(eventStoreDataSource));
    }

    @BeforeEach
    void clean() {
        viewstore = new JdbcTemplate(viewstoreDataSource);
        eventStore = new JdbcTemplate(eventStoreDataSource);
        viewstoreTx = new TransactionTemplate(new DataSourceTransactionManager(viewstoreDataSource));
        viewstore.execute("truncate stream_status, event_outbox, event_relay_state");
        eventStore.execute("drop trigger if exists queue_publish on event_log; truncate event_log, event_stream, publish_queue");
        published.clear();
    }

    EventStoreRelay relay() {
        return new EventStoreRelay(eventStoreDataSource, viewstore, viewstoreTx, published::add, settings);
    }

    OutboxWriter writer(final Runnable afterCommit) {
        return new OutboxWriter(viewstore, new StreamStatus(viewstore, "listing", "EVENT_LISTENER"), afterCommit);
    }

    void command(final UUID stream, final String... names) {
        final OutboxWriter writer = writer(() -> { });
        viewstoreTx.executeWithoutResult(tx -> {
            final List<OutboxEvent> events = new ArrayList<>();
            for (final String name : names) {
                final long position = writer.nextPosition(stream);
                events.add(OutboxEvent.pending(UUID.randomUUID(), stream, position, name, "{\"position\":" + position + "}", "{}",
                        Instant.now().truncatedTo(ChronoUnit.MILLIS)));
            }
            writer.write(events);
        });
    }

    void wildflyEvent(final UUID stream, final long position, final Long eventNumber) {
        eventStore.update("insert into event_log (id, stream_id, position_in_stream, name, metadata, payload, date_created, event_number, "
                        + "previous_event_number, is_published) values (?, ?, ?, 'x.wildfly', '{}', '{}', ?, ?, ?, ?)",
                UUID.randomUUID(), stream, position, Timestamp.from(Instant.now()), eventNumber, eventNumber == null ? null : eventNumber - 1,
                eventNumber != null);
    }

    @Test
    void copiesTheOutboxIntoTheEventStoreNumberedAfterTheExistingEventsAndPublishesInThatOrder() {
        final UUID a = UUID.randomUUID();
        final UUID b = UUID.randomUUID();
        wildflyEvent(UUID.randomUUID(), 1, 41L);
        command(a, "e.one", "e.two");
        command(b, "e.three");

        assertThat(relay().relayAll()).isEqualTo(3);

        final List<Map<String, Object>> rows = eventStore.queryForList(
                "select name, stream_id, position_in_stream, event_number, previous_event_number, is_published, event_status "
                        + "from event_log where event_number > 41 order by event_number");
        assertThat(rows).extracting(r -> r.get("name")).containsExactly("e.one", "e.two", "e.three");
        assertThat(rows).extracting(r -> r.get("event_number")).containsExactly(42L, 43L, 44L);
        assertThat(rows).extracting(r -> r.get("previous_event_number")).containsExactly(41L, 42L, 43L);
        assertThat(rows).extracting(r -> r.get("position_in_stream")).containsExactly(1L, 2L, 1L);
        assertThat(rows).allSatisfy(r -> {
            assertThat(r.get("is_published")).isEqualTo(true);
            assertThat(r.get("event_status")).isEqualTo("HEALTHY");
        });
        assertThat(eventStore.queryForObject("select count(*) from event_stream where stream_id in (?, ?) and active", Long.class, a, b)).isEqualTo(2);
        assertThat(eventStore.queryForObject("select count(*) from publish_queue", Long.class)).isZero();
        assertThat(published).extracting(RelayedEvent::eventNumber).containsExactly(42L, 43L, 44L);
        assertThat(viewstore.queryForObject("select count(*) from event_outbox", Long.class)).isZero();
        assertThat(relay().state().watermark()).isEqualTo(44);
    }

    @Test
    void positionsAreContiguousPerStreamAndKeepTheListenerRowUpToDate() {
        final UUID stream = UUID.randomUUID();
        command(stream, "e.one", "e.two");
        command(stream, "e.three");

        assertThat(viewstore.queryForList("select position_in_stream from event_outbox order by id", Long.class)).containsExactly(1L, 2L, 3L);
        final Map<String, Object> status = viewstore.queryForMap("select position, latest_known_position, is_up_to_date from stream_status "
                + "where stream_id = ? and source = 'listing' and component = 'EVENT_LISTENER'", stream);
        assertThat(status).containsEntry("position", 3L).containsEntry("latest_known_position", 3L).containsEntry("is_up_to_date", true);
    }

    @Test
    void aBatchRetriedAfterACrashKeepsItsNumbersAndIsPublishedAgain() {
        final UUID stream = UUID.randomUUID();
        command(stream, "e.one");
        final EventStoreRelay failing = new EventStoreRelay(eventStoreDataSource, viewstore, viewstoreTx, event -> {
            throw new IllegalStateException("broker down");
        }, settings);
        assertThatThrownBy(failing::relayAll).hasMessageContaining("broker down");
        assertThat(eventStore.queryForObject("select event_number from event_log where stream_id = ?", Long.class, stream)).isEqualTo(1L);

        assertThat(relay().relayAll()).isEqualTo(1);

        assertThat(eventStore.queryForObject("select count(*) from event_log", Long.class)).isEqualTo(1);
        assertThat(published).extracting(RelayedEvent::eventNumber).containsExactly(1L);
    }

    @Test
    void anotherEventAtTheSameStreamPositionIsADivergenceAndNothingIsLost() {
        final UUID stream = UUID.randomUUID();
        wildflyEvent(stream, 1, 1L);
        command(stream, "e.one");   // stream_status knew nothing of position 1: the stores disagree

        assertThatThrownBy(() -> relay().relayAll()).isInstanceOf(EventStoreDivergedException.class);
        assertThat(viewstore.queryForObject("select count(*) from event_outbox", Long.class)).isEqualTo(1);
        assertThat(published).isEmpty();
    }

    @Test
    void catchUpFinishesWildFlysWorkThenHandsOverEverythingAfterTheWatermarkInOrder() {
        final UUID stream = UUID.randomUUID();
        command(stream, "e.mine");
        relay().relayAll();                                // watermark 1
        published.clear();
        wildflyEvent(stream, 2, 2L);                       // WildFly ran: numbered, published
        wildflyEvent(stream, 3, 3L);                       // numbered, still queued
        eventStore.update("insert into publish_queue (event_log_id, date_queued) select id, now() from event_log where event_number = 3");
        wildflyEvent(stream, 4, null);                     // not even numbered

        final List<String> handled = new ArrayList<>();
        final AtomicInteger streamSize = new AtomicInteger();
        final int applied = relay().catchUp((event, reader) -> {
            handled.add(event.event().positionInStream() + "@" + event.eventNumber());
            streamSize.set(reader.stream(stream, event.eventNumber()).size());
        });

        assertThat(applied).isEqualTo(3);
        assertThat(handled).containsExactly("2@2", "3@3", "4@4");
        assertThat(streamSize.get()).isEqualTo(4);
        assertThat(published).extracting(RelayedEvent::eventNumber).containsExactly(3L, 4L);
        assertThat(eventStore.queryForObject("select count(*) from publish_queue", Long.class)).isZero();
        assertThat(eventStore.queryForObject("select previous_event_number from event_log where event_number = 4", Long.class)).isEqualTo(3L);
        assertThat(relay().state().watermark()).isEqualTo(4);
        assertThat(relay().catchUp((event, reader) -> handled.add("again"))).isZero();
    }

    @Test
    void aWatermarkBeyondAnEmptiedEventLogIsMovedBackSoLaterWildFlyEventsAreNotSkipped() {
        relay().state().moveTo(50);                      // event_log was emptied (as test stacks do)
        final UUID stream = UUID.randomUUID();
        wildflyEvent(stream, 1, 1L);
        wildflyEvent(stream, 2, 2L);
        relay().state().moveTo(1);
        relay().state().moveTo(50);

        final List<Long> handled = new ArrayList<>();
        relay().catchUp((event, reader) -> handled.add(event.eventNumber()));

        assertThat(handled).isEmpty();                   // what is there was handled before the watermark moved on
        assertThat(relay().state().watermark()).isEqualTo(2);
        wildflyEvent(stream, 3, 3L);
        relay().catchUp((event, reader) -> handled.add(event.eventNumber()));
        assertThat(handled).containsExactly(3L);
    }

    @Test
    void startUpCatchesUpBeforeRelayingItsOwnLeftovers() {
        final UUID mine = UUID.randomUUID();
        final UUID theirs = UUID.randomUUID();
        command(mine, "e.mine");                         // committed, not relayed before the stop
        wildflyEvent(theirs, 1, 1L);                     // WildFly ran meanwhile
        final List<Long> caughtUp = new ArrayList<>();
        final EventStoreRelayLifecycle lifecycle = new EventStoreRelayLifecycle(relay(), new StreamStatus(viewstore, "listing", "EVENT_LISTENER"),
                (event, reader) -> caughtUp.add(event.eventNumber()), settings);
        lifecycle.start();
        lifecycle.stop();

        assertThat(caughtUp).containsExactly(1L);
        assertThat(eventStore.queryForObject("select event_number from event_log where stream_id = ?", Long.class, mine)).isEqualTo(2L);
    }

    @Test
    void applyIfNextMovesTheListenerOnlyToItsNextPosition() {
        final StreamStatus status = new StreamStatus(viewstore, "listing", "EVENT_LISTENER");
        final UUID stream = UUID.randomUUID();
        assertThat(status.applyIfNext(stream, 2)).isFalse();
        assertThat(status.applyIfNext(stream, 1)).isTrue();
        assertThat(status.applyIfNext(stream, 1)).isFalse();
        assertThat(status.applyIfNext(stream, 2)).isTrue();
        assertThat(status.position(stream)).isEqualTo(2);
        assertThat(status.tableExists()).isTrue();
    }

    @Test
    void refusesToStartWhenATriggerWouldQueueRelayedEvents() {
        eventStore.execute("create trigger queue_publish after insert on event_log for each row execute procedure update_publish_queue()");
        final EventStoreRelayLifecycle lifecycle = new EventStoreRelayLifecycle(relay(), new StreamStatus(viewstore, "listing", "EVENT_LISTENER"), (e, r) -> { }, settings);
        assertThatThrownBy(lifecycle::start).hasMessageContaining("queue_publish");
    }

    @Test
    void turningSyncOffDrainsTheOutboxAndIsOneWay() {
        command(UUID.randomUUID(), "e.one");
        final RelaySettings off = RelaySettings.of("listing", false, "listing");
        new EventStoreRelayLifecycle(relay(), new StreamStatus(viewstore, "listing", "EVENT_LISTENER"), (e, r) -> { }, off).start();

        assertThat(eventStore.queryForObject("select count(*) from event_log", Long.class)).isEqualTo(1);
        assertThat(relay().state().syncStoppedAt()).hasValue(1);
        assertThatThrownBy(() -> new EventStoreRelayLifecycle(relay(), new StreamStatus(viewstore, "listing", "EVENT_LISTENER"), (e, r) -> { }, settings).start())
                .hasMessageContaining("cannot be turned back on");
    }

    @Test
    void theRelayRunsAfterCommitNotAfterRollback() {
        final AtomicInteger runs = new AtomicInteger();
        final OutboxWriter writer = writer(runs::incrementAndGet);
        final UUID stream = UUID.randomUUID();
        viewstoreTx.executeWithoutResult(tx -> {
            writer.write(List.of(OutboxEvent.pending(UUID.randomUUID(), stream, writer.nextPosition(stream), "e", "{}", "{}", Instant.now())));
            tx.setRollbackOnly();
        });
        assertThat(runs).hasValue(0);
        assertThat(new StreamStatus(viewstore, "listing", "EVENT_LISTENER").position(stream)).isZero();

        viewstoreTx.executeWithoutResult(tx ->
                writer.write(List.of(OutboxEvent.pending(UUID.randomUUID(), stream, writer.nextPosition(stream), "e", "{}", "{}", Instant.now()))));
        assertThat(runs).hasValue(1);

        // a command with several events: one batch, one run
        viewstoreTx.executeWithoutResult(tx -> writer.write(List.of(
                OutboxEvent.pending(UUID.randomUUID(), stream, writer.nextPosition(stream), "e", "{}", "{}", Instant.now()),
                OutboxEvent.pending(UUID.randomUUID(), stream, writer.nextPosition(stream), "e", "{}", "{}", Instant.now()))));
        assertThat(runs).hasValue(2);
        assertThat(viewstore.queryForList("select position_in_stream from event_outbox order by id", Long.class)).containsExactly(1L, 2L, 3L);
    }

    @Test
    void severalPodsRelayingTheSameOutboxNeverDuplicateAndKeepNumbersContiguous() throws Exception {
        final List<RelayedEvent> publishedByAll = java.util.Collections.synchronizedList(new ArrayList<>());
        final java.util.concurrent.ExecutorService pods = java.util.concurrent.Executors.newFixedThreadPool(12);
        final List<UUID> streams = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        final java.util.concurrent.atomic.AtomicBoolean writing = new java.util.concurrent.atomic.AtomicBoolean(true);
        final List<java.util.concurrent.Future<?>> work = new ArrayList<>();
        for (int w = 0; w < 8; w++) {             // commands arriving on every pod
            final int writer = w;
            work.add(pods.submit(() -> {
                for (int i = 0; i < 25; i++) {
                    command(streams.get((writer + i) % streams.size()), "e." + writer + "." + i);
                }
            }));
        }
        final List<java.util.concurrent.Future<?>> relays = new ArrayList<>();
        for (int p = 0; p < 4; p++) {             // a relay on each of four pods
            final EventStoreRelay pod = new EventStoreRelay(eventStoreDataSource, viewstore, viewstoreTx, publishedByAll::add, settings);
            relays.add(pods.submit(() -> {
                while (writing.get() || pod.pending() > 0) {
                    pod.relayAll();
                }
                return null;
            }));
        }
        for (final java.util.concurrent.Future<?> f : work) {
            f.get();
        }
        writing.set(false);
        for (final java.util.concurrent.Future<?> f : relays) {
            f.get();
        }
        pods.shutdown();

        final List<Long> numbers = eventStore.queryForList("select event_number from event_log order by event_number", Long.class);
        assertThat(numbers).hasSize(200);
        assertThat(numbers).containsExactlyElementsOf(java.util.stream.LongStream.rangeClosed(1, 200).boxed().toList());
        assertThat(eventStore.queryForObject("select count(*) from event_log where previous_event_number <> event_number - 1", Long.class)).isZero();
        assertThat(publishedByAll).hasSize(200);
        assertThat(publishedByAll).extracting(e -> e.event().eventId()).doesNotHaveDuplicates();
        for (final UUID stream : streams) {
            // within a stream, positions are contiguous and follow event_number order
            final List<Long> positions = eventStore.queryForList(
                    "select position_in_stream from event_log where stream_id = ? order by event_number", Long.class, stream);
            assertThat(positions).containsExactlyElementsOf(java.util.stream.LongStream.rangeClosed(1, positions.size()).boxed().toList());
        }
        assertThat(viewstore.queryForObject("select count(*) from event_outbox", Long.class)).isZero();
        assertThat(relay().state().watermark()).isEqualTo(200);
    }

    @Test
    void theRelayWaitsWhileAnotherRelayHoldsTheLock() throws Exception {
        command(UUID.randomUUID(), "e.one");
        final java.util.concurrent.ExecutorService pod = java.util.concurrent.Executors.newSingleThreadExecutor();
        try (java.sql.Connection other = eventStoreDataSource.getConnection();
             java.sql.Statement lock = other.createStatement()) {
            lock.execute("select pg_advisory_lock(42)");
            final java.util.concurrent.Future<Integer> relayed = pod.submit(() -> relay().relayAll());
            Thread.sleep(500);
            assertThat(relayed).isNotDone();
            assertThat(published).isEmpty();
            lock.execute("select pg_advisory_unlock(42)");
            assertThat(relayed.get(10, java.util.concurrent.TimeUnit.SECONDS)).isEqualTo(1);
        } finally {
            pod.shutdown();
        }
        assertThat(published).hasSize(1);
    }

    @Test
    void theCommittingThreadNeverRelaysTheRelayThreadDoes() throws Exception {
        final List<String> publishingThreads = java.util.Collections.synchronizedList(new ArrayList<>());
        final EventStoreRelay relay = new EventStoreRelay(eventStoreDataSource, viewstore, viewstoreTx,
                event -> publishingThreads.add(Thread.currentThread().getName()), settings);
        final EventStoreRelayLifecycle lifecycle = new EventStoreRelayLifecycle(relay, new StreamStatus(viewstore, "listing", "EVENT_LISTENER"),
                (e, r) -> { }, settings);
        lifecycle.start();
        final OutboxWriter writer = writer(lifecycle::requestRun);
        final UUID stream = UUID.randomUUID();
        viewstoreTx.executeWithoutResult(tx ->
                writer.write(List.of(OutboxEvent.pending(UUID.randomUUID(), stream, writer.nextPosition(stream), "e", "{}", "{}", Instant.now()))));
        for (int i = 0; i < 50 && publishingThreads.isEmpty(); i++) {
            Thread.sleep(100);
        }
        lifecycle.stop();

        assertThat(publishingThreads).containsExactly("event-store-relay");
    }

    @Test
    void theLifecycleRelaysAfterEachCommitAndDrainsOnStop() throws Exception {
        final EventStoreRelayLifecycle lifecycle = new EventStoreRelayLifecycle(relay(), new StreamStatus(viewstore, "listing", "EVENT_LISTENER"),
                (e, r) -> { }, settings);
        lifecycle.start();
        final OutboxWriter writer = writer(lifecycle::requestRun);
        final UUID stream = UUID.randomUUID();
        viewstoreTx.executeWithoutResult(tx ->
                writer.write(List.of(OutboxEvent.pending(UUID.randomUUID(), stream, writer.nextPosition(stream), "e", "{}", "{}", Instant.now()))));
        for (int i = 0; i < 50 && published.isEmpty(); i++) {
            Thread.sleep(100);
        }
        assertThat(published).hasSize(1);
        lifecycle.stop();
        assertThat(lifecycle.isRunning()).isFalse();
    }
}
