// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/mapping/MalformedMediaTypeException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.mapping;

public class MalformedMediaTypeException extends RuntimeException {

    private static final long serialVersionUID = -7396471821477969237L;

    public MalformedMediaTypeException(final String message) {
        super(message);
    }
}
