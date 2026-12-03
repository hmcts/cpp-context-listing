// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/messaging/logging/LoggerUtils.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.logging;

import java.util.function.Supplier;

import org.slf4j.Logger;

public final class LoggerUtils {

    private LoggerUtils() {
    }

    public static void trace(final Logger logger, final Supplier<String> supplier) {

        if (logger.isTraceEnabled()) {
            try {
                logger.trace(supplier.get());
            } catch (Exception e) {
                logger.error("Could not generate trace log message", e);
            }
        }
    }
}
