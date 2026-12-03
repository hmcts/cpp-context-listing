package uk.gov.moj.cpp.listing.persistence;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Same name, same contract as the framework's
 * {@code uk.gov.justice.services.test.utils.persistence.BaseTransactionalTest} (cp-event-store 17.104.0):
 * every test runs in a transaction that is rolled back afterwards, with {@link #setUpBefore()} and
 * {@link #tearDownAfter()} hooks inside it — so the persistence ITs change only by an import.
 *
 * <p>Spring instead of DeltaSpike/OpenEJB: {@code @DataJpaTest} gives the rolled-back transaction, on a
 * real PostgreSQL in a container. Schema: by default the production schema from the real Liquibase changelog,
 * as courtscheduler's {@code AbstractRepositoryTest}. With {@code -Dpersistence.schema=generated} it is
 * generated from the entities ({@code create-drop}), as the legacy DeltaSpike tests ran.
 * Pattern from cpp-context-listing-courtscheduler {@code AbstractRepositoryTest}.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public abstract class BaseTransactionalTest {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("listingviewstore")
            .withUsername("listing")
            .withPassword("listing");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void datasource(final DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        // (legacy column naming and UUID reading come from the module's PersistenceConfiguration and entities, as in production)
        if ("generated".equals(System.getProperty("persistence.schema"))) {
            // how the legacy tests ran: schema generated from the entities
            // (apache-deltaspike_test-container.properties: hibernate.hbm2ddl.auto=create-drop)
            registry.add("spring.liquibase.enabled", () -> "false");
            registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        } else {
            // default: the production schema, from the real Liquibase changelog (as courtscheduler)
            registry.add("spring.liquibase.change-log", () -> "classpath:liquibase/db-changelog.xml");
            registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        }
        registry.add("spring.jpa.properties.hibernate.jdbc.time_zone", () -> "UTC");
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> "4");
    }

    @BeforeEach
    public final void setup() throws Exception {
        setUpBefore();
    }

    @AfterEach
    public final void tearDown() throws Exception {
        tearDownAfter();
    }

    protected void setUpBefore() {
    }

    protected void tearDownAfter() {
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @ComponentScan(basePackages = "uk.gov.moj.cpp.listing.persistence")
    @EntityScan(basePackages = "uk.gov.moj.cpp.listing.persistence")
    // repositories, their DeltaSpike-compatible base class and the Hibernate settings come from the
    // module's own PersistenceConfiguration (component-scanned), exactly as in the application
    static class PersistenceTestConfig {
    }
}
