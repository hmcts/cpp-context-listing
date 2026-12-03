// From cpp.platform.libraries cpp-platform-library-utils/cpp-platform-test-utils (as in cpp-platform-test-utils 17.104.5)
// src/test/java/uk/gov/moj/cpp/platform/test/serializable/AggregateWithSerializableClassWithNonSerializableAndSerializableFields.java
// Copied verbatim (doc/DESIGN.md §13): lets AggregateSerializationTest run unchanged under Gradle.
package uk.gov.moj.cpp.platform.test.serializable;

import uk.gov.justice.domain.aggregate.Aggregate;

import java.util.List;
import java.util.Map;

public class AggregateWithSerializableClassWithNonSerializableAndSerializableFields implements Aggregate {

    private SerializableClassWithNonSerializableField serializableClassWithNonSerializableField;
    private SerializableClassWithNonSerializableField serializableClassWithNonSerializableField2;
    private NonSerializableClass nonSerializableClass;
    private List<SerializableClassWithNonSerializableField> serializableClassWithNonSerializableFieldList;
    private Map<String, SerializableClassWithNonSerializableField> serializableClassWithNonSerializableFieldMap;
    private Map<String, List<SerializableClassWithNonSerializableField>> serializableClassWithNonSerializableFieldMap2;
    private Map<String, List<SerializableAggregate>> stringListMap;
    private List<SerializableAggregate> serializableAggregates;
    private String regularStringField;

    @Override
    public Object apply(final Object event) {
        return null;
    }
}
