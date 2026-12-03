// From hmcts/cp-microservice-framework@release-17.104.0
// core/src/main/java/uk/gov/justice/services/core/dispatcher/DispatcherConfiguration.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.core.dispatcher;

import static java.lang.Boolean.parseBoolean;


import jakarta.inject.Inject;

public class DispatcherConfiguration {

    @org.springframework.beans.factory.annotation.Value("${rest.dispatcher.response.json.validation.enabled:false}")
    private String validateRestResponseJson;

    public boolean shouldValidateRestResponseJson() {
        return parseBoolean(validateRestResponseJson);
    }
}
