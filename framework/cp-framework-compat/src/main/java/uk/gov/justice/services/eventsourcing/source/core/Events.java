// From hmcts/cp-event-store@release-17.104.0
// event-sourcing/event-source/src/main/java/uk/gov/justice/services/eventsourcing/source/core/Events.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.eventsourcing.source.core;

import java.util.Arrays;
import java.util.stream.Stream;

public final class Events {

    private Events() {
    }

    public static Stream<Object> streamOf(final Object... objects) {
        return Arrays.stream(objects);
    }

}
