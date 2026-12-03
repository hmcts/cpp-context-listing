// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/handler/Handlers.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.handler;


import static java.util.Arrays.stream;

import uk.gov.justice.services.core.annotation.Handles;
import uk.gov.justice.services.core.handler.registry.exception.InvalidHandlerException;

import java.lang.reflect.Method;
import java.util.List;
import java.util.stream.Collectors;

public final class Handlers {

    private Handlers() {
    }

    /**
     * Finds all the handler methods from handler object annotated by {@link Handles}
     *
     * @param handler Handler object to be examined.
     * @return List of methods annotated with <code>Handles.class</code>.
     */
    public static List<Method> handlerMethodsFrom(final Object handler) {
        // Spring: a handler with @Transactional is a CGLIB subclass whose overriding methods carry no
        // annotations; look the @Handles methods up on the user class. Invoking them on the proxy
        // instance still goes through the proxy, so the transaction advice applies.
        final Class<?> handlerClass = org.springframework.util.ClassUtils.getUserClass(handler);
        final List<Method> handlerMethods = stream(handlerClass.getMethods())
                .filter(method -> method.isAnnotationPresent(Handles.class))
                .collect(Collectors.toList());

        if (handlerMethods.isEmpty()) {
            throw new InvalidHandlerException("Class " + handlerClass + " doesn't have any method annotated with the annotation @Handles");
        }

        return handlerMethods;
    }

}
