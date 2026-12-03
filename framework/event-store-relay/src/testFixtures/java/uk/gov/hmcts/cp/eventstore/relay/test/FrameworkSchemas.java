package uk.gov.hmcts.cp.eventstore.relay.test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import javax.sql.DataSource;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Test support for any context using the relay: the framework's event-store and {@code stream_status} tables,
 * and a second database (the event store) in the same Postgres container as the viewstore.
 */
public final class FrameworkSchemas {

    private FrameworkSchemas() {
    }

    public static void createEventStore(final JdbcTemplate eventStore) {
        run(eventStore, "framework-event-store.sql");
    }

    public static void createStreamStatus(final JdbcTemplate viewstore) {
        run(viewstore, "framework-stream-status.sql");
    }

    public static void createRelayTables(final JdbcTemplate viewstore) {
        viewstore.execute("""
                CREATE TABLE IF NOT EXISTS event_outbox (id bigserial PRIMARY KEY, event_id uuid NOT NULL UNIQUE, stream_id uuid NOT NULL,
                  position_in_stream bigint NOT NULL, name text NOT NULL, metadata text NOT NULL, payload text NOT NULL,
                  date_created timestamp with time zone NOT NULL);
                CREATE TABLE IF NOT EXISTS event_relay_state (name varchar(100) PRIMARY KEY, last_event_number bigint NOT NULL DEFAULT 0,
                  sync_stopped_at bigint, updated_at timestamp with time zone NOT NULL DEFAULT now());
                CREATE TABLE IF NOT EXISTS event_relay_processed (event_id uuid NOT NULL, component varchar(100) NOT NULL,
                  processed_at timestamp with time zone NOT NULL, PRIMARY KEY (event_id, component));""");
    }

    /** Creates (once) and returns a second database in the container, e.g. the event store. */
    public static DataSource database(final PostgreSQLContainer<?> postgres, final String name) {
        final JdbcTemplate admin = new JdbcTemplate(dataSource(postgres, postgres.getDatabaseName()));
        if (admin.queryForList("select 1 from pg_database where datname = ?", name).isEmpty()) {
            admin.execute("create database " + name);
        }
        return dataSource(postgres, name);
    }

    private static DataSource dataSource(final PostgreSQLContainer<?> postgres, final String database) {
        final String url = postgres.getJdbcUrl().replaceFirst("/[^/?]+(\\?|$)", "/" + database + "$1");
        return new DriverManagerDataSource(url, postgres.getUsername(), postgres.getPassword());
    }

    private static void run(final JdbcTemplate jdbc, final String resource) {
        try (InputStream in = FrameworkSchemas.class.getResourceAsStream("/event-store-relay/" + resource)) {
            jdbc.execute(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
