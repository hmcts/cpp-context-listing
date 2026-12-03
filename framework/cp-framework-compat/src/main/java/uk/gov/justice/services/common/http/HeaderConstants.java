// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-common/src/main/java/uk/gov/justice/services/common/http/HeaderConstants.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.http;

public final class HeaderConstants {

    public static final String ID = "CPPID";
    public static final String USER_ID = "CJSCPPUID";
    public static final String SESSION_ID = "CPPSID";
    public static final String NAME = "CPPNAME";
    public static final String CAUSATION = "CPPCAUSATION";
    public static final String CLIENT_CORRELATION_ID = "CPPCLIENTCORRELATIONID";

    private HeaderConstants() {
    }
}
