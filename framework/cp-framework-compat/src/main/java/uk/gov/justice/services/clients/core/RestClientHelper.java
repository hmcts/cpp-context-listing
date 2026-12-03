// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-rest-client/src/main/java/uk/gov/justice/services/clients/core/RestClientHelper.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.clients.core;

import java.util.Set;

public interface RestClientHelper {

    /**
     * Extracts the path parameters from a path.
     *
     * @param path the path with parameter names wrapped in curly brackets
     * @return the set of parameter names found in the given path
     */
    Set<String> extractPathParametersFromPath(final String path);
}