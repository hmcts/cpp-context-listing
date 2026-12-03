package uk.gov.moj.cpp.listing.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.support.AbstractBeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * cp-audit-filter-springboot, wired exactly as courtscheduler does (its {@code AuditFilterConfig}): the
 * filter replaces the framework's audit interceptor and reads the OpenAPI spec to name the audited action.
 * Off unless {@code LISTING_HTTP_AUDIT_ENABLED} / {@code LISTING_AUDIT_ENABLED} (application-audit.yml).
 */
@Configuration
public class AuditFilterConfig {

    /** The audit library's own beans; it injects them into each other by name. */
    static final List<String> AUDIT_LIBRARY_BEANS = List.of("auditConnectionFactory", "auditJmsTemplate", "auditObjectMapper");

    @Bean
    public String auditOpenApiRestSpec(
            @Value("${audit.http.openapi-rest-spec:openapi/listing-api.openapi.yml}") final String openApiRestSpec) {
        return openApiRestSpec;
    }

    @Bean
    public Boolean auditHttpEnabled(@Value("${audit.http.enabled:false}") final boolean enabled) {
        return enabled;
    }

    /**
     * With audit on, the library registers its connection factory and JMS template as {@code @Primary} and adds a
     * second {@code ObjectMapper}. Listing injects those types too: the second mapper stops the application
     * starting, and the primary factory would carry listing's commands and events without the
     * {@code enable1xPrefixes} and credentials of {@code spring.artemis}. Keep the library's beans for the library
     * (it asks for them by name) and out of everyone else's injection points (doc/DESIGN.md §8).
     */
    @Bean
    public static BeanFactoryPostProcessor auditBeansOnlyForTheAuditLibrary() {
        return beanFactory -> AUDIT_LIBRARY_BEANS.stream()
                .filter(beanFactory::containsBeanDefinition)
                .map(beanFactory::getBeanDefinition)
                .forEach(AuditFilterConfig::onlyWhenAskedForByName);
    }

    private static void onlyWhenAskedForByName(final BeanDefinition definition) {
        definition.setPrimary(false);
        if (definition instanceof AbstractBeanDefinition abstractDefinition) {
            abstractDefinition.setDefaultCandidate(false);
        }
    }
}
