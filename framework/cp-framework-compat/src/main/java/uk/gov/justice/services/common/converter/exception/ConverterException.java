// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/exception/ConverterException.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter.exception;

public class ConverterException extends RuntimeException {

    private static final long serialVersionUID = 4101915933800790698L;

    public ConverterException(final String message) {
        super(message);
    }

    public ConverterException(final String message, Throwable cause) {
        super(message, cause);
    }

}
