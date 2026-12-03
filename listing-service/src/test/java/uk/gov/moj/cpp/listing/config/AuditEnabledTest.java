package uk.gov.moj.cpp.listing.config;

import static java.util.UUID.randomUUID;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.sameInstance;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import uk.gov.justice.services.core.aggregate.AggregateService;
import uk.gov.justice.services.eventsourcing.source.core.EventSource;
import uk.gov.justice.services.eventsourcing.source.core.EventStream;
import uk.gov.justice.services.messaging.jms.JmsSender;

import java.io.IOException;
import java.io.StringReader;
import java.lang.reflect.Field;
import java.net.ServerSocket;
import java.util.UUID;

import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.MessageConsumer;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import jakarta.json.Json;
import jakarta.json.JsonObject;

import org.apache.activemq.artemis.core.config.impl.ConfigurationImpl;
import org.apache.activemq.artemis.core.server.embedded.EmbeddedActiveMQ;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Audit switched on ({@code LISTING_AUDIT_ENABLED}, {@code LISTING_HTTP_AUDIT_ENABLED}): a command is audited on
 * {@code jms.topic.auditing.event} as cp-audit-filter-springboot publishes it, and listing's own messaging keeps
 * Spring Boot's connection factory and template. The audit library registers its connection factory and template
 * as {@code @Primary} and adds an {@code ObjectMapper}; left so, the application does not start, and the factory
 * would replace listing's, whose broker URL carries {@code enable1xPrefixes=true} and the JMS credentials
 * (doc/DESIGN.md §8, §14).
 * <p>The audit library connects over TCP, so it gets a broker of its own, started here on a free port; listing's
 * messaging keeps the application's embedded (in-VM) broker, as in the other tests.
 */
@SpringBootTest(properties = {"cp.audit.enabled=true", "audit.http.enabled=true", "cp.audit.hosts[0]=localhost"})
@AutoConfigureMockMvc
@Testcontainers
class AuditEnabledTest {

    private static final String CONTEXT = "/listing-service";
    private static int auditPort;
    private static EmbeddedActiveMQ auditBroker;

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    /** Runs when the context starts, so the port is chosen and bound at once. */
    @DynamicPropertySource
    static void auditBroker(final DynamicPropertyRegistry registry) {
        registry.add("cp.audit.port", AuditEnabledTest::startAuditBroker);
    }

    @AfterAll
    static void stopAuditBroker() throws Exception {
        if (auditBroker != null) {
            auditBroker.stop();
        }
    }

    @MockitoBean
    private EventSource eventSource;

    @MockitoBean
    private AggregateService aggregateService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ConnectionFactory connectionFactory;

    @Autowired
    @Qualifier("jmsConnectionFactory")
    private ConnectionFactory springBootConnectionFactory;

    @Autowired
    private JmsTemplate jmsTemplate;

    @Autowired
    @Qualifier("auditJmsTemplate")
    private JmsTemplate auditJmsTemplate;

    @Autowired
    private JmsSender jmsSender;

    @Test
    void aCommandIsAuditedOnTheAuditTopic() throws Exception {
        when(eventSource.getStreamById(any(UUID.class))).thenReturn(mock(EventStream.class));
        when(aggregateService.get(any(), any())).thenAnswer(call -> call.getArgument(1, Class.class).getDeclaredConstructor().newInstance());

        try (ActiveMQConnectionFactory audit = new ActiveMQConnectionFactory("tcp://localhost:" + auditPort);
             Connection connection = audit.createConnection();
             Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
             MessageConsumer consumer = session.createConsumer(session.createTopic("jms.topic.auditing.event"))) {
            connection.start();

            mockMvc.perform(post(CONTEXT + "/command/api/rest/listing/listing-note").contextPath(CONTEXT)
                            .contentType("application/vnd.listing.command.create-listing-note+json")
                            .header("CJSCPPUID", randomUUID().toString())
                            .content("{\"courtRoomId\":\"" + randomUUID() + "\",\"hearingDate\":\"2026-12-01\",\"noteDescription\":\"Court sits late\"}"))
                    .andExpect(status().isAccepted());

            final TextMessage message = (TextMessage) consumer.receive(10_000);
            assertThat(message, is(notNullValue()));
            assertThat(message.getStringProperty("CPPNAME"), is("audit.events.audit-recorded"));
            final JsonObject body = Json.createReader(new StringReader(message.getText())).readObject();
            assertThat(body.getJsonObject("_metadata").getString("name"), is("audit.events.audit-recorded"));
        }
    }

    @Test
    void listingsMessagingKeepsSpringBootsConnectionFactoryAndTemplate() throws Exception {
        assertThat(connectionFactory, is(sameInstance(springBootConnectionFactory)));
        assertThat(connectionFactoryOf(jmsSender), is(sameInstance(springBootConnectionFactory)));
        assertThat(jmsTemplate == auditJmsTemplate, is(false));
    }

    private static synchronized int startAuditBroker() {
        if (auditBroker == null) {
            try {
                auditPort = freePort();
                auditBroker = new EmbeddedActiveMQ().setConfiguration(new ConfigurationImpl()
                        .setPersistenceEnabled(false).setSecurityEnabled(false)
                        .addAcceptorConfiguration("tcp", "tcp://localhost:" + auditPort));
                auditBroker.start();
            } catch (final Exception e) {
                throw new IllegalStateException("cannot start the audit broker", e);
            }
        }
        return auditPort;
    }

    private static Object connectionFactoryOf(final JmsSender sender) throws ReflectiveOperationException {
        final Field field = JmsSender.class.getDeclaredField("connectionFactory");
        field.setAccessible(true);
        return field.get(sender);
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
