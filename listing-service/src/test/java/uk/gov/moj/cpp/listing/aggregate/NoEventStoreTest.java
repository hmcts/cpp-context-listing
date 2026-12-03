package uk.gov.moj.cpp.listing.aggregate;

import static java.util.UUID.randomUUID;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import uk.gov.moj.cpp.listing.persistence.entity.Notes;
import uk.gov.moj.cpp.listing.persistence.repository.NotesRepository;

import java.io.StringReader;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.MessageConsumer;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import jakarta.json.Json;
import jakarta.json.JsonObject;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * The command side with no event store (doc/DESIGN.md §5), unmocked: a command's events reach the event
 * listener in the command's transaction (the viewstore is current when the HTTP call returns), are published on
 * {@code listing.event}, and the next command on the same stream sees the state rebuilt from the viewstore.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class NoEventStoreTest {

    private static final String CONTEXT = "/listing-service";
    private static final String NOTE = CONTEXT + "/command/api/rest/listing/listing-note";
    private static final String NOTES = CONTEXT + "/command/api/rest/listing/listing-notes/";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotesRepository notesRepository;

    @Autowired
    private ConnectionFactory connectionFactory;

    @Test
    void createThenEditANoteWithNoEventStore() throws Exception {
        final UUID courtRoomId = randomUUID();
        try (Connection connection = connectionFactory.createConnection();
             Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
             MessageConsumer privateEvents = session.createConsumer(session.createTopic("listing.event"))) {
            connection.start();

            mockMvc.perform(post(NOTE).contextPath(CONTEXT)
                            .contentType("application/vnd.listing.command.create-listing-note+json")
                            .header("CJSCPPUID", randomUUID().toString())
                            .content("{\"courtRoomId\":\"" + courtRoomId + "\",\"hearingDate\":\"2026-12-01\",\"noteDescription\":\"Court sits late\"}"))
                    .andExpect(status().isAccepted());

            // the listener ran in the command's transaction: the row is there when the call returns
            final Notes created = notesRepository.findByCourtRoomIdAndDate(courtRoomId, LocalDate.parse("2026-12-01")).get(0);
            assertThat(created.getNote(), is("Court sits late"));

            final TextMessage published = (TextMessage) privateEvents.receive(10_000);
            assertThat(published, is(notNullValue()));
            final JsonObject event = Json.createReader(new StringReader(published.getText())).readObject();
            assertThat(event.getJsonObject("_metadata").getString("name"), is("listing.events.created-listing-note"));
            assertThat(event.getJsonObject("_metadata").getJsonObject("stream").getString("id"), is(created.getId().toString()));

            // ListingNote.editNote only emits when the note exists: the aggregate was rebuilt from the notes row
            mockMvc.perform(post(NOTES + created.getId()).contextPath(CONTEXT)
                            .contentType("application/vnd.listing.command.edit-listing-note+json")
                            .header("CJSCPPUID", randomUUID().toString())
                            .content("{\"noteDescription\":\"Court sits early\"}"))
                    .andExpect(status().isAccepted());
            assertThat(notesRepository.findOptionalById(created.getId()).getNote(), is("Court sits early"));
        }
    }
}
