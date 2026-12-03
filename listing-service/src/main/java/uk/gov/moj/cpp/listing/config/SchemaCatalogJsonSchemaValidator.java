package uk.gov.moj.cpp.listing.config;

import static java.lang.String.format;

import uk.gov.justice.services.core.json.JsonSchemaValidationException;
import uk.gov.justice.services.core.json.JsonSchemaValidator;
import uk.gov.justice.services.core.json.PayloadExtractor;
import uk.gov.justice.services.core.json.SchemaLoadingException;
import uk.gov.justice.services.core.mapping.MediaType;
import uk.gov.justice.services.core.mapping.SchemaIdMappingCache;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.everit.json.schema.Schema;
import org.everit.json.schema.ValidationException;
import org.everit.json.schema.loader.SchemaLoader;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * The framework's JSON schema validation (its {@code BackwardsCompatibleJsonSchemaValidator} over
 * {@code SchemaCatalogAwareJsonSchemaValidator} / {@code FileBasedJsonSchemaValidator}), with everit — the
 * library WildFly used, draft-04 — and the same rules:
 * <ul>
 *     <li>with a media type: its schema id from the generated {@code *MediaTypeToSchemaIdMapper}s (kept,
 *     ADR 002) through {@link SchemaIdMappingCache}; without one, or with no mapping, the schema
 *     {@code json/schema/<action>.json};</li>
 *     <li>the payload is the JSON minus {@code _metadata} (ported {@code PayloadExtractor});</li>
 *     <li>actions in {@code schema.validation.action.whitelist} (default {@code audit.events.audit-recorded})
 *     are not validated.</li>
 * </ul>
 * The framework resolved {@code $ref}s through the {@code META-INF/schema_catalog.json} files its Maven plugin
 * generated per jar — each a list of schema id → {@code json/schema/...} file. The same index is built here
 * by reading the {@code id} of every {@code json/schema/**.json} on the classpath (listing's modules and the
 * CPP core-domain schemas the WAR carried in two jars, now vendored in {@code src/core-domain/resources}).
 * First one wins for a duplicate id.
 */
public class SchemaCatalogJsonSchemaValidator implements JsonSchemaValidator {

    private static final Logger LOGGER = LoggerFactory.getLogger(SchemaCatalogJsonSchemaValidator.class);
    private static final String SCHEMA_LOCATION = "json/schema/%s.json";

    private final SchemaIdMappingCache schemaIdMappingCache;
    private final Set<String> notValidated;
    private final PayloadExtractor payloadExtractor = new PayloadExtractor();
    private final Map<String, Resource> catalog;
    private final Map<String, Schema> schemas = new ConcurrentHashMap<>();

    public SchemaCatalogJsonSchemaValidator(final SchemaIdMappingCache schemaIdMappingCache, final Set<String> notValidated) {
        this.schemaIdMappingCache = schemaIdMappingCache;
        this.notValidated = notValidated;
        this.catalog = catalog();
        LOGGER.info("JSON schema catalog: {} schema ids", catalog.size());
    }

    @Override
    public void validate(final String envelopeJson, final String actionName) {
        validateAgainst(fileBasedSchema(actionName), envelopeJson);
    }

    @Override
    public void validate(final String envelopeJson, final String actionName, final Optional<MediaType> mediaType) {
        if (notValidated.contains(actionName)) {
            return;
        }
        final Optional<String> schemaId = mediaType.flatMap(schemaIdMappingCache::schemaIdFor);
        validateAgainst(schemaId.map(this::schemaById).orElseGet(() -> fileBasedSchema(actionName)), envelopeJson);
    }

    private void validateAgainst(final Schema schema, final String envelopeJson) {
        try {
            schema.validate(payloadExtractor.extractPayloadFrom(envelopeJson));
        } catch (final ValidationException e) {
            throw new JsonSchemaValidationException(e.getMessage(), e);
        }
    }

    private Schema fileBasedSchema(final String actionName) {
        final String location = format(SCHEMA_LOCATION, actionName);
        return schemas.computeIfAbsent(location, key -> load(new PathMatchingResourcePatternResolver().getResource("classpath:" + key), key));
    }

    private Schema schemaById(final String schemaId) {
        return schemas.computeIfAbsent(schemaId, id -> {
            final Resource resource = catalog.get(id);
            if (resource == null) {
                throw new SchemaLoadingException(format("Failed to find schema with id '%s' in the schema catalog", id));
            }
            return load(resource, id);
        });
    }

    private Schema load(final Resource resource, final String name) {
        if (!resource.exists()) {
            throw new SchemaLoadingException(format("Failed to load schema %s", name));
        }
        try (InputStream in = resource.getInputStream()) {
            return SchemaLoader.builder()
                    .schemaJson(new JSONObject(new JSONTokener(in)))
                    .schemaClient(this::openById)
                    .build().load().build();
        } catch (final IOException e) {
            throw new SchemaLoadingException(format("Failed to load schema %s", name), e);
        }
    }

    /** {@code $ref} resolution: the catalog, as the framework's {@code SchemaCatalogResolver}. */
    private InputStream openById(final String url) {
        final String id = url.contains("#") ? url.substring(0, url.indexOf('#')) : url;
        final Resource resource = catalog.get(id);
        if (resource == null) {
            throw new SchemaLoadingException(format("Failed to resolve schema reference '%s' from the schema catalog", url));
        }
        try {
            return resource.getInputStream();
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, Resource> catalog() {
        final Map<String, Resource> index = new HashMap<>();
        try {
            for (final Resource resource : new PathMatchingResourcePatternResolver().getResources("classpath*:json/schema/**/*.json")) {
                try (InputStream in = resource.getInputStream()) {
                    final Object json = new JSONTokener(in).nextValue();
                    if (json instanceof JSONObject schema && schema.has("id")) {
                        index.putIfAbsent(schema.getString("id"), resource);
                    }
                } catch (final RuntimeException notASchema) {
                    LOGGER.debug("not a JSON schema: {}", resource);
                }
            }
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
        return index;
    }
}
