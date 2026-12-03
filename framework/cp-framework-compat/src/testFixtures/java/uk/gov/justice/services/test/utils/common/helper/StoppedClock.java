// From hmcts/cp-microservice-framework@release-17.104.0
// test-utils/test-utils-common/src/main/java/uk/gov/justice/services/test/utils/common/helper/StoppedClock.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.test.utils.common.helper;

import uk.gov.justice.services.common.util.Clock;

import java.time.ZonedDateTime;

/**
 * A stopped clock implementation for testing - for when you want all calls to the clock to return
 * the same time.
 */
public class StoppedClock implements Clock {

    private final ZonedDateTime zonedDateTime;

    public StoppedClock(final ZonedDateTime zonedDateTime) {
        this.zonedDateTime = zonedDateTime;
    }

    @Override
    public ZonedDateTime now() {
        return zonedDateTime;
    }
}
