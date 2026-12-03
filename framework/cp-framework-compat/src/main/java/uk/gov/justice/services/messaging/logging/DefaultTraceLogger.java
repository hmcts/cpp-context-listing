// From hmcts/cp-microservice-framework@release-17.104.0
// messaging/messaging-core/src/main/java/uk/gov/justice/services/messaging/logging/DefaultTraceLogger.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.logging;

import java.util.function.Supplier;

import org.slf4j.Logger;

public class DefaultTraceLogger implements TraceLogger {

    @Override
    public void trace(final Logger logger, final Supplier<String> supplier) {
        LoggerUtils.trace(logger, supplier);
    }
}