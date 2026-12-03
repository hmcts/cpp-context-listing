// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-core/src/main/java/uk/gov/justice/services/core/mapping/MediaTypes.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.mapping;

import static java.util.Optional.ofNullable;

import java.util.Optional;

public class MediaTypes {

    private final MediaType requestMediaType;
    private final MediaType responseMediaType;

    public MediaTypes(final MediaType requestMediaType, final MediaType responseMediaType) {
        this.requestMediaType = requestMediaType;
        this.responseMediaType = responseMediaType;
    }

    public Optional<MediaType> getRequestMediaType() {
        return ofNullable(requestMediaType);
    }

    public Optional<MediaType> getResponseMediaType() {
        return ofNullable(responseMediaType);
    }
}
