package uk.gov.moj.cpp.listing.filters;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.UUID.randomUUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Access control end to end, with cp-auth-rules-filter enabled against a stub usersgroups: listing's own DRL
 * rules (ported by tools/migration/port_access_control.py) decide, on the framework's action name
 * ({@link ActionHeaderFilter}), from the user's groups.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AccessControlTest {

    private static final String CONTEXT = "/listing-service";
    private static final String HEARING = CONTEXT + "/query/api/rest/listing/hearings/";
    private static final Map<String, String> GROUPS_BY_USER = new ConcurrentHashMap<>();
    private static final HttpServer USERSGROUPS = startUsersgroupsStub();

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void properties(final DynamicPropertyRegistry registry) {
        registry.add("authz.http.enabled", () -> "true");
        registry.add("authz.http.identity-url-template", () -> "http://localhost:" + USERSGROUPS.getAddress().getPort()
                + "/usersgroups-service/query/api/rest/usersgroups/users/{userId}/groups");
    }

    @Autowired
    private MockMvc mockMvc;

    @AfterAll
    static void stopStub() {
        USERSGROUPS.stop(0);
    }

    @Test
    void listingOfficerMaySearchForAHearing() throws Exception {
        final String user = userInGroup("Listing Officers");
        // allowed through access control; the hearing does not exist, so the query view answers 404
        mockMvc.perform(get(HEARING + randomUUID()).contextPath(CONTEXT)
                        .accept("application/vnd.listing.search.hearing+json").header("CJSCPPUID", user))
                .andExpect(status().isNotFound());
    }

    @Test
    void userInNoListedGroupIsRefused() throws Exception {
        final String user = userInGroup("Some Other Group");
        mockMvc.perform(get(HEARING + randomUUID()).contextPath(CONTEXT)
                        .accept("application/vnd.listing.search.hearing+json").header("CJSCPPUID", user))
                .andExpect(status().isForbidden());
    }

    @Test
    void aClientCannotChooseItsActionWithTheHeader() throws Exception {
        final String user = userInGroup("Some Other Group");
        mockMvc.perform(get(HEARING + randomUUID()).contextPath(CONTEXT)
                        .accept("application/vnd.listing.search.hearing+json").header("CJSCPPUID", user)
                        .header("CPP-ACTION", "listing.some.laxer.action"))
                .andExpect(status().isForbidden());
    }

    /** Media type token next-hearings-v2, action listing.list-next-hearings-v2: the rule is the action's. */
    @Test
    void theRuleIsTheFrameworksActionNotTheMediaTypeToken() throws Exception {
        final String user = userInGroup("Listing Officers");
        // through access control: the empty body is then the schema's 400, not a 403
        mockMvc.perform(post(CONTEXT + "/command/api/rest/listing/hearings/" + randomUUID()).contextPath(CONTEXT)
                        .contentType("application/vnd.listing.next-hearings-v2+json").header("CJSCPPUID", user).content("{}"))
                .andExpect(status().isBadRequest());
    }

    /** /hearings/download-hearing-csv-report also matches /hearings/{hearingId}: the literal path's action applies. */
    @Test
    void theMostSpecificPathDecidesTheAction() throws Exception {
        final String user = userInGroup("Listing Officers");
        // through access control (the filter answers 400 when it finds no action) to the CSV resource
        mockMvc.perform(get(CONTEXT + "/query/api/rest/listing/hearings/download-hearing-csv-report").contextPath(CONTEXT)
                        .param("courtCentreId", randomUUID().toString()).param("startDate", "2026-12-01")
                        .accept("text/csv").header("CJSCPPUID", user))
                .andExpect(status().is2xxSuccessful());
    }

    /**
     * A media type the operation does not have is refused as RESTEasy refused it on WildFly, before access
     * control and with an empty body: 406 for {@code Accept}, 415 for {@code Content-Type}
     * (tools/it/compare-error-bodies.sh). The user is in no listed group, so a 403 would mean access control
     * decided first.
     */
    @Test
    void anAcceptTheQueryDoesNotProduceIs406BeforeAccessControl() throws Exception {
        final String user = userInGroup("Some Other Group");
        for (final String accept : new String[]{"application/vnd.listing.search.unknown+json", "application/json"}) {
            mockMvc.perform(get(HEARING + randomUUID()).contextPath(CONTEXT).accept(accept).header("CJSCPPUID", user))
                    .andExpect(status().isNotAcceptable())
                    .andExpect(content().string(""));
        }
    }

    @Test
    void aContentTypeTheCommandDoesNotConsumeIs415BeforeAccessControl() throws Exception {
        final String user = userInGroup("Some Other Group");
        for (final String contentType : new String[]{"application/vnd.listing.command.unknown+json", "application/json"}) {
            mockMvc.perform(post(CONTEXT + "/command/api/rest/listing/listing-note").contextPath(CONTEXT)
                            .contentType(contentType).header("CJSCPPUID", user).content("{}"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(content().string(""));
        }
    }

    /** A wildcard {@code Accept} names no media type of its own: not a 406 (WildFly answered 400 too). */
    @Test
    void aWildcardAcceptIsNotRefusedAsUnacceptable() throws Exception {
        final String user = userInGroup("Listing Officers");
        mockMvc.perform(get(HEARING + randomUUID()).contextPath(CONTEXT).accept("*/*").header("CJSCPPUID", user))
                .andExpect(status().isBadRequest());
    }

    private static String userInGroup(final String groupName) {
        final String user = randomUUID().toString();
        GROUPS_BY_USER.put(user, groupName);
        return user;
    }

    private static HttpServer startUsersgroupsStub() {
        try {
            final HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/usersgroups-service/", exchange -> {
                final String group = GROUPS_BY_USER.getOrDefault(exchange.getRequestHeaders().getFirst("CJSCPPUID"), "none");
                // the shape of usersgroups.get-groups-by-user (as listing-integration-test's stub-data)
                final byte[] body = ("{\"groups\":[{\"groupId\":\"" + randomUUID() + "\",\"groupName\":\"" + group + "\"}]}").getBytes(UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/vnd.usersgroups.groups+json");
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
