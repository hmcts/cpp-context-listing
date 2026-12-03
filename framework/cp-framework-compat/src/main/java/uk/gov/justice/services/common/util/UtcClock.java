// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/util/UtcClock.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.util;

import static java.time.ZoneOffset.UTC;
import static java.time.temporal.ChronoUnit.MILLIS;

import java.time.ZonedDateTime;


/**
 * Implementation of a clock that always generates a {@link java.time.ZonedDateTime} in UTC.
 */
public class UtcClock implements Clock {

    /**
     * @return The current UTC time truncated to milliseconds
     */
    @Override
    public ZonedDateTime now() {
        return ZonedDateTime.now(UTC).truncatedTo(MILLIS);
    }
}
