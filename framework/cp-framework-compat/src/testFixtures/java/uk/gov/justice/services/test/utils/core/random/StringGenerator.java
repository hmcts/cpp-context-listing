// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/test-utils/test-utils-core/src/main/java/uk/gov/justice/services/test/utils/core/random/StringGenerator.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.test.utils.core.random;

import static java.lang.String.format;
import static org.apache.commons.lang3.RandomStringUtils.randomAlphanumeric;

public class StringGenerator extends Generator<String> {

    private static final int DEFAULT_MAX = 10;
    private final int length;

    public StringGenerator() {
        this(DEFAULT_MAX);
    }

    public StringGenerator(final int length) {
        if (length <= 0) {
            throw new IllegalArgumentException(format("String length needs to be greater than zero. Got %s", length));
        }
        this.length = length;
    }

    @Override
    public String next() {
        return randomAlphanumeric(length);
    }
}
