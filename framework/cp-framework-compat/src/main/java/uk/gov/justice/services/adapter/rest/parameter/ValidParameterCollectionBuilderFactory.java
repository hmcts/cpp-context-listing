// From hmcts/cp-microservice-framework@release-17.104.0
// framework-generators/rest-adapter-core/src/main/java/uk/gov/justice/services/adapter/rest/parameter/ValidParameterCollectionBuilderFactory.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.adapter.rest.parameter;

import jakarta.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ValidParameterCollectionBuilderFactory implements ParameterCollectionBuilderFactory {

    @Override
    public ParameterCollectionBuilder create() {

        final Logger logger = LoggerFactory.getLogger(ParameterCollectionBuilder.class);

        return new ValidParameterCollectionBuilder(logger);
    }
}