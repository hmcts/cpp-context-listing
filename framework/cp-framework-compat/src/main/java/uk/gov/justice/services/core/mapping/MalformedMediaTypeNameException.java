// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/mapping/MalformedMediaTypeNameException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.mapping;

public class MalformedMediaTypeNameException extends RuntimeException {

    private static final long serialVersionUID = 5426383027375213199L;

    public MalformedMediaTypeNameException(final String message) {
        super(message);
    }
}
