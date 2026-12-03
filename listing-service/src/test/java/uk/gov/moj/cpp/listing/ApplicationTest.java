package uk.gov.moj.cpp.listing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * PR 0 exit criterion: the application starts and actuator responds under the legacy
 * {@code /listing-service} context root. Since the components were wired in, the whole application
 * context starts here — every migrated module, the dispatcher and the viewstore — on PostgreSQL 16 with
 * the production Liquibase schema (needs Docker).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ApplicationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthIsUpUnderLegacyContextRoot() throws Exception {
        mockMvc.perform(get("/listing-service/actuator/health").contextPath("/listing-service"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void livenessAndReadinessProbesAreExposed() throws Exception {
        mockMvc.perform(get("/listing-service/actuator/health/liveness").contextPath("/listing-service"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/listing-service/actuator/health/readiness").contextPath("/listing-service"))
                .andExpect(status().isOk());
    }
}
