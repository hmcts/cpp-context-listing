package uk.gov.moj.cpp.listing.config;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.UUID.randomUUID;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static uk.gov.justice.services.core.annotation.Component.COMMAND_HANDLER;
import static uk.gov.justice.services.core.annotation.Component.EVENT_LISTENER;
import static uk.gov.justice.services.core.annotation.Component.QUERY_API;
import static uk.gov.justice.services.core.annotation.ServiceComponentLocation.LOCAL;
import static uk.gov.justice.services.core.annotation.ServiceComponentLocation.REMOTE;
import static uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom;
import static uk.gov.justice.services.messaging.JsonEnvelope.metadataBuilder;
import static uk.gov.justice.services.messaging.JsonObjects.createObjectBuilder;

import uk.gov.justice.services.core.annotation.ServiceComponent;
import uk.gov.justice.services.core.handler.registry.HandlerRegistryCache;
import uk.gov.justice.services.core.requester.Requester;
import uk.gov.justice.services.messaging.JsonEnvelope;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * The framework runtime as wired by {@link FrameworkRuntimeConfiguration}, in the real application context:
 * handlers land in the dispatcher for the right component and location, and a {@code Requester} injected
 * with {@code @ServiceComponent(QUERY_API)} reaches another context through the generated remote client and
 * the ported REST client exactly as on WildFly — same path, {@code Accept} media type and {@code CJSCPPUID},
 * and the {@code CPPID} response header turned into the response envelope's id.
 */
@SpringBootTest
@Testcontainers
class FrameworkRuntimeConfigurationTest {

    private static final UUID SYSTEM_USER = randomUUID();
    private static final Map<String, String> RECEIVED = new ConcurrentHashMap<>();
    private static final HttpServer REFERENCEDATA = startReferencedataStub();

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void properties(final DynamicPropertyRegistry registry) {
        // the generated clients call http://localhost:8080/...; the framework swaps the port
        registry.add("listing.clients.port", () -> String.valueOf(REFERENCEDATA.getAddress().getPort()));
        registry.add("listing.system-user-id", SYSTEM_USER::toString);
    }

    @Autowired
    private HandlerRegistryCache handlerRegistryCache;

    @Autowired
    @ServiceComponent(QUERY_API)
    private Requester requester;

    @AfterAll
    static void stopStub() {
        REFERENCEDATA.stop(0);
    }

    @Test
    void handlersAreRegisteredForTheirComponentAndLocation() {
        // listing's own @Handles methods: LOCAL to their component
        assertThat(handlerRegistryCache.handlerRegistryFor(QUERY_API, LOCAL).get("listing.search.hearings"), is(notNullValue()));
        assertThat(handlerRegistryCache.handlerRegistryFor(COMMAND_HANDLER, LOCAL).get("listing.command.vacate-trial-enriched"), is(notNullValue()));
        assertThat(handlerRegistryCache.handlerRegistryFor(EVENT_LISTENER, LOCAL).get("listing.events.trial-vacated"), is(notNullValue()));
        // the generated remote REST clients: REMOTE to the component that requests through them
        assertThat(handlerRegistryCache.handlerRegistryFor(QUERY_API, REMOTE).get("referencedata.query.organisation-unit"), is(notNullValue()));
        assertThat(handlerRegistryCache.handlerRegistryFor(COMMAND_HANDLER, REMOTE).get("referencedata.query.organisation-unit"), is(notNullValue()));
    }

    @Test
    void queryApiRequesterCallsReferencedataLikeTheFrameworkDid() {
        final UUID organisationUnitId = randomUUID();
        final JsonEnvelope query = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.organisation-unit"),
                createObjectBuilder().add("id", organisationUnitId.toString()).build());

        final JsonEnvelope response = requester.requestAsAdmin(query);

        assertThat(RECEIVED.get("path"), is("/referencedata-query-api/query/api/rest/referencedata/organisation-units/" + organisationUnitId));
        assertThat(RECEIVED.get("accept"), is("application/vnd.referencedata.query.organisation-unit+json"));
        assertThat(RECEIVED.get("CJSCPPUID"), is(SYSTEM_USER.toString()));
        assertThat(response.payloadAsJsonObject().getString("oucodeL3Name"), is("Lavender Hill Magistrates' Court"));
        assertThat(response.metadata().id().toString(), is(RECEIVED.get("cppid")));
        assertThat(response.metadata().name(), is("referencedata.query.organisation-unit"));
    }

    private static HttpServer startReferencedataStub() {
        try {
            final HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/referencedata-query-api/", exchange -> {
                RECEIVED.put("path", exchange.getRequestURI().getPath());
                RECEIVED.put("accept", exchange.getRequestHeaders().getFirst("Accept"));
                RECEIVED.put("CJSCPPUID", exchange.getRequestHeaders().getFirst("CJSCPPUID"));
                final String cppid = randomUUID().toString();
                RECEIVED.put("cppid", cppid);
                final byte[] body = "{\"oucodeL3Name\":\"Lavender Hill Magistrates' Court\"}".getBytes(UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/vnd.referencedata.query.organisation-unit+json");
                exchange.getResponseHeaders().add("CPPID", cppid);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (final IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
