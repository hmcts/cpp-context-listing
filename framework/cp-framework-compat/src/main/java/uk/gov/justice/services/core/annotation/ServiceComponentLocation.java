// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-common/src/main/java/uk/gov/justice/services/core/annotation/ServiceComponentLocation.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.annotation;

import org.springframework.beans.factory.InjectionPoint;

public enum ServiceComponentLocation {

    LOCAL,
    REMOTE;

    /**
     * Used by the AnnotationScanner to get the location for a given Class.  Checks for the
     * {@link Remote} annotation and returns REMOTE if present on the given Class.
     *
     * @param clazz the Class to check
     * @return the service component location
     */
    public static ServiceComponentLocation componentLocationFrom(final Class<?> clazz) {
        return (clazz.isAnnotationPresent(Remote.class) || clazz.isAnnotationPresent(Direct.class)) ? REMOTE : LOCAL;
    }

    /**
     * Used to get the location for a given InjectionPoint.  Checks
     * for {@link Adapter} or {@link CustomAdapter} annotations and returns LOCAL if present on the
     * Class containing the given InjectionPoint.
     *
     * @param injectionPoint the InjectionPoint to check
     * @return the service component location
     */
    public static ServiceComponentLocation componentLocationFrom(final InjectionPoint injectionPoint) {

        final Class<?> targetClass = injectionPoint.getMember().getDeclaringClass();
        return targetClass.isAnnotationPresent(Adapter.class)
                || targetClass.isAnnotationPresent(CustomAdapter.class)
                || targetClass.isAnnotationPresent(DirectAdapter.class) ? LOCAL : REMOTE;
    }
}
