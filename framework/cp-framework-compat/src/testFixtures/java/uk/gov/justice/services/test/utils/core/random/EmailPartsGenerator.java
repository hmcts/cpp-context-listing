// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/test-utils/test-utils-core/src/main/java/uk/gov/justice/services/test/utils/core/random/EmailPartsGenerator.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.test.utils.core.random;

import static java.lang.String.format;
import static uk.gov.justice.services.test.utils.core.random.RandomGenerator.BOOLEAN;

public abstract class EmailPartsGenerator extends Generator<String> {

    private static final String COMMENT = "(comment)";

    protected String insertOptionalComment(final String emailPart) {
        String resultString = emailPart;
        final boolean includeComment = BOOLEAN.next();
        final boolean appendComment = BOOLEAN.next();

        if (includeComment) {
            if (appendComment) {
                resultString = format("%s%s", emailPart, COMMENT);
            } else {
                resultString = format("%s%s", COMMENT, emailPart);
            }
        }
        return resultString;
    }
}
