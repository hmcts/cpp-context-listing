// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-common/src/main/java/uk/gov/justice/services/core/annotation/Adapter.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.annotation;


import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;


/**
 * Identifies adapters that receive messages from other service components. <p> Usage:
 * "@Adapter({@link Component#COMMAND_CONTROLLER}")
 */

@Retention(RUNTIME)
@Target(TYPE)
public @interface Adapter {

    String value();

}
