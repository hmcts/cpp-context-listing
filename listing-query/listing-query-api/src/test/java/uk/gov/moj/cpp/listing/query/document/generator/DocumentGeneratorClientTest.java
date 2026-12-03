package uk.gov.moj.cpp.listing.query.document.generator;

import static java.util.UUID.randomUUID;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static uk.gov.justice.services.messaging.JsonObjects.createObjectBuilder;

import uk.gov.justice.services.core.dispatcher.SystemUserProvider;
import uk.gov.moj.cpp.listing.query.document.generator.exception.DocumentGenerationFailedException;

import java.util.Optional;
import java.util.UUID;

import jakarta.json.JsonObject;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Spring Boot migration: the platform client this class delegated to is replaced by a direct call
 * (see the class comment), so the tests now pin the HTTP request the platform client used to send.
 */
@ExtendWith(MockitoExtension.class)
public class DocumentGeneratorClientTest {

    private static final String BASE = "http://localhost:8080/systemdocgenerator-command-api/command/api/rest/systemdocgenerator";

    @Mock
    private SystemUserProvider systemUserProvider;

    @InjectMocks
    private DocumentGeneratorClient client;

    private MockRestServiceServer server;

    @BeforeEach
    public void setUp() {
        final RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client.restClient = builder.build();
        client.baseUri = BASE;
    }

    @Test
    public void shouldGenerateDocument() {
        final UUID systemUserId = randomUUID();
        final JsonObject documentPayload = createObjectBuilder().add("courtCentreName", "Lavender Hill").build();
        when(systemUserProvider.getContextSystemUserId()).thenReturn(Optional.of(systemUserId));
        server.expect(requestTo(BASE + "/render"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("CJSCPPUID", systemUserId.toString()))
                .andExpect(header("Content-Type", "application/vnd.systemdocgenerator.render+json"))
                .andExpect(content().json("{\"templateName\":\"PublicCourtList\",\"templatePayload\":{\"courtCentreName\":\"Lavender Hill\"},\"conversionFormat\":\"pdf\"}", true))
                .andRespond(withSuccess(new byte[10], null));

        final byte[] bytes = client.generateDocument(documentPayload, "PublicCourtList");

        assertThat(bytes.length, is(10));
        server.verify();
    }

    @Test
    public void shouldGenerateDocumentThrowException() {
        when(systemUserProvider.getContextSystemUserId()).thenReturn(Optional.of(randomUUID()));
        server.expect(requestTo(BASE + "/render")).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(DocumentGenerationFailedException.class, () -> client.generateDocument(createObjectBuilder().build(), "PublicCourtList"));
    }

    @Test
    public void shouldFailWhenNoSystemUser() {
        when(systemUserProvider.getContextSystemUserId()).thenReturn(Optional.empty());

        assertThrows(DocumentGenerationFailedException.class, () -> client.generateDocument(createObjectBuilder().build(), "PublicCourtList"));
    }
}
