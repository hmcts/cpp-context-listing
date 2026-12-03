// From cpp.platform.libraries cpp-platform-library-utils/cpp-platform-test-utils (as in cpp-platform-test-utils 17.104.5)
// src/test/java/uk/gov/moj/cpp/platform/test/serializable/SerializableClassWithNonSerializableField.java
// Copied verbatim (doc/DESIGN.md §13): lets AggregateSerializationTest run unchanged under Gradle.
package uk.gov.moj.cpp.platform.test.serializable;


import java.io.Serializable;

public class SerializableClassWithNonSerializableField implements Serializable {

    private NonSerializableClass nonSerializableClass;

}
