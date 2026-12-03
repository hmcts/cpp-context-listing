package uk.gov.moj.cpp.listing.config;

import uk.gov.hmcts.cp.eventstore.relay.EventStoreRelay;
import uk.gov.hmcts.cp.eventstore.relay.EventStoreRelayLifecycle;
import uk.gov.hmcts.cp.eventstore.relay.OutboxWriter;
import uk.gov.hmcts.cp.eventstore.relay.RelaySettings;
import uk.gov.hmcts.cp.eventstore.relay.StreamStatus;
import uk.gov.moj.cpp.listing.aggregate.ViewstoreSupplementProjector;
import uk.gov.justice.services.core.dispatcher.DispatcherCache;
import uk.gov.justice.services.messaging.jms.JmsEnvelopeSender;
import uk.gov.moj.cpp.listing.eventstore.ListingCatchUpHandler;
import uk.gov.moj.cpp.listing.eventstore.ListingEventPublisher;

import java.time.Duration;
import java.util.Set;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Keeps listing's framework event store in sync so the old WildFly WAR can be redeployed at any time
 * (doc/DESIGN.md §6; D19–D24), using the reusable relay module ({@code framework/event-store-relay}).
 * {@code LISTING_WILDFLY_ROLLBACK_SUPPORT} switches it: on (default), commands write the outbox and the relay
 * stores, numbers and publishes their events; off, events are published directly and nothing is stored (one-way).
 */
@Configuration(proxyBeanMethods = false)
public class EventStoreRelayConfiguration {

    static final String SOURCE = "listing";

    @Bean
    public RelaySettings relaySettings(@Value("${listing.wildfly-rollback-support:true}") final boolean enabled,
                                       @Value("${listing.relay.batch-size:500}") final int batchSize,
                                       @Value("${listing.relay.poll-interval:5s}") final Duration pollInterval) {
        return RelaySettings.of(SOURCE, enabled, SOURCE).withBatchSize(batchSize).withPollInterval(pollInterval);
    }

    @Bean
    public StreamStatus streamStatus(final JdbcTemplate jdbcTemplate, final RelaySettings settings) {
        return new StreamStatus(jdbcTemplate, settings.source(), settings.component());
    }

    /**
     * The event-store database (listingeventstore). Not a {@code DataSource} bean, so Spring Boot's own viewstore
     * datasource is unaffected. No connection is made until the relay needs one; it must be a direct or
     * session-pooled connection (the relay holds a session advisory lock).
     */
    @Bean(destroyMethod = "close")
    public EventStoreDatabase eventStoreDatabase(@Value("${listing.eventstore.datasource.url}") final String url,
                                                 @Value("${listing.eventstore.datasource.username}") final String username,
                                                 @Value("${listing.eventstore.datasource.password}") final String password,
                                                 @Value("${listing.eventstore.datasource.pool-size:4}") final int poolSize) {
        final HikariConfig config = new HikariConfig();
        config.setPoolName("listing-eventstore");
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(poolSize);
        config.setInitializationFailTimeout(-1);
        return new EventStoreDatabase(new HikariDataSource(config));
    }

    @Bean
    public ListingEventPublisher listingEventPublisher(final JmsEnvelopeSender jmsEnvelopeSender) {
        return new ListingEventPublisher(jmsEnvelopeSender);
    }

    @Bean
    public EventStoreRelay eventStoreRelay(final EventStoreDatabase eventStoreDatabase, final JdbcTemplate jdbcTemplate,
                                           final PlatformTransactionManager transactionManager, final ListingEventPublisher publisher,
                                           final RelaySettings settings) {
        return new EventStoreRelay(eventStoreDatabase.dataSource(), jdbcTemplate, new TransactionTemplate(transactionManager), publisher, settings);
    }

    @Bean
    public ListingCatchUpHandler listingCatchUpHandler(final ViewstoreSupplementProjector viewstoreSupplementProjector, final StreamStatus streamStatus,
                                                       final DispatcherCache dispatcherCache, final ObjectMapper objectMapper) {
        return new ListingCatchUpHandler(viewstoreSupplementProjector, streamStatus, dispatcherCache,
                Set.copyOf(JmsRuntimeConfiguration.subscribedEventNames("EVENT_LISTENER", SOURCE)), objectMapper);
    }

    @Bean
    public EventStoreRelayLifecycle eventStoreRelayLifecycle(final EventStoreRelay relay, final StreamStatus streamStatus,
                                                             final ListingCatchUpHandler catchUpHandler, final RelaySettings settings) {
        return new EventStoreRelayLifecycle(relay, streamStatus, catchUpHandler, settings);
    }

    @Bean
    public OutboxWriter outboxWriter(final JdbcTemplate jdbcTemplate, final StreamStatus streamStatus,
                                     final EventStoreRelayLifecycle lifecycle) {
        return new OutboxWriter(jdbcTemplate, streamStatus, lifecycle::requestRun);
    }

    /** Holder for the event-store connection pool, kept out of Spring's DataSource beans. */
    public record EventStoreDatabase(HikariDataSource dataSource) implements AutoCloseable {
        @Override
        public void close() {
            dataSource.close();
        }
    }
}
