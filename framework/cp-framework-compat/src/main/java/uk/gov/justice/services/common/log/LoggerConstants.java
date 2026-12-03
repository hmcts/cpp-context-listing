// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-common/src/main/java/uk/gov/justice/services/common/log/LoggerConstants.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.log;

public final class LoggerConstants {

    public static final String REQUEST_DATA = "frameworkRequestData";
    public static final String SERVICE_CONTEXT = "serviceContext";
    public static final String METADATA = "metadata";

    private LoggerConstants() {
    }
}
