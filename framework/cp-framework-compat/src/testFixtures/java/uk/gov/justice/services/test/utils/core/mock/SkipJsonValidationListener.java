// From hmcts/cp-microservice-framework@release-17.104.0
// test-utils/test-utils-core/src/main/java/uk/gov/justice/services/test/utils/core/mock/SkipJsonValidationListener.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.test.utils.core.mock;


import org.mockito.listeners.InvocationListener;
import org.mockito.listeners.MethodInvocationReport;

public class SkipJsonValidationListener implements InvocationListener {
    @Override
    public void reportInvocation(final MethodInvocationReport methodInvocationReport) {

    }
}
