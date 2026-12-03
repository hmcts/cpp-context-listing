// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/mapping/SchemaIdMappingCache.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.mapping;

import java.util.Optional;

public interface SchemaIdMappingCache {

    /**
     * Get the schema id for a given media type from the cache of {@link MediaType} to schema id.
     *
     * @param mediaType the {@link MediaType} to look up
     * @return Optional of the schema id or Optional.empty() if not found
     */
    Optional<String> schemaIdFor(final MediaType mediaType);
}
