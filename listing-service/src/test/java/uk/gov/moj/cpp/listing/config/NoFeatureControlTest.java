package uk.gov.moj.cpp.listing.config;

import static org.assertj.core.api.Assertions.assertThat;

import uk.gov.justice.services.core.annotation.FeatureControl;
import uk.gov.justice.services.core.annotation.Features;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.MethodMetadata;
import org.springframework.core.type.classreading.CachingMetadataReaderFactory;
import org.springframework.core.type.classreading.MetadataReader;

/**
 * On WildFly a handler annotated {@code @FeatureControl} was skipped while its feature toggle was off (the
 * framework's feature-control interceptor, refreshed by the {@code REFRESH_FEATURE_CACHE} system command). The
 * Spring Boot runtime has no feature control: the dispatcher records the names and ignores them. Listing has no
 * such handler; this keeps it so, rather than let a toggle be silently ignored (doc/DESIGN.md §9 P13).
 */
class NoFeatureControlTest {

    @Test
    void noListingHandlerIsFeatureControlled() throws Exception {
        final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        final CachingMetadataReaderFactory readers = new CachingMetadataReaderFactory(resolver);
        final List<String> controlled = new ArrayList<>();
        final List<String> scanned = new ArrayList<>();

        final Resource[] classes = resolver.getResources("classpath*:uk/gov/moj/cpp/listing/**/*.class");
        for (final Resource resource : classes) {
            final MetadataReader reader = readers.getMetadataReader(resource);
            scanned.add(reader.getClassMetadata().getClassName());
            for (final String annotation : List.of(FeatureControl.class.getName(), Features.class.getName())) {
                for (final MethodMetadata method : reader.getAnnotationMetadata().getAnnotatedMethods(annotation)) {
                    controlled.add(method.getDeclaringClassName() + "." + method.getMethodName());
                }
            }
        }

        // the scan really saw the handler modules, not only this module's classes
        assertThat(scanned).contains("uk.gov.moj.cpp.listing.command.handler.ListingNoteCommandHandler");
        assertThat(controlled).as("handlers with @FeatureControl, which Spring Boot would not honour").isEmpty();
    }
}
