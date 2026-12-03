// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-domain/src/main/java/uk/gov/justice/domain/annotation/Event.java
// copied verbatim, same package (generated and aggregate code import it unchanged).
package uk.gov.justice.domain.annotation;


import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Identifies POJOs that are defining system events. <p> Usage: @Event("event-name")
 */

@Retention(RUNTIME)
@Target(TYPE)
public @interface Event {

    public static final String SYSTEM_EVENTS = "system.events.";

    String value();
}
