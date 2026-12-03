// From hmcts/cp-microservice-framework@release-17.104.0
// messaging/messaging-core/src/main/java/uk/gov/justice/services/messaging/spi/IncompatibleJsonPayloadTypeException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.spi;

public class IncompatibleJsonPayloadTypeException extends RuntimeException{

    public IncompatibleJsonPayloadTypeException(final String message) {
        super(message);
    }
}
