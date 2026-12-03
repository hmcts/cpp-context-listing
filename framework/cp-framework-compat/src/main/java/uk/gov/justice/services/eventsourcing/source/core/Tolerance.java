// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-event-stream/src/main/java/uk/gov/justice/services/eventsourcing/source/core/Tolerance.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.eventsourcing.source.core;


public enum Tolerance {

    CONSECUTIVE, NON_CONSECUTIVE
}
