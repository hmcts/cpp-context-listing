// From hmcts/cp-microservice-framework@release-17.104.0
// framework-generators/rest-client-core/src/main/java/uk/gov/justice/services/clients/core/webclient/WebTargetFactoryFactory.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.clients.core.webclient;

import jakarta.inject.Inject;
public class WebTargetFactoryFactory {

    @Inject
    BaseUriFactory baseUriFactory;

    public WebTargetFactory create() {
        return new WebTargetFactory(baseUriFactory);
    }
}
