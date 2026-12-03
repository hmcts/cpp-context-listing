// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-common/src/main/java/uk/gov/justice/services/core/annotation/CustomServiceComponent.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.annotation;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;


/**
 * Identifies custom service components. <p> Usage: @CustomServiceComponent("CUSTOM_API")
 */
@Retention(RUNTIME)
@Target({TYPE, FIELD})
public @interface CustomServiceComponent {

    String value();
}
