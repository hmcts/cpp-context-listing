package uk.gov.moj.cpp.listing.config;

import static java.util.UUID.randomUUID;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.never;
import static uk.gov.justice.services.core.annotation.Component.EVENT_PROCESSOR;
import static uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom;
import static uk.gov.justice.services.messaging.JsonEnvelope.metadataBuilder;
import static uk.gov.justice.services.messaging.JsonObjects.createObjectBuilder;

import uk.gov.justice.services.core.aggregate.AggregateService;
import uk.gov.justice.services.core.annotation.ServiceComponent;
import uk.gov.justice.services.core.sender.Sender;
import uk.gov.justice.services.eventsourcing.source.core.EventSource;
import uk.gov.justice.services.eventsourcing.source.core.EventStream;
import uk.gov.justice.services.messaging.JsonEnvelope;

import java.io.StringReader;
import java.util.UUID;
import java.util.stream.Stream;

import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.MessageConsumer;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import jakarta.json.Json;
import jakarta.json.JsonObject;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Commands and JMS in the real application context (embedded Artemis). The event store is the one piece not
 * wired (doc/DESIGN.md D15), so it is mocked here and only here: everything up to it is the real code.
 * <ul>
 *     <li>HTTP command → command API handler → {@code Sender} → the generated JMS remote client →
 *     {@code listing.handler.command} routed in-process → the command handler → the aggregate → events
 *     appended to the stream; 202;</li>
 *     <li>an EVENT_PROCESSOR {@code Sender} publishes a public event on topic {@code public.event} as the
 *     framework did: a {@code TextMessage} holding the envelope JSON, {@code CPPNAME} = event name;</li>
 *     <li>a subscribed public event on {@code public.event} reaches the event processor, which sends a
 *     command that reaches the command handler.</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class CommandAndMessagingTest {

    private static final String CONTEXT = "/listing-service";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @MockitoBean
    private EventSource eventSource;

    @MockitoBean
    private AggregateService aggregateService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ConnectionFactory connectionFactory;

    @Autowired
    @ServiceComponent(EVENT_PROCESSOR)
    private Sender eventProcessorSender;

    @Test
    @SuppressWarnings("unchecked")
    void createListingNoteIsHandledInProcessAndAppendsTheEvent() throws Exception {
        final EventStream stream = mock(EventStream.class);
        when(eventSource.getStreamById(any(UUID.class))).thenReturn(stream);
        when(aggregateService.get(any(), any())).thenAnswer(call -> call.getArgument(1, Class.class).getDeclaredConstructor().newInstance());

        mockMvc.perform(post(CONTEXT + "/command/api/rest/listing/listing-note").contextPath(CONTEXT)
                        .contentType("application/vnd.listing.command.create-listing-note+json")
                        .header("CJSCPPUID", randomUUID().toString())
                        .content("{\"courtRoomId\":\"" + randomUUID() + "\",\"hearingDate\":\"2026-12-01\",\"noteDescription\":\"Court sits late\"}"))
                .andExpect(status().isAccepted());

        final ArgumentCaptor<Stream<JsonEnvelope>> appended = ArgumentCaptor.forClass(Stream.class);
        verify(stream).append(appended.capture());
        assertThat(appended.getValue().map(event -> event.metadata().name()).toList(), contains("listing.events.created-listing-note"));
    }

    @Test
    void publicEventIsPublishedOnTheTopicAsTheFrameworkDid() throws Exception {
        try (Connection connection = connectionFactory.createConnection();
             Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
             MessageConsumer consumer = session.createConsumer(session.createTopic("public.event"))) {
            connection.start();
            final UUID hearingId = randomUUID();

            eventProcessorSender.send(envelopeFrom(
                    metadataBuilder().withId(randomUUID()).withName("public.listing.court-list-restricted"),
                    createObjectBuilder().add("hearingId", hearingId.toString()).build()));

            final TextMessage message = (TextMessage) consumer.receive(10_000);
            assertThat(message, is(notNullValue()));
            assertThat(message.getStringProperty("CPPNAME"), is("public.listing.court-list-restricted"));
            final JsonObject body = Json.createReader(new StringReader(message.getText())).readObject();
            assertThat(body.getJsonObject("_metadata").getString("name"), is("public.listing.court-list-restricted"));
            assertThat(body.getString("hearingId"), is(hearingId.toString()));
        }
    }

    @Test
    void subscribedPublicEventReachesTheProcessorAndItsCommandReachesTheHandler() throws Exception {
        final UUID hearingId = randomUUID();
        when(eventSource.getStreamById(hearingId)).thenReturn(mock(EventStream.class));
        when(aggregateService.get(any(), any())).thenAnswer(call -> call.getArgument(1, Class.class).getDeclaredConstructor().newInstance());

        try (Connection connection = connectionFactory.createConnection();
             Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE)) {
            final String envelope = "{\"_metadata\":{\"id\":\"" + randomUUID() + "\",\"name\":\"public.hearing.trial-vacated\","
                    + "\"createdAt\":\"2026-11-28T10:00:00.000Z\",\"context\":{\"user\":\"" + randomUUID() + "\"}},"
                    + "\"hearingId\":\"" + hearingId + "\"}";
            final TextMessage message = session.createTextMessage(envelope);
            message.setStringProperty("CPPNAME", "public.hearing.trial-vacated");
            session.createProducer(session.createTopic("public.event")).send(message);
        }

        verify(eventSource, timeout(10_000)).getStreamById(hearingId);
    }

    /** The framework's JsonSchemaValidationInterceptor: an invalid body is a 400 and never reaches the handler. */
    @Test
    void commandBodyThatBreaksItsSchemaIsRejectedWithTheFrameworksBadRequest() throws Exception {
        mockMvc.perform(post(CONTEXT + "/command/api/rest/listing/listing-note").contextPath(CONTEXT)
                        .contentType("application/vnd.listing.command.create-listing-note+json")
                        .header("CJSCPPUID", randomUUID().toString())
                        .content("{\"courtRoomId\":\"" + randomUUID() + "\",\"hearingDate\":\"2026-12-01\",\"unexpected\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", startsWith("JSON schema validation has failed on ")))
                .andExpect(jsonPath("$.validationErrors").exists());

        verify(eventSource, never()).getStreamById(any(UUID.class));
    }
}
