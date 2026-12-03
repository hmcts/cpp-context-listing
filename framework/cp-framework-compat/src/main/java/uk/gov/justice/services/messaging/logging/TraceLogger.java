// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/messaging/logging/TraceLogger.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.logging;

import java.util.function.Supplier;

import org.slf4j.Logger;

public interface TraceLogger {

    void trace(final Logger logger, final Supplier<String> supplier);
}