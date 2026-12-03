// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/extension/EventFoundEvent.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.extension;

import uk.gov.justice.domain.annotation.Event;

/**
 * Event representing the occurrence of a class with an {@link Event} annotation having been
 * identified by the framework.
 */
public class EventFoundEvent {

    private final Class<?> clazz;
    private final String eventName;

    public EventFoundEvent(final Class<?> clazz, final String eventName) {
        this.clazz = clazz;
        this.eventName = eventName;
    }

    public Class<?> getClazz() {
        return clazz;
    }

    public String getEventName() {
        return eventName;
    }
}
