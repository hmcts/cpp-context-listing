// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-aggregate-service/src/main/java/uk/gov/justice/services/core/aggregate/AggregateService.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.aggregate;

import uk.gov.justice.domain.aggregate.Aggregate;
import uk.gov.justice.services.eventsourcing.source.core.EventStream;

/**
 * Service for replaying event streams on aggregates.
 */
public interface AggregateService {

    /**
     * Recreate an aggregate of the specified type by replaying the events from an event stream.
     *
     * @param <T>    the type parameter
     * @param stream the event stream to replay
     * @param clazz  the type of aggregate to recreate
     * @return the recreated aggregate
     */
    public <T extends Aggregate> T get(final EventStream stream, final Class<T> clazz);
}