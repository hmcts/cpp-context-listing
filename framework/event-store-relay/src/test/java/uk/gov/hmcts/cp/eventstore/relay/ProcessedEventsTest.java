package uk.gov.hmcts.cp.eventstore.relay;

import static org.assertj.core.api.Assertions.assertThat;

import uk.gov.hmcts.cp.eventstore.relay.test.FrameworkSchemas;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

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
class ProcessedEventsTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static DataSource viewstoreDataSource;
    JdbcTemplate viewstore;
    TransactionTemplate tx;

    @BeforeAll
    static void database() {
        viewstoreDataSource = FrameworkSchemas.database(POSTGRES, "viewstore");
        FrameworkSchemas.createRelayTables(new JdbcTemplate(viewstoreDataSource));
    }

    @BeforeEach
    void clean() {
        viewstore = new JdbcTemplate(viewstoreDataSource);
        tx = new TransactionTemplate(new DataSourceTransactionManager(viewstoreDataSource));
        viewstore.execute("truncate event_relay_processed");
    }

    ProcessedEvents processedEvents(final String component) {
        return new ProcessedEvents(viewstore, component, Duration.ofDays(1));
    }

    @Test
    void aCopyOfAnEventIsRecognisedAndAnotherComponentStillGetsIt() {
        final UUID event = UUID.randomUUID();

        assertThat(processedEvents("EVENT_PROCESSOR").firstDelivery(event, "listing.event.x")).isTrue();
        assertThat(processedEvents("EVENT_PROCESSOR").firstDelivery(event, "listing.event.x")).isFalse();
        assertThat(processedEvents("OTHER_PROCESSOR").firstDelivery(event, "listing.event.x")).isTrue();
    }

    @Test
    void aFailedAttemptLeavesNoRecordSoTheRedeliveryIsHandled() {
        final UUID event = UUID.randomUUID();
        final ProcessedEvents processed = processedEvents("EVENT_PROCESSOR");

        tx.executeWithoutResult(status -> {
            assertThat(processed.firstDelivery(event, "listing.event.x")).isTrue();
            status.setRollbackOnly();   // the handler failed
        });

        final Boolean handledOnRedelivery = tx.execute(status -> processed.firstDelivery(event, "listing.event.x"));
        assertThat(handledOnRedelivery).isTrue();
    }

    @Test
    void twoDeliveriesAtOnceAreHandledOnce() throws Exception {
        final UUID event = UUID.randomUUID();
        final ProcessedEvents processed = processedEvents("EVENT_PROCESSOR");
        final CountDownLatch firstInserted = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);

        final CompletableFuture<Boolean> first = CompletableFuture.supplyAsync(() -> tx.execute(status -> {
            final boolean handled = processed.firstDelivery(event, "listing.event.x");
            firstInserted.countDown();
            await(release);
            return handled;
        }));
        assertThat(firstInserted.await(10, TimeUnit.SECONDS)).isTrue();
        final CompletableFuture<Boolean> second = CompletableFuture.supplyAsync(() -> tx.execute(status -> processed.firstDelivery(event, "listing.event.x")));
        Thread.sleep(300);
        assertThat(second).isNotDone();   // waits for the first transaction
        release.countDown();

        assertThat(first.get(10, TimeUnit.SECONDS)).isTrue();
        assertThat(second.get(10, TimeUnit.SECONDS)).isFalse();
    }

    @Test
    void oldRecordsArePurged() {
        final Instant now = Instant.parse("2026-12-01T12:00:00Z");
        viewstore.update("insert into event_relay_processed values (?, 'EVENT_PROCESSOR', ?), (?, 'EVENT_PROCESSOR', ?)",
                UUID.randomUUID(), Timestamp.from(now.minus(Duration.ofDays(2))), UUID.randomUUID(), Timestamp.from(now.minus(Duration.ofHours(1))));

        new ProcessedEvents(viewstore, "EVENT_PROCESSOR", Duration.ofDays(1), Clock.fixed(now, ZoneOffset.UTC))
                .firstDelivery(UUID.randomUUID(), "listing.event.x");

        assertThat(viewstore.queryForObject("select count(*) from event_relay_processed", Integer.class)).isEqualTo(2);
    }

    private static void await(final CountDownLatch latch) {
        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
