// From cpp.platform.libraries cpp-platform-library-utils/cpp-platform-test-utils (as in cpp-platform-test-utils 17.104.5)
// src/test/java/uk/gov/moj/cpp/platform/test/serializable/NonSerializableMapAggregate.java
// Copied verbatim (doc/DESIGN.md §13): lets AggregateSerializationTest run unchanged under Gradle.
package uk.gov.moj.cpp.platform.test.serializable;

import uk.gov.justice.domain.aggregate.Aggregate;

import java.util.List;
import java.util.Map;

public class NonSerializableMapAggregate implements Aggregate {

    private Map<String, List<NonSerializableClass>> nonSerializableMap;

    @Override
    public Object apply(final Object event) {
        return null;
    }
}
