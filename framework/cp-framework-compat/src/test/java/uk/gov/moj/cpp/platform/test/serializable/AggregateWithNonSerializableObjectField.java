// From cpp.platform.libraries cpp-platform-library-utils/cpp-platform-test-utils (as in cpp-platform-test-utils 17.104.5)
// src/test/java/uk/gov/moj/cpp/platform/test/serializable/AggregateWithNonSerializableObjectField.java
// Copied verbatim (doc/DESIGN.md §13): lets AggregateSerializationTest run unchanged under Gradle.
package uk.gov.moj.cpp.platform.test.serializable;

import uk.gov.justice.domain.aggregate.Aggregate;

public class AggregateWithNonSerializableObjectField implements Aggregate {

    private NonSerializableClass nonSerializableClass;

    @Override
    public Object apply(final Object event) {
        return null;
    }
}
