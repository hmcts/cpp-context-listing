// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/util/Clock.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.util;

import java.time.ZonedDateTime;

/**
 * Interface for clock providers.
 */
public interface Clock {

    ZonedDateTime now();
}
