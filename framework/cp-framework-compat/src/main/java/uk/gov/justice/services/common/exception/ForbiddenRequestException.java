// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-common/src/main/java/uk/gov/justice/services/common/exception/ForbiddenRequestException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.exception;


public class ForbiddenRequestException extends RuntimeException {
    public ForbiddenRequestException(final String message) {
        super(message);
    }
}
