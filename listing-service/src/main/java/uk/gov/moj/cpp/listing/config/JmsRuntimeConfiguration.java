package uk.gov.moj.cpp.listing.config;

import static java.lang.String.join;
import static java.util.stream.Collectors.joining;
import static uk.gov.justice.services.core.annotation.Component.COMMAND_HANDLER;
import static uk.gov.justice.services.core.annotation.Component.EVENT_PROCESSOR;
import static uk.gov.justice.services.core.annotation.ServiceComponentLocation.LOCAL;

import uk.gov.hmcts.cp.eventstore.relay.ProcessedEvents;
import uk.gov.justice.services.core.dispatcher.DispatcherCache;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.jms.DefaultEnvelopeConverter;
import uk.gov.justice.services.messaging.jms.DefaultJmsEnvelopeSender;
import uk.gov.justice.services.messaging.jms.DestinationProvider;
import uk.gov.justice.services.messaging.jms.EnvelopeConverter;
import uk.gov.justice.services.messaging.jms.JmsEnvelopeSender;
import uk.gov.justice.services.messaging.jms.JmsMessagingConfiguration;
import uk.gov.justice.services.messaging.jms.JmsSender;
import uk.gov.justice.services.messaging.jms.OversizeMessageGuard;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.Destination;
import jakarta.jms.JMSException;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;

import org.apache.activemq.artemis.api.core.ActiveMQException;
import org.apache.activemq.artemis.api.core.SimpleString;
import org.apache.activemq.artemis.api.core.client.ClientSession;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;
import org.apache.activemq.artemis.jms.client.ActiveMQDestination;
import org.apache.activemq.artemis.jms.client.ActiveMQQueue;
import org.apache.activemq.artemis.jms.client.ActiveMQSession;
import org.apache.activemq.artemis.jms.client.ActiveMQTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.annotation.EnableJms;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jms.connection.SingleConnectionFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.yaml.snakeyaml.Yaml;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * JMS as the framework did it on WildFly, on Spring JMS + Artemis, with the ported framework classes:
 * <ul>
 *     <li><b>out</b>: the generated JMS remote clients ({@code RemoteEventProcessor2PublicEvent...},
 *     {@code Remote...2CommandHandler...}) call {@link JmsEnvelopeSender#send}; the message is the framework's
 *     own (a {@code TextMessage} holding the envelope JSON, {@code CPPNAME} = event name — ported
 *     {@code DefaultEnvelopeConverter}), sent by the ported {@code JmsSender};</li>
 *     <li><b>commands</b>: {@code listing.handler.command} is <b>not</b> a JMS queue any more — the command
 *     is dispatched in-process to the command handler, synchronously (plan 009 §4.2: process synchronously,
 *     still answer 202). Other destinations stay JMS;</li>
 *     <li><b>in</b>: {@link PublicEventListener} replaces the generated public-event MDB with the same
 *     durable shared subscription, topic and {@code CPPNAME} selector (doc/DESIGN.md §15), the selector
 *     built from the same {@code subscriptions-descriptor.yaml};</li>
 *     <li><b>private events</b>: listing's own events are published on {@code listing.event} by
 *     {@code ViewStoreEventSource} (no event store, doc/DESIGN.md §5); {@link PrivateEventListener}
 *     replaces the processor's generated private-event MDB (same subscription and selector). The event
 *     listener is not a JMS consumer any more: it runs in the command's transaction.</li>
 * </ul>
 */
@Configuration
@EnableJms
public class JmsRuntimeConfiguration {

    private static final Logger LOGGER = LoggerFactory.getLogger(JmsRuntimeConfiguration.class);

    /** The command handler's queue: dispatched in-process instead (plan 009 §4.2). */
    static final String COMMAND_HANDLER_QUEUE = "listing.handler.command";
    /** listing's own (private) events, as the framework's event publisher sent them. */
    public static final String PRIVATE_EVENT_TOPIC = "listing.event";
    static final String LISTING_EVENT_SOURCE = "listing";
    static final String PUBLIC_EVENT_SOURCE = "public.event.source";
    /** The generated MDBs' {@code subscriptionName}s (shared durable subscriptions). */
    static final String PUBLIC_EVENT_SUBSCRIPTION = "listing.event.processor.public.event";
    static final String PRIVATE_EVENT_SUBSCRIPTION = "listing.event.processor.listing.event";
    /** The event listener's MDB subscription on WildFly: nobody consumes it any more. */
    static final String OBSOLETE_LISTENER_SUBSCRIPTION = "listing.event.listener.listing.event";

    @Bean
    public JmsMessagingConfiguration jmsMessagingConfiguration() {
        return new JmsMessagingConfiguration();
    }

    @Bean
    public OversizeMessageGuard oversizeMessageGuard() {
        return new OversizeMessageGuard();
    }

    @Bean
    public EnvelopeConverter envelopeConverter() {
        return new DefaultEnvelopeConverter();
    }

    /**
     * The JNDI names the framework looked up are the broker's queue/topic names. Queues are listed in
     * {@code listing.jms.queues}; every other name is a topic ({@code public.event}, {@code listing.event}).
     * CPP's brokers keep WildFly's 1.x address names ({@code jms.topic.public.event}); with
     * {@code enable1xPrefixes=true} on the broker URL the destinations get those names, as
     * {@code Session.createTopic} (used by the listeners) gives them.
     */
    @Bean
    public DestinationProvider destinationProvider(@Value("${listing.jms.queues:}") final Set<String> queues,
                                                   final ConnectionFactory connectionFactory) {
        final boolean prefixes = target(connectionFactory) instanceof ActiveMQConnectionFactory artemis && artemis.isEnable1xPrefixes();
        return new DestinationProvider() {
            @Override
            protected Destination lookup(final String destinationName) {
                return queues.contains(destinationName)
                        ? new ActiveMQQueue(prefixes ? "jms.queue." + destinationName : destinationName)
                        : new ActiveMQTopic(prefixes ? "jms.topic." + destinationName : destinationName);
            }
        };
    }

    private static ConnectionFactory target(final ConnectionFactory connectionFactory) {
        return connectionFactory instanceof SingleConnectionFactory single ? single.getTargetConnectionFactory() : connectionFactory;
    }

    @Bean
    public JmsSender jmsSender() {
        return new JmsSender();
    }

    @Bean
    public JmsEnvelopeSender jmsEnvelopeSender(final JmsSender jmsSender, final DispatcherCache dispatcherCache,
                                               final PlatformTransactionManager transactionManager) {
        final JmsEnvelopeSender overJms = new DefaultJmsEnvelopeSender(jmsSender);
        // WildFly ran each command in the MDB's container transaction; the handlers declare none
        final TransactionTemplate commandTransaction = new TransactionTemplate(transactionManager);
        return (envelope, destinationName) -> {
            if (COMMAND_HANDLER_QUEUE.equals(destinationName)) {
                commandTransaction.executeWithoutResult(status -> dispatcherCache.dispatcherFor(COMMAND_HANDLER, LOCAL).dispatch(envelope));
            } else {
                overJms.send(envelope, destinationName);
            }
        };
    }

    /** The public-event MDB's container: topic, durable shared subscription, transacted session, 15 sessions. */
    @Bean
    public DefaultJmsListenerContainerFactory publicEventListenerContainerFactory(
            final ConnectionFactory connectionFactory,
            @Value("${listing.jms.public-event.concurrency:15}") final String concurrency) {
        final DefaultJmsListenerContainerFactory factory = new DefaultJmsListenerContainerFactory();
        // the native factory, not Spring Boot's cached one: each listener container has its own connection (as each
        // MDB had), so a failed session close on the senders' shared connection cannot take the consumers down
        factory.setConnectionFactory(target(connectionFactory));
        factory.setPubSubDomain(true);
        factory.setSubscriptionDurable(true);
        factory.setSubscriptionShared(true);
        factory.setSessionTransacted(true);
        factory.setConcurrency(concurrency);
        return factory;
    }

    /** The MDB's {@code messageSelector}: {@code CPPNAME in('...', ...)} over the subscribed public events. */
    @Bean
    public String publicEventSelector() {
        return selector(PUBLIC_EVENT_SOURCE);
    }

    /** The processor's private-event MDB selector: its subscribed {@code listing} events. */
    @Bean
    public String privateEventSelector() {
        return selector(LISTING_EVENT_SOURCE);
    }

    private static String selector(final String eventSourceName) {
        final List<String> eventNames = subscribedEventNames("EVENT_PROCESSOR", eventSourceName);
        LOGGER.info("event processor subscription to {}: {} events", eventSourceName, eventNames.size());
        return "CPPNAME in(" + eventNames.stream().map(name -> "'" + name + "'").collect(joining(",")) + ")";
    }

    /**
     * What WildFly's Artemis resource adapter did when an MDB started ({@code ActiveMQMessageHandler.setup}): a
     * durable subscription whose selector differs from the MDB's is deleted and re-created. Artemis's JMS client
     * refuses it instead (AMQ229083), so the subscribed events could never change after cutover. Runs before the
     * listener containers start; Spring then creates the subscription with the current selector.
     * <p>Also removed: the event listener's subscription ({@value #OBSOLETE_LISTENER_SUBSCRIPTION}): the listener
     * runs in the command's transaction now, so nothing consumes it and it would only fill up.
     */
    @Bean
    public SmartInitializingSingleton durableSubscriptionSelectors(final ConnectionFactory connectionFactory,
                                                                  final String publicEventSelector, final String privateEventSelector) {
        return () -> recreateIfSelectorChanged(connectionFactory, Map.of(
                PUBLIC_EVENT_SUBSCRIPTION, publicEventSelector,
                PRIVATE_EVENT_SUBSCRIPTION, privateEventSelector));
    }

    private static void recreateIfSelectorChanged(final ConnectionFactory connectionFactory, final Map<String, String> selectors) {
        try (Connection connection = target(connectionFactory).createConnection();
             Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE)) {
            final ClientSession coreSession = ((ActiveMQSession) session).getCoreSession();
            final SimpleString obsolete = ActiveMQDestination.createQueueNameForSubscription(true, null, OBSOLETE_LISTENER_SUBSCRIPTION);
            final ClientSession.QueueQuery listener = coreSession.queueQuery(obsolete);
            if (listener.isExists()) {
                if (listener.getConsumerCount() == 0) {
                    LOGGER.warn("durable subscription {} is not consumed any more: deleted ({} messages)", OBSOLETE_LISTENER_SUBSCRIPTION, listener.getMessageCount());
                    coreSession.deleteQueue(obsolete);
                } else {
                    LOGGER.warn("durable subscription {} still has {} consumer(s) (WildFly?): left in place", OBSOLETE_LISTENER_SUBSCRIPTION, listener.getConsumerCount());
                }
            }
            for (final Map.Entry<String, String> subscription : selectors.entrySet()) {
                final SimpleString queue = ActiveMQDestination.createQueueNameForSubscription(true, null, subscription.getKey());
                final ClientSession.QueueQuery existing = coreSession.queueQuery(queue);
                final String filter = existing.getFilterString() == null ? null : existing.getFilterString().toString();
                if (existing.isExists() && !subscription.getValue().equals(filter)) {
                    LOGGER.warn("durable subscription {} has a different selector: deleted, to be re-created", subscription.getKey());
                    coreSession.deleteQueue(queue);
                }
            }
        } catch (final JMSException | ActiveMQException e) {
            throw new IllegalStateException("cannot check the durable subscriptions' selectors", e);
        }
    }

    @Bean
    public PublicEventListener publicEventListener(final EnvelopeConverter envelopeConverter, final DispatcherCache dispatcherCache,
                                                     final PlatformTransactionManager transactionManager) {
        return new PublicEventListener(envelopeConverter, dispatcherCache, new TransactionTemplate(transactionManager));
    }

    @Bean
    public PrivateEventListener privateEventListener(final EnvelopeConverter envelopeConverter, final DispatcherCache dispatcherCache,
                                                     final PlatformTransactionManager transactionManager, final JdbcTemplate jdbcTemplate,
                                                     @Value("${listing.jms.private-event.processed-retention:P1D}") final Duration processedRetention) {
        return new PrivateEventListener(envelopeConverter, dispatcherCache, new TransactionTemplate(transactionManager),
                new ProcessedEvents(jdbcTemplate, PRIVATE_EVENT_SUBSCRIPTION, processedRetention));
    }

    /**
     * The events a component subscribes to from one event source, from its {@code subscriptions-descriptor.yaml}
     * (the listener's and the processor's jars ship one each at the same path, so every copy is read).
     */
    @SuppressWarnings("unchecked")
    static List<String> subscribedEventNames(final String serviceComponent, final String eventSourceName) {
        try {
            for (final Resource resource : new PathMatchingResourcePatternResolver(
                    JmsRuntimeConfiguration.class.getClassLoader()).getResources("classpath*:yaml/subscriptions-descriptor.yaml")) {
                try (InputStream in = resource.getInputStream()) {
                    final Map<String, Object> descriptor = (Map<String, Object>) ((Map<String, Object>) new Yaml().load(in)).get("subscriptions_descriptor");
                    if (serviceComponent.equals(descriptor.get("service_component"))) {
                        return ((List<Map<String, Object>>) descriptor.get("subscriptions")).stream()
                                .filter(subscription -> eventSourceName.equals(subscription.get("event_source_name")))
                                .flatMap(subscription -> ((List<Map<String, Object>>) subscription.get("events")).stream())
                                .map(event -> (String) event.get("name"))
                                .toList();
                    }
                }
            }
        } catch (final IOException e) {
            throw new IllegalStateException("cannot read the subscriptions descriptors", e);
        }
        throw new IllegalStateException("no " + serviceComponent + " subscriptions descriptor on the classpath");
    }

    /** The generated {@code ListingEventProcessorPublicEventJmsListener} MDB, on Spring JMS. */
    public static class PublicEventListener {

        private final EnvelopeConverter envelopeConverter;
        private final DispatcherCache dispatcherCache;
        private final TransactionTemplate messageTransaction;

        PublicEventListener(final EnvelopeConverter envelopeConverter, final DispatcherCache dispatcherCache,
              final TransactionTemplate messageTransaction) {
            this.envelopeConverter = envelopeConverter;
            this.dispatcherCache = dispatcherCache;
            this.messageTransaction = messageTransaction;
        }

        @JmsListener(destination = "public.event", subscription = PUBLIC_EVENT_SUBSCRIPTION,
                selector = "#{publicEventSelector}", containerFactory = "publicEventListenerContainerFactory")
        public void onMessage(final TextMessage message) throws JMSException {
            final JsonEnvelope envelope = envelopeConverter.fromMessage(message);
            LOGGER.debug("public event {} ({})", envelope.metadata().name(), join(",", message.getJMSMessageID()));
            // the MDB's container transaction
            messageTransaction.executeWithoutResult(status -> dispatcherCache.dispatcherFor(EVENT_PROCESSOR, LOCAL).dispatch(envelope));
        }
    }

    /**
     * The generated {@code ListingEventProcessorListingEventJmsListener} MDB (listing's own events), on Spring JMS.
     * Added: a copy of an event already handled is skipped ({@link ProcessedEvents}). The event-store relay delivers
     * at least once, and the processor, unlike a listener, has no position check (doc/DESIGN.md §6).
     */
    public static class PrivateEventListener {

        private final EnvelopeConverter envelopeConverter;
        private final DispatcherCache dispatcherCache;
        private final TransactionTemplate messageTransaction;
        private final ProcessedEvents processedEvents;

        PrivateEventListener(final EnvelopeConverter envelopeConverter, final DispatcherCache dispatcherCache,
              final TransactionTemplate messageTransaction, final ProcessedEvents processedEvents) {
            this.envelopeConverter = envelopeConverter;
            this.dispatcherCache = dispatcherCache;
            this.messageTransaction = messageTransaction;
            this.processedEvents = processedEvents;
        }

        @JmsListener(destination = PRIVATE_EVENT_TOPIC, subscription = PRIVATE_EVENT_SUBSCRIPTION,
                selector = "#{privateEventSelector}", containerFactory = "publicEventListenerContainerFactory")
        public void onMessage(final TextMessage message) throws JMSException {
            final JsonEnvelope envelope = envelopeConverter.fromMessage(message);
            LOGGER.debug("private event {} ({})", envelope.metadata().name(), message.getJMSMessageID());
            // the MDB's container transaction; the event id is recorded in it, so a failed attempt is retried
            messageTransaction.executeWithoutResult(status -> {
                if (processedEvents.firstDelivery(envelope.metadata().id(), envelope.metadata().name())) {
                    dispatcherCache.dispatcherFor(EVENT_PROCESSOR, LOCAL).dispatch(envelope);
                }
            });
        }
    }
}
