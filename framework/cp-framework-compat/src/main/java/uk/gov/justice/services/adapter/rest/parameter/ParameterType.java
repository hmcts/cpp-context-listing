// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-rest-core/src/main/java/uk/gov/justice/services/adapter/rest/parameter/ParameterType.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.adapter.rest.parameter;

/**
 * Enum containing types of HTTP query parameter types
 */
public enum ParameterType {

    /**
     * The supported types
     */
    STRING, NUMERIC, BOOLEAN;

    /**
     * Converts RAML parameter type to {@link ParameterType}
     *
     * @param ramlParamType RAML parameter type
     * @return a matching {@link ParameterType}
     */
    public static ParameterType valueOfQueryType(final String ramlParamType) {
        switch (ramlParamType) {
            case "STRING":
                return STRING;
            case "NUMBER":
                return NUMERIC;
            case "INTEGER":
                return NUMERIC;
            case "BOOLEAN":
                return BOOLEAN;
            default:
                return STRING;
        }
    }
}