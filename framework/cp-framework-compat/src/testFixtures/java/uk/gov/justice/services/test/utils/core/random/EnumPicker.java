// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/test-utils/test-utils-core/src/main/java/uk/gov/justice/services/test/utils/core/random/EnumPicker.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.test.utils.core.random;

import static uk.gov.justice.services.test.utils.core.random.RandomGenerator.integer;

public class EnumPicker<T extends Enum<?>> extends Generator<T> {

    private final Class<T> clazz;
    private final Generator<Integer> generator;

    public EnumPicker(final Class<T> clazz) {
        this.clazz = clazz;
        this.generator = integer(clazz.getEnumConstants().length);
    }

    @Override
    public T next() {
        return this.clazz.getEnumConstants()[generator.next()];
    }
}
