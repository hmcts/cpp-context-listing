// From hmcts/cp-framework-libraries@release-17.104.0
// framework-utilities/utilities/utilities-core/src/main/java/uk/gov/justice/services/common/converter/TypedConverter.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.common.converter;

/**
 * A converter converts a source object of type S to a target of type T.
 */
@FunctionalInterface
public interface TypedConverter<S, T> {

    /**
     * Convert the source object of type S to target type T.
     *
     * @param source the source object to convert, which must be an instance of S (never null)
     * @param clazz  convert source to this class.
     * @return the converted object, which must be an instance of T. Never returns null.
     * @throws IllegalArgumentException - if the source cannot be converted to the desired target
     *                                  type
     */
    <R extends T> R convert(final S source, final Class<R> clazz);
}
