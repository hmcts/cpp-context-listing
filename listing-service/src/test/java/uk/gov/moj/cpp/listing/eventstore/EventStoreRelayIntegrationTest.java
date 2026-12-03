package uk.gov.moj.cpp.listing.eventstore;

import static java.util.UUID.randomUUID;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import uk.gov.hmcts.cp.eventstore.relay.EventStoreRelay;
import uk.gov.hmcts.cp.eventstore.relay.test.FrameworkSchemas;
import uk.gov.moj.cpp.listing.persistence.entity.Notes;
import uk.gov.moj.cpp.listing.persistence.repository.NotesRepository;

import java.io.StringReader;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.MessageConsumer;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import jakarta.json.Json;
import jakarta.json.JsonObject;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Rollback support on (doc/DESIGN.md §6), unmocked: a command's events are written to the framework event store,
 * numbered and published from it, with positions; and the re-entry catch-up applies what WildFly wrote meanwhile.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class EventStoreRelayIntegrationTest {

    private static final String CONTEXT = "/listing-service";
    private static final String NOTE = CONTEXT + "/command/api/rest/listing/listing-note";
    private static final String NOTES = CONTEXT + "/command/api/rest/listing/listing-notes/";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static DataSource eventStoreDataSource;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private NotesRepository notesRepository;
    @Autowired
    private ConnectionFactory connectionFactory;
    @Autowired
    private JdbcTemplate viewstore;
    @Autowired
    private EventStoreRelay relay;
    @Autowired
    private ListingCatchUpHandler catchUpHandler;

    @BeforeAll
    static void frameworkTables() {
        FrameworkSchemas.createStreamStatus(new JdbcTemplate(new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword())));
        eventStoreDataSource = FrameworkSchemas.database(POSTGRES, "listingeventstore");
        FrameworkSchemas.createEventStore(new JdbcTemplate(eventStoreDataSource));
    }

    @DynamicPropertySource
    static void eventStore(final DynamicPropertyRegistry registry) {
        registry.add("listing.wildfly-rollback-support", () -> "true");
        registry.add("listing.eventstore.datasource.url",
                () -> POSTGRES.getJdbcUrl().replaceFirst("/[^/?]+(\\?|$)", "/listingeventstore$1"));
        registry.add("listing.eventstore.datasource.username", POSTGRES::getUsername);
        registry.add("listing.eventstore.datasource.password", POSTGRES::getPassword);
        registry.add("listing.relay.poll-interval", () -> "200ms");
    }

    private JdbcTemplate eventStore() {
        return new JdbcTemplate(eventStoreDataSource);
    }

    private Notes createNote(final UUID courtRoomId) throws Exception {
        mockMvc.perform(post(NOTE).contextPath(CONTEXT)
                        .contentType("application/vnd.listing.command.create-listing-note+json")
                        .header("CJSCPPUID", randomUUID().toString())
                        .content("{\"courtRoomId\":\"" + courtRoomId + "\",\"hearingDate\":\"2026-12-01\",\"noteDescription\":\"Court sits late\"}"))
                .andExpect(status().isAccepted());
        return notesRepository.findByCourtRoomIdAndDate(courtRoomId, LocalDate.parse("2026-12-01")).get(0);
    }

    private List<Map<String, Object>> eventLog(final UUID streamId, final int expected) throws InterruptedException {
        List<Map<String, Object>> rows = List.of();
        for (int i = 0; i < 100 && rows.size() < expected; i++) {
            rows = eventStore().queryForList("select * from event_log where stream_id = ? order by position_in_stream", streamId);
            if (rows.size() < expected) {
                Thread.sleep(100);
            }
        }
        return rows;
    }

    @Test
    void commandEventsAreStoredNumberedAndPublishedFromTheEventStore() throws Exception {
        try (Connection connection = connectionFactory.createConnection();
             Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
             MessageConsumer privateEvents = session.createConsumer(session.createTopic("listing.event"))) {
            connection.start();

            final Notes note = createNote(randomUUID());
            final List<Map<String, Object>> rows = eventLog(note.getId(), 1);
            assertThat(rows, hasSize(1));
            final Map<String, Object> row = rows.get(0);
            assertThat(row.get("name"), is("listing.events.created-listing-note"));
            assertThat(row.get("position_in_stream"), is(1L));
            assertThat(row.get("is_published"), is(true));
            assertThat(row.get("event_status"), is("HEALTHY"));
            final JsonObject stored = json((String) row.get("metadata"));
            assertThat(stored.getJsonObject("stream").getJsonNumber("version").longValue(), is(1L));
            assertThat(stored.getString("source"), is("listing"));
            assertThat(stored.containsKey("event"), is(false));   // event numbers are added only when publishing

            final TextMessage published = (TextMessage) privateEvents.receive(10_000);
            assertThat(published, is(notNullValue()));
            final JsonObject metadata = json(published.getText()).getJsonObject("_metadata");
            assertThat(metadata.getJsonObject("stream").getJsonNumber("version").longValue(), is(1L));
            assertThat(metadata.getJsonObject("event").getJsonNumber("eventNumber").longValue(), is(row.get("event_number")));

            mockMvc.perform(post(NOTES + note.getId()).contextPath(CONTEXT)
                            .contentType("application/vnd.listing.command.edit-listing-note+json")
                            .header("CJSCPPUID", randomUUID().toString())
                            .content("{\"noteDescription\":\"Court sits early\"}"))
                    .andExpect(status().isAccepted());
            assertThat(eventLog(note.getId(), 2), hasSize(2));
            assertThat(viewstore.queryForObject("select position from stream_status where stream_id = ? and source = 'listing' "
                    + "and component = 'EVENT_LISTENER'", Long.class, note.getId()), is(2L));
            for (int i = 0; i < 50 && viewstore.queryForObject("select count(*) from event_outbox", Long.class) > 0; i++) {
                Thread.sleep(100);
            }
            assertThat(viewstore.queryForList("select id from event_outbox"), is(empty()));
        }
    }

    @Test
    void reEntryCatchUpAppliesWhatWildFlyWroteMeanwhile() throws Exception {
        final UUID courtRoomId = randomUUID();
        final Notes note = createNote(courtRoomId);
        final Map<String, Object> mine = eventLog(note.getId(), 1).get(0);

        // WildFly ran: it created another note, on a new stream, and numbered it
        final UUID otherNote = randomUUID();
        final UUID otherRoom = randomUUID();
        final String payload = ((String) mine.get("payload")).replace(note.getId().toString(), otherNote.toString())
                .replace(courtRoomId.toString(), otherRoom.toString());
        final String metadata = ((String) mine.get("metadata")).replace(note.getId().toString(), otherNote.toString())
                .replace(mine.get("id").toString(), randomUUID().toString());
        final long number = eventStore().queryForObject("select max(event_number) from event_log", Long.class) + 1;
        eventStore().update("insert into event_log (id, stream_id, position_in_stream, name, metadata, payload, date_created, event_number, "
                        + "previous_event_number, is_published) values (?, ?, 1, ?, ?, ?, now(), ?, ?, true)",
                randomUUID(), otherNote, mine.get("name"), metadata, payload, number, number - 1);

        relay.catchUp(catchUpHandler);

        final List<Notes> applied = notesRepository.findByCourtRoomIdAndDate(otherRoom, LocalDate.parse("2026-12-01"));
        assertThat(applied, hasSize(1));
        assertThat(viewstore.queryForObject("select position from stream_status where stream_id = ? and source = 'listing' "
                + "and component = 'EVENT_LISTENER'", Long.class, otherNote), is(1L));
        assertThat(relay.state().watermark() >= number, is(true));
        // applied once only
        relay.catchUp(catchUpHandler);
        assertThat(notesRepository.findByCourtRoomIdAndDate(otherRoom, LocalDate.parse("2026-12-01")), hasSize(1));
    }

    private static JsonObject json(final String text) {
        try (var reader = Json.createReader(new StringReader(text))) {
            return reader.readObject();
        }
    }
}
