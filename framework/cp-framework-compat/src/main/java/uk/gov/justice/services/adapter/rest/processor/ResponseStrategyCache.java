// From hmcts/cp-microservice-framework@release-17.104.0
// framework-generators/rest-adapter-core/src/main/java/uk/gov/justice/services/adapter/rest/processor/ResponseStrategyCache.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.adapter.rest.processor;


import static java.lang.String.format;

import uk.gov.justice.services.adapter.rest.processor.response.ResponseStrategy;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.inject.Inject;
public class ResponseStrategyCache {

    private final Map<String, ResponseStrategy> strategies = new ConcurrentHashMap<>();

    // CDI BeanManager lookup by @Named name -> the Spring bean of that name
    @Inject
    private org.springframework.beans.factory.BeanFactory beanFactory;

    public ResponseStrategy responseStrategyOf(final String responseStrategyName) {
        return strategies.computeIfAbsent(responseStrategyName, s -> strategyFromContext(responseStrategyName));
    }

    @SuppressWarnings("unchecked")
    private ResponseStrategy strategyFromContext(final String responseStrategyName) {
        if (!beanFactory.containsBean(responseStrategyName)) {
            throw new IllegalArgumentException(format("Response response not found: %s", responseStrategyName));
        }
        return beanFactory.getBean(responseStrategyName, ResponseStrategy.class);
    }
}