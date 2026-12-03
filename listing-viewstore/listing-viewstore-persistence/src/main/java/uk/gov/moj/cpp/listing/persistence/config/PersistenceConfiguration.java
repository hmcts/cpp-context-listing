package uk.gov.moj.cpp.listing.persistence.config;

import uk.gov.justice.services.common.converter.JsonObjectToObjectConverter;
import uk.gov.justice.services.common.converter.ObjectToJsonObjectConverter;
import uk.gov.justice.services.common.converter.ObjectToJsonValueConverter;
import uk.gov.justice.services.common.converter.StringToJsonObjectConverter;
import uk.gov.justice.services.common.converter.jackson.ObjectMapperProducer;
import uk.gov.justice.services.common.util.UtcClock;
import uk.gov.moj.cpp.listing.persistence.repository.DeltaSpikeJpaRepository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.hibernate.boot.model.naming.ImplicitNamingStrategyJpaCompliantImpl;
import org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl;
import org.hibernate.type.format.jackson.JacksonJsonFormatMapper;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Persistence wiring that makes Spring Data JPA + Hibernate 7 behave as listing's DeltaSpike Data +
 * Hibernate 5 on WildFly did. Set here — not in application YAML — so production and tests cannot differ.
 * <ul>
 *     <li><b>Repositories:</b> {@link DeltaSpikeJpaRepository} as the base class, for DeltaSpike's
 *     {@code save} semantics.</li>
 *     <li><b>Naming:</b> Hibernate's own strategies, not Spring Boot's snake_case default. Columns without an
 *     explicit name (e.g. {@code Hearing.totalCount}) keep their legacy names, which the native queries'
 *     result-set aliases ({@code ... as totalCount}) rely on.</li>
 *     <li><b>jsonb:</b> Hibernate's JSON mapping with a Jackson 2 mapper configured as hibernate-types'
 *     default, for the entities' Jackson 2 {@code JsonNode} fields.</li>
 *     <li><b>Framework beans:</b> the ported framework classes CDI used to inject — the framework-configured
 *     Jackson 2 {@code ObjectMapper} (not Spring Boot's Jackson 3 one), the JSON converters, {@code UtcClock}.</li>
 * </ul>
 */
@Configuration
@EnableJpaRepositories(basePackages = "uk.gov.moj.cpp.listing.persistence.repository",
        repositoryBaseClass = DeltaSpikeJpaRepository.class)
public class PersistenceConfiguration {

    @Bean
    public HibernatePropertiesCustomizer listingLegacyHibernateProperties() {
        return properties -> {
            properties.put("hibernate.physical_naming_strategy", new PhysicalNamingStrategyStandardImpl());
            properties.put("hibernate.implicit_naming_strategy", new ImplicitNamingStrategyJpaCompliantImpl());
            // jsonb <-> Jackson 2 JsonNode with the mapper hibernate-types used (new ObjectMapper().findAndRegisterModules())
            properties.put("hibernate.type.json_format_mapper",
                    new JacksonJsonFormatMapper(new ObjectMapper().findAndRegisterModules()));
        };
    }

    @Bean
    public ObjectMapperProducer objectMapperProducer() {
        return new ObjectMapperProducer();
    }

    @Bean
    public ObjectMapper objectMapper(final ObjectMapperProducer objectMapperProducer) {
        return objectMapperProducer.objectMapper();
    }

    @Bean
    public ObjectToJsonValueConverter objectToJsonValueConverter(final ObjectMapper objectMapper) {
        return new ObjectToJsonValueConverter(objectMapper);
    }

    @Bean
    public ObjectToJsonObjectConverter objectToJsonObjectConverter(final ObjectMapper objectMapper) {
        return new ObjectToJsonObjectConverter(objectMapper);
    }

    @Bean
    public JsonObjectToObjectConverter jsonObjectToObjectConverter(final ObjectMapper objectMapper) {
        return new JsonObjectToObjectConverter(objectMapper);
    }

    @Bean
    public StringToJsonObjectConverter stringToJsonObjectConverter() {
        return new StringToJsonObjectConverter();
    }

    @Bean
    public UtcClock utcClock() {
        return new UtcClock();
    }
}
