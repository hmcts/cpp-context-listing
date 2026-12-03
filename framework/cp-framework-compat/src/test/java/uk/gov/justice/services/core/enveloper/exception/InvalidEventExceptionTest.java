// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/test/java/uk/gov/justice/services/core/enveloper/exception/InvalidEventExceptionTest.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.enveloper.exception;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.core.Is.is;

import org.junit.jupiter.api.Test;

public class InvalidEventExceptionTest {

    @Test
    public void shouldCreateInstanceOfInvalidEventExceptionWithMessage() throws Exception {
        final InvalidEventException exception = new InvalidEventException("Test message");
        assertThat(exception.getMessage(), is("Test message"));
        assertThat(exception, instanceOf(RuntimeException.class));
    }
}