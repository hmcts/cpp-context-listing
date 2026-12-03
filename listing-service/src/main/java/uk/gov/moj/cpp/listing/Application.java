package uk.gov.moj.cpp.listing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot entry point replacing the WildFly deployment of {@code listing-service.war}.
 *
 * <p>No business endpoints are wired yet. See {@code doc/DESIGN.md §13} for what has moved across so far.
 */
// One component scan for the whole application: FrameworkRuntimeConfiguration's (CDI-equivalent rules).
// Auto-configuration packages (JPA entities, Spring Data repositories) stay rooted at this package.
@SpringBootApplication(scanBasePackageClasses = uk.gov.moj.cpp.listing.config.FrameworkRuntimeConfiguration.class)
@SuppressWarnings("HideUtilityClassConstructor")
public class Application {

    public static void main(final String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
