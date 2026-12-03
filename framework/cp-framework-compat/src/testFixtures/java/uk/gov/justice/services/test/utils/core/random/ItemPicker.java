// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/test-utils/test-utils-core/src/main/java/uk/gov/justice/services/test/utils/core/random/ItemPicker.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.test.utils.core.random;

import static com.google.common.collect.Lists.newArrayList;

import java.util.List;

public class ItemPicker<T> extends Generator<T> {

    private final List<T> items;

    public ItemPicker(final T... items) {
        this.items = newArrayList(items);
    }

    public ItemPicker(final List<T> items) {
        this.items = items;
    }

    @Override
    public T next() {
        return items.get(RANDOM.nextInt(items.size()));
    }
}
