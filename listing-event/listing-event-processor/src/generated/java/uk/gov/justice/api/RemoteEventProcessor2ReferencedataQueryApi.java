package uk.gov.justice.api;

import java.lang.String;
import java.util.HashSet;
import java.util.Set;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import uk.gov.justice.services.adapter.rest.parameter.ParameterType;
import uk.gov.justice.services.clients.core.EndpointDefinition;
import uk.gov.justice.services.clients.core.QueryParam;
import uk.gov.justice.services.clients.core.RestClientHelper;
import uk.gov.justice.services.clients.core.RestClientProcessor;
import uk.gov.justice.services.core.annotation.FrameworkComponent;
import uk.gov.justice.services.core.annotation.Handles;
import uk.gov.justice.services.core.annotation.Remote;
import uk.gov.justice.services.core.enveloper.Enveloper;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.logging.TraceLogger;

@Remote
@FrameworkComponent("EVENT_PROCESSOR")
public final class RemoteEventProcessor2ReferencedataQueryApi {
  private static final Logger LOGGER = org.slf4j.LoggerFactory.getLogger(RemoteEventProcessor2ReferencedataQueryApi.class);

  private static final String BASE_URI = "http://localhost:8080/referencedata-query-api/query/api/rest/referencedata";

  @Inject
  RestClientProcessor restClientProcessor;

  @Inject
  RestClientHelper restClientHelper;

  @Inject
  Enveloper enveloper;

  @Inject
  TraceLogger traceLogger;

  @Handles("referencedata.query.results")
  public JsonEnvelope getResultsreferencedataQueryResults(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/results";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("code", false, ParameterType.STRING));
    queryParams.add(new QueryParam("category", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.results");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.result")
  public JsonEnvelope getResultsResultIdReferencedataQueryResult(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/results/{resultId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.result");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.organisationunits")
  public JsonEnvelope getOrganisationunitsreferencedataQueryOrganisationunits(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisationunits";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("oucodeL1Code", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucodeL2Code", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucodeL3Code", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("spiOucode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.organisationunits");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.organisation-unit")
  public JsonEnvelope getOrganisationUnitsIdReferencedataQueryOrganisationUnit(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisation-units/{id}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.organisation-unit");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.organisation-unit.v2")
  public JsonEnvelope getOrganisationUnitsIdReferencedataQueryOrganisationUnitV2(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisation-units/{id}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.organisation-unit.v2");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.courts-cps-bu")
  public JsonEnvelope getCourtsCpsBureferencedataQueryCourtsCpsBu(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courts-cps-bu";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("oucode", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.courts-cps-bu");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.org-area")
  public JsonEnvelope getOrgAreasreferencedataQueryOrgArea(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/org-areas";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("oulevel1code", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oulevel2code", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.org-area");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.country-nationality")
  public JsonEnvelope getCountryNationalityreferencedataQueryCountryNationality(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/country-nationality";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("id", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isoCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cjsCode", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("date", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.country-nationality");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get-country-nationality")
  public JsonEnvelope getCountryNationalityreferencedataQueryGetCountryNationality(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/country-nationality";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("id", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isoCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cjsCode", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("date", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get-country-nationality");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.hearing-types")
  public JsonEnvelope getHearingTypesreferencedataQueryHearingTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.hearing-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.all-hearing-types")
  public JsonEnvelope getHearingTypesreferencedataQueryAllHearingTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.all-hearing-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.all-versions-hearing-types")
  public JsonEnvelope getHearingTypesreferencedataQueryAllVersionsHearingTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.all-versions-hearing-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.genders")
  public JsonEnvelope getGendersreferencedataQueryGenders(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/genders";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("genderCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.genders");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.action-classifications")
  public JsonEnvelope getActionClassificationsreferencedataQueryActionClassifications(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/action-classifications";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("code", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.action-classifications");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.languages")
  public JsonEnvelope getLanguagesreferencedataQueryLanguages(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/languages";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("languageCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.languages");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.offence-fine-levels")
  public JsonEnvelope getOffenceFineLevelsreferencedataQueryOffenceFineLevels(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/offence-fine-levels";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.offence-fine-levels");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.enforcement-area")
  public JsonEnvelope getEnforcementAreareferencedataQueryEnforcementArea(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/enforcement-area";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("postcode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("localJusticeAreaNationalCourtCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.enforcement-area");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.enforcement-area.v2")
  public JsonEnvelope getEnforcementAreareferencedataQueryEnforcementAreaV2(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/enforcement-area";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("postcode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("localJusticeAreaNationalCourtCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.enforcement-area.v2");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.sections")
  public JsonEnvelope getSectionsreferencedataQuerySections(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/sections";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.sections");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.case-markers")
  public JsonEnvelope getCaseMarkersreferencedataCaseMarkers(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case-markers";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("usage", false, ParameterType.STRING));
    queryParams.add(new QueryParam("teams", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.case-markers");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.case-markers.v2")
  public JsonEnvelope getCaseMarkersreferencedataCaseMarkersV2(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case-markers";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("usage", false, ParameterType.STRING));
    queryParams.add(new QueryParam("teams", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.case-markers.v2");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.active.case-markers")
  public JsonEnvelope getCaseMarkersreferencedataActiveCaseMarkers(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case-markers";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("usage", false, ParameterType.STRING));
    queryParams.add(new QueryParam("teams", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.active.case-markers");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.case-document-classifications")
  public JsonEnvelope getCaseDocumentClassificationsreferencedataQueryCaseDocumentClassifications(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case-document-classifications";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.case-document-classifications");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-result-definition")
  public JsonEnvelope getResultDefinitionsResultDefinitionIdReferencedataGetResultDefinition(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/result-definitions/{resultDefinitionId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-result-definition");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-result-definition-withdrawn")
  public JsonEnvelope getResultDefinitionsWithdrawnreferencedataGetResultDefinitionWithdrawn(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/result-definitions/withdrawn";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-result-definition-withdrawn");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-result-definition-next-hearing")
  public JsonEnvelope getResultDefinitionsNextHearingreferencedataGetResultDefinitionNextHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/result-definitions/next-hearing";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-result-definition-next-hearing");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-all-result-definitions")
  public JsonEnvelope getResultDefinitionsreferencedataGetAllResultDefinitions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/result-definitions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    queryParams.add(new QueryParam("shortCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cacheable", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("category", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ids", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-all-result-definitions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query-result-definitions")
  public JsonEnvelope getResultDefinitionsreferencedataQueryResultDefinitions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/result-definitions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    queryParams.add(new QueryParam("shortCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cacheable", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("category", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ids", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query-result-definitions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query-result-definitions-with-category")
  public JsonEnvelope getResultDefinitionsreferencedataQueryResultDefinitionsWithCategory(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/result-definitions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    queryParams.add(new QueryParam("shortCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cacheable", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("category", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ids", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query-result-definitions-with-category");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query-result-definitions-by-ids")
  public JsonEnvelope getResultDefinitionsreferencedataQueryResultDefinitionsByIds(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/result-definitions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    queryParams.add(new QueryParam("shortCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cacheable", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("category", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ids", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query-result-definitions-by-ids");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-direction")
  public JsonEnvelope getDirectionsDirectionIdReferencedataGetDirection(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/directions/{directionId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-direction");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-all-directions")
  public JsonEnvelope getDirectionsreferencedataGetAllDirections(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/directions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-all-directions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-all-fixed-list")
  public JsonEnvelope getFixedListreferencedataGetAllFixedList(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/fixed-list";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-all-fixed-list");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get.hearingtypes")
  public JsonEnvelope getCourtreferencedataGetHearingtypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/court";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get.hearingtypes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.local-justice-areas")
  public JsonEnvelope getLocalJusticeAreasreferencedataQueryLocalJusticeAreas(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/local-justice-areas";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("nationalCourtCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.local-justice-areas");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.verdict-types")
  public JsonEnvelope getVerdictTypesreferenceDataVerdictTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/verdict-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("date", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.verdict-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.verdict-types-jurisdiction")
  public JsonEnvelope getVerdictTypesJurisdictionreferencedataQueryVerdictTypesJurisdiction(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/verdict-types-jurisdiction";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("jurisdiction", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.verdict-types-jurisdiction");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.initiation-types")
  public JsonEnvelope getInitiationTypesreferenceDataInitiationTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/initiation-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("date", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.initiation-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.ethnicities")
  public JsonEnvelope getEthnicitiesreferenceDataEthnicities(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/ethnicities";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("code", false, ParameterType.STRING));
    queryParams.add(new QueryParam("date", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.ethnicities");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-all-result-word-synonyms")
  public JsonEnvelope getResultWordSynonymsreferencedataGetAllResultWordSynonyms(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/result-word-synonyms";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-all-result-word-synonyms");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-all-result-prompt-word-synonyms")
  public JsonEnvelope getResultPromptWordSynonymsreferencedataGetAllResultPromptWordSynonyms(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/result-prompt-word-synonyms";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-all-result-prompt-word-synonyms");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-all-now-metadata")
  public JsonEnvelope getNowsMetadatareferencedataGetAllNowMetadata(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/nows-metadata";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-all-now-metadata");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-nows-metadata")
  public JsonEnvelope getNowsMetadatareferencedataGetNowsMetadata(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/nows-metadata";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-nows-metadata");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-nows-metadata-summary")
  public JsonEnvelope getNowsMetadatareferencedataGetNowsMetadataSummary(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/nows-metadata";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-nows-metadata-summary");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.document-type-access")
  public JsonEnvelope getDocumentTypeAccessIdReferencedataQueryDocumentTypeAccess(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/document-type-access/{id}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.document-type-access");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.prosecutors")
  public JsonEnvelope getProsecutorsreferencedataQueryProsecutors(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutors";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("prosecutorCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cpsFlag", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("emailDomain", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.prosecutors");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.prosecutors-with-nsp")
  public JsonEnvelope getProsecutorsreferencedataQueryProsecutorsWithNsp(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutors";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("prosecutorCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cpsFlag", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("emailDomain", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.prosecutors-with-nsp");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get.prosecutor.by.oucode")
  public JsonEnvelope getProsecutorsreferencedataQueryGetProsecutor(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutors";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("prosecutorCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cpsFlag", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("emailDomain", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get.prosecutor");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get.prosecutor.by.sjpflag")
  public JsonEnvelope getProsecutorsreferencedataQueryGetProsecutorSjp(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutors";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("prosecutorCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cpsFlag", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("emailDomain", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get.prosecutorSjp");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get.prosecutor.by.cpsflag")
  public JsonEnvelope getProsecutorsreferencedataQueryGetProsecutorCps(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutors";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("prosecutorCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cpsFlag", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("emailDomain", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get.prosecutorCps");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get.prosecutor.by.major-creditor-flag")
  public JsonEnvelope getProsecutorsreferencedataQueryGetProsecutorMajorCreditor(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutors";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("prosecutorCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cpsFlag", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("emailDomain", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get.prosecutorMajorCreditor");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get.prosecutor.by.email-domain")
  public JsonEnvelope getProsecutorsreferencedataQueryGetProsecutorEmailDomain(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutors";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("prosecutorCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("cpsFlag", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("emailDomain", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get.prosecutorEmailDomain");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.prosecutor")
  public JsonEnvelope getProsecutorsIdReferencedataQueryProsecutor(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutors/{id}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.prosecutor");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-all-document-type-access")
  public JsonEnvelope getDocumentsTypeAccessDateReferencedataGetAllDocumentTypeAccess(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/documents-type-access/{date}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("exclude", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-all-document-type-access");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.get-all-document-type-access-by-section")
  public JsonEnvelope getDocumentsTypeAccessreferencedataGetAllDocumentTypeAccess(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/documents-type-access";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("section", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sectionCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.get-all-document-type-access");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.document-type-access-by-sectioncode")
  public JsonEnvelope getDocumentsTypeAccessreferencedataQueryDocumentTypeAccessBySectioncode(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/documents-type-access";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("section", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sectionCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.document-type-access-by-sectioncode");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.country-by-postcode")
  public JsonEnvelope getCountryByPostcodereferenceDataCountryByPostcode(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/country-by-postcode";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("postCode", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.country-by-postcode");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.action-plan-reason-categories")
  public JsonEnvelope getActionPlanReasonCategoriesreferencedataActionPlanReasonCategories(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/action-plan-reason-categories";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.action-plan-reason-categories");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.judiciaries")
  public JsonEnvelope getJudiciariesreferenceDataJudiciaries(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/judiciaries";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("judiciaryType", false, ParameterType.STRING));
    queryParams.add(new QueryParam("judiciaryGroup", false, ParameterType.STRING));
    queryParams.add(new QueryParam("judiciaryGroups", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ids", false, ParameterType.STRING));
    queryParams.add(new QueryParam("search", false, ParameterType.STRING));
    queryParams.add(new QueryParam("limit", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("personalCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("judiciaryTypeId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("withSpecialism", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.judiciaries");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.judiciaries.all")
  public JsonEnvelope getJudiciariesreferenceDataJudiciariesAll(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/judiciaries";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("judiciaryType", false, ParameterType.STRING));
    queryParams.add(new QueryParam("judiciaryGroup", false, ParameterType.STRING));
    queryParams.add(new QueryParam("judiciaryGroups", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ids", false, ParameterType.STRING));
    queryParams.add(new QueryParam("search", false, ParameterType.STRING));
    queryParams.add(new QueryParam("limit", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("personalCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("judiciaryTypeId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("withSpecialism", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.judiciaries.all");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.referral-reasons")
  public JsonEnvelope getReferralReasonsreferenceDataReferralReasons(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/referral-reasons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.referral-reasons");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.referral-reasons.v2")
  public JsonEnvelope getReferralReasonsreferenceDataReferralReasonsV2(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/referral-reasons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.referral-reasons.v2");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("reference-data.query.get-referral-reason")
  public JsonEnvelope getReferralReasonsIdReferenceDataQueryGetReferralReason(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/referral-reasons/{id}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.query.get-referral-reason");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.document-discard-reasons")
  public JsonEnvelope getDocumentDiscardReasonsreferencedataQueryDocumentDiscardReasons(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/document-discard-reasons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.document-discard-reasons");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.local-justice-area-court-prosecutor-mapping-courts")
  public JsonEnvelope getLocalJusticeAreaCourtProsecutorMappingCourtsreferencedataQueryLocalJusticeAreaCourtProsecutorMappingCourts(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/local-justice-area-court-prosecutor-mapping/courts";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("postcode", true, ParameterType.STRING));
    queryParams.add(new QueryParam("prosecutingAuthority", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.local-justice-area-court-prosecutor-mapping-courts");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.local-justice-area-national-court-code-and-oucode-mapping")
  public JsonEnvelope getLocalJusticeAreaNationalCourtCodeAndOucodeMappingNationalcourtcodeandoucodereferencedataQueryLocalJusticeAreaNationalCourtCodeAndOucodeMapping(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/local-justice-area-national-court-code-and-oucode-mapping/nationalcourtcodeandoucode";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("id", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.local-justice-area-national-court-code-and-oucode-mapping");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.enforcement-area-search")
  public JsonEnvelope getEnforcementAreaSearchreferencedataQueryEnforcementAreaSearch(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/enforcement-area-search";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("postcode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("organisationId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.enforcement-area-search");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.enforcement-area-search.v2")
  public JsonEnvelope getEnforcementAreaSearchreferencedataQueryEnforcementAreaSearchV2(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/enforcement-area-search";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("postcode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("organisationId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.enforcement-area-search.v2");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.courtrooms")
  public JsonEnvelope getCourtroomsreferencedataOuCourtrooms(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtrooms";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("oucodeL1Code", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ouCourtRoomCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ouCourtRoomName", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtCentreId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.ou-courtrooms");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.ou.courtrooms.ou-courtroom-code")
  public JsonEnvelope getCourtroomsreferencedataOuCourtroomsOuCourtroomCode(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtrooms";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("oucodeL1Code", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ouCourtRoomCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ouCourtRoomName", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtCentreId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.ou.courtrooms.ou-courtroom-code");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.ou.courtrooms.ou-courtroom-name")
  public JsonEnvelope getCourtroomsreferencedataOuCourtroomsOuCourtroomName(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtrooms";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("oucodeL1Code", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ouCourtRoomCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ouCourtRoomName", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtCentreId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.ou.courtrooms.ou-courtroom-name");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.courtrooms-all")
  public JsonEnvelope getCourtroomsreferencedataOuCourtroomsAll(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtrooms";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("oucodeL1Code", false, ParameterType.STRING));
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ouCourtRoomCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ouCourtRoomName", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtCentreId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.ou-courtrooms-all");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.courtroom")
  public JsonEnvelope getCourtroomsIdReferencedataOuCourtroom(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtrooms/{id}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.ou-courtroom");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.application-type-groups")
  public JsonEnvelope getApplicationTypeGroupsreferencedataApplicationTypeGroups(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/application-type-groups";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("groups", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.application-type-groups");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cracked-ineffective-vacated-trial-types")
  public JsonEnvelope getCrackedIneffectiveVacatedTrialTypesreferencedataCrackedIneffectiveVacatedTrialTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cracked-ineffective-vacated-trial-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.cracked-ineffective-vacated-trial-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.application-types")
  public JsonEnvelope getApplicationTypesreferencedataApplicationTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/application-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("categoryCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.application-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.application-types-exclude-first-hearing")
  public JsonEnvelope getApplicationTypesreferencedataApplicationTypesExcludeFirstHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/application-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("categoryCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.application-types-exclude-first-hearing");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.application-type-category")
  public JsonEnvelope getApplicationTypesreferencedataQueryApplicationTypesCategory(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/application-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("categoryCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query-application-types-category");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.application-type")
  public JsonEnvelope getApplicationTypesIdReferencedataApplicationType(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/application-types/{id}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.application-type");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.application-type-categories")
  public JsonEnvelope getApplicationTypeCategoriesreferencedataApplicationTypeCategories(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/application-type-categories";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.application-type-categories");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.application-types-search")
  public JsonEnvelope getApplicationTypesSearchreferencedataApplicationTypesSearch(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/application-types-search";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("q", true, ParameterType.STRING));
    queryParams.add(new QueryParam("limit", false, ParameterType.NUMERIC));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.application-types-search");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.alcohol-level-methods")
  public JsonEnvelope getAlcoholLevelMethodsreferencedataAlcoholLevelMethods(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/alcohol-level-methods";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.alcohol-level-methods");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.observed-ethnicities")
  public JsonEnvelope getObservedEthnicitiesreferencedataObservedEthnicities(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/observed-ethnicities";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.observed-ethnicities");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.police-forces")
  public JsonEnvelope getPoliceForcesreferencedataPoliceForces(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/police-forces";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.police-forces");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.month-names")
  public JsonEnvelope getMonthNamesreferencedataMonthNames(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/month-names";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.month-names");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.bail-statuses")
  public JsonEnvelope getBailStatusesreferencedataBailStatuses(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/bail-statuses";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("bailStatusType", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.bail-statuses");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.custody-statuses")
  public JsonEnvelope getCustodyStatusesreferencedataCustodyStatuses(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/custody-statuses";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.custody-statuses");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.direction-management-types")
  public JsonEnvelope getDirectionManagementTypesreferencedataDirectionManagementTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/direction-management-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.direction-management-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.summons-codes")
  public JsonEnvelope getSummonsCodesreferencedataSummonsCodes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/summons-codes";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.summons-codes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.plea-statuses")
  public JsonEnvelope getPleaStatusesreferencedataPleaStatuses(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/plea-statuses";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.plea-statuses");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.amendment-reasons")
  public JsonEnvelope getAmendmentReasonsreferencedataAmendmentReasons(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/amendment-reasons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.amendment-reasons");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.offender-codes")
  public JsonEnvelope getOffenderCodesreferencedataOffenderCodes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/offender-codes";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.offender-codes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.legal-statuses")
  public JsonEnvelope getLegalStatusesreferencedataLegalStatuses(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/legal-statuses";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.legal-statuses");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.plea-types")
  public JsonEnvelope getPleaTypesreferencedataPleaTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/plea-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.plea-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.vehicle-codes")
  public JsonEnvelope getVehicleCodesreferencedataVehicleCodes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/vehicle-codes";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.vehicle-codes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.offence-date-codes")
  public JsonEnvelope getOffenceDateCodesreferencedataOffenceDateCodes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/offence-date-codes";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.offence-date-codes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.licence-codes")
  public JsonEnvelope getLicenceCodesreferencedataLicenceCodes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/licence-codes";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.licence-codes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.offence-withdraw-request-reasons")
  public JsonEnvelope getOffenceWithdrawRequestReasonsreferencedataOffenceWithdrawRequestReasons(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/offence-withdraw-request-reasons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.offence-withdraw-request-reasons");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cjs-it-system-codes")
  public JsonEnvelope getCjsItSystemCodesreferencedataCjsItSystemCodes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cjs-it-system-codes";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.cjs-it-system-codes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.police-ranks")
  public JsonEnvelope getPoliceRanksreferencedataPoliceRanks(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/police-ranks";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.police-ranks");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cjs-it-system-code")
  public JsonEnvelope getCjsItSystemCodereferencedataQueryCjsItSystemCode(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cjs-it-system-code";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("systemCode", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cjs-it-system-code");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.mode-of-trial-reasons")
  public JsonEnvelope getModeOfTrialReasonsreferencedataModeOfTrialReasons(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/mode-of-trial-reasons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.mode-of-trial-reasons");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.police-opt-courtrooms-mapping")
  public JsonEnvelope getPoliceOptCourtroomMappingsreferencedataQueryPoliceOptCourtroomsMapping(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/police-opt-courtroom-mappings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("ouCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ouCourtRoomCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtRoomId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtRoomUuid", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.police-opt-courtrooms-mapping");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get.police-opt-courtrooms-mapping")
  public JsonEnvelope getPoliceOptCourtroomMappingsreferencedataQueryGetPoliceOptCourtroomsMapping(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/police-opt-courtroom-mappings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("ouCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ouCourtRoomCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtRoomId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtRoomUuid", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get.police-opt-courtrooms-mapping");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get.police-opt-courtroom-ou-courtroom-code")
  public JsonEnvelope getPoliceOptCourtroomMappingsreferencedataQueryGetPoliceOptCourtroomOuCourtroomCode(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/police-opt-courtroom-mappings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("ouCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("ouCourtRoomCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtRoomId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtRoomUuid", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get.police-opt-courtroom-ou-courtroom-code");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get.sentencing-indication")
  public JsonEnvelope getSentencingIndicationreferencedataQueryGetSentencingIndication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/sentencing-indication";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("date", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get.sentencing-indication");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.offence-categories")
  public JsonEnvelope getOffenceCategoriesreferencedataQueryOffenceCategories(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/offence-categories";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.offence-categories");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.pnld-offence-categories")
  public JsonEnvelope getOffenceCategoriesreferencedataQueryPnldOffenceCategories(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/offence-categories";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.pnld-offence-categories");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cjs-offence-categories")
  public JsonEnvelope getOffenceCategoriesreferencedataQueryCjsOffenceCategories(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/offence-categories";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cjs-offence-categories");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.enforcement-actions")
  public JsonEnvelope getEnforcementActionsreferencedataQueryEnforcementActions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/enforcement-actions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.enforcement-actions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.victim-surcharges")
  public JsonEnvelope getVictimSurchargesreferencedataQueryVictimSurcharges(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/victim-surcharges";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("surchargeType", false, ParameterType.STRING));
    queryParams.add(new QueryParam("surchargeLevel", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sentenceLength", false, ParameterType.STRING));
    queryParams.add(new QueryParam("date", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.victim-surcharges");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.prisons")
  public JsonEnvelope getPrisonsreferencedataQueryPrisons(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prisons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.prisons");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.prisons-custody-suites")
  public JsonEnvelope getPrisonsCustodySuitesreferenceDataPrisonsCustodySuites(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prisons-custody-suites";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.prisons-custody-suites");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.organisation.byorgtype")
  public JsonEnvelope getOrganisationreferencedataQueryOrganisationByOrgType(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisation";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orgType", false, ParameterType.STRING));
    queryParams.add(new QueryParam("orgName", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.organisation.byOrgType");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.organisation.byorgname")
  public JsonEnvelope getOrganisationreferencedataQueryOrganisationByOrgName(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisation";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orgType", false, ParameterType.STRING));
    queryParams.add(new QueryParam("orgName", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.organisation.byOrgName");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cp-rota-ou-mappings")
  public JsonEnvelope getCpRotaOuMappingsreferencedataQueryCpRotaOuMappings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cp-rota-ou-mappings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("rotaLocationId", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("rotaOucode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cp-rota-ou-mappings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cp-rota-courtroom-mappings")
  public JsonEnvelope getCpRotaCourtroomMappingsreferencedataQueryCpRotaCourtroomMappings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cp-rota-courtroom-mappings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cp-rota-courtroom-mappings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.rota-business-types")
  public JsonEnvelope getRotaBusinessTypesreferencedataQueryRotaBusinessTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/rota-business-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("typeCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("jurisdiction", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.rota-business-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cp-xhibit-courtroom-mappings")
  public JsonEnvelope getCpXhibitCourtroomMappingsreferencedataQueryCpXhibitCourtroomMappings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cp-xhibit-courtroom-mappings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("courtRoomId", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("ouId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cp-xhibit-courtroom-mappings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cp-xhibit-court-mappings")
  public JsonEnvelope getCpXhibitCourtMappingsreferencedataQueryCpXhibitCourtMappings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cp-xhibit-court-mappings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("ouId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("crestCourtId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cp-xhibit-court-mappings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.courtroom-session-allocations")
  public JsonEnvelope getCourtroomSessionAllocationsreferencedataQueryCourtroomSessionAllocations(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtroom-session-allocations";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("oucode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.courtroom-session-allocations");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cp-xhibit-hearing-event-mappings")
  public JsonEnvelope getCpXhibitHearingEventMappingsreferencedataQueryCpXhibitHearingEventMappings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cp-xhibit-hearing-event-mappings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cp-xhibit-hearing-event-mappings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.youth-offending-teams")
  public JsonEnvelope getYouthOffendingTeamsreferencedataQueryYouthOffendingTeams(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/youth-offending-teams";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.youth-offending-teams");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.parent-bundle-section")
  public JsonEnvelope getParentBundleSectionreferenceDataParentBundleSection(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/parent-bundle-section";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("cpsBundleCode", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.parent-bundle-section");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get-now-subscriptions")
  public JsonEnvelope getNowSubscriptionsreferencedataQueryGetNowSubscriptions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/now-subscriptions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("on", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get-now-subscriptions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.scottish-ni-courts")
  public JsonEnvelope getScottishNiCourtsreferencedataQueryScottishNiCourts(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/scottish-ni-courts";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("courtId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.scottish-ni-courts");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.regional-organisations")
  public JsonEnvelope getRegionalOrganisationsreferencedataQueryRegionalOrganisations(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/regional-organisations";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.regional-organisations");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.regional-organisations-except-region-name-police")
  public JsonEnvelope getRegionalOrganisationsreferencedataQueryRegionalOrganisationsExceptRegionNamePolice(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/regional-organisations";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.regional-organisations-except-region-name-police");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.organisations-youth-offending-teams")
  public JsonEnvelope getOrganisationsYouthOffendingTeamsreferencedataOrganisationsYouthOffendingTeams(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisations-youth-offending-teams";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.organisations-youth-offending-teams");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.youth-courts")
  public JsonEnvelope getYouthCourtsreferencedataQueryYouthCourts(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/youth-courts";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("magsUUID", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.youth-courts");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.youth-courts-by-mag-uuid")
  public JsonEnvelope getYouthCourtsreferencedataQueryYouthCourtsByMagUuid(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/youth-courts";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("magsUUID", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.youth-courts-by-mag-uuid");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cpsorganisation")
  public JsonEnvelope getCpsOrganisationreferencedataQueryCpsorganisation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cps-organisation";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("cpsOrganisation", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cpsorganisation");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.prosecutor.by.ptiurn")
  public JsonEnvelope getProsecutorreferencedataQueryProsecutorByPtiurn(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutor";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("ptiurn", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.prosecutor.by.ptiurn");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.result-action-mapping")
  public JsonEnvelope getResultActionMappingreferencedataQueryResultActionMapping(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/result-action-mapping";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("resultActionCode", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.result-action-mapping");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.darts-courts")
  public JsonEnvelope getDartsCourtsreferencedataQueryDartsCourts(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/darts-courts";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("uuid", true, ParameterType.STRING));
    queryParams.add(new QueryParam("date", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.darts-courts");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cp-darts-courtroom-mapping")
  public JsonEnvelope getCpDartsCourtroomMappingreferencedataQueryCpDartsCourtroomMapping(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cp-darts-courtroom-mapping";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("courtroomUUID", true, ParameterType.STRING));
    queryParams.add(new QueryParam("date", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cp-darts-courtroom-mapping");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cp-darts-hearing-event-mapping")
  public JsonEnvelope getCpDartsHearingEventMappingreferencedataQueryCpDartsHearingEventMapping(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cp-darts-hearing-event-mapping";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cp-darts-hearing-event-mapping");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.active-cp-darts-hearing-event-mapping")
  public JsonEnvelope getCpDartsHearingEventMappingreferencedataQueryActiveCpDartsHearingEventMapping(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cp-darts-hearing-event-mapping";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.active-cp-darts-hearing-event-mapping");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.hearing-event-definition")
  public JsonEnvelope getHearingEventDefinitionreferencedataQueryHearingEventDefinition(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing-event-definition";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.hearing-event-definition");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.hearing-event-definitions")
  public JsonEnvelope getHearingEventDefinitionreferencedataQueryHearingEventDefinitions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing-event-definition";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.hearing-event-definitions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cp-xhibit-mags-court-mapping")
  public JsonEnvelope getCpXhibitMagsCourtMappingreferencedataQueryCpXhibitMagsCourtMapping(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cp-xhibit-mags-court-mapping";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("oucode", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cp-xhibit-mags-court-mapping");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.sibling-ous")
  public JsonEnvelope getSiblingOrganisationUnitsreferencedataQuerySiblingOus(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/sibling-organisation-units";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orgType", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.sibling-ous");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.flush-cache")
  public JsonEnvelope getFlushRedisCachereferencedataFlushCache(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/flush-redis-cache";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.flush-cache");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get-reusable-info-definitions")
  public JsonEnvelope getReusableInfoDefinitionsreferencedataQueryGetReusableInfoDefinitions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/reusable-info-definitions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orderedDate", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get-reusable-info-definitions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.case-complexities")
  public JsonEnvelope getCaseComplexitiesreferencedataQueryCaseComplexity(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case-complexities";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.case-complexity");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.suspect-types")
  public JsonEnvelope getSuspectTypesreferencedataQuerySuspectType(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/suspect-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.suspect-type");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.religions")
  public JsonEnvelope getReligionsreferencedataQueryReligion(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/religions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.religion");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.charge-statuses")
  public JsonEnvelope getChargeStatusesreferencedataQueryChargeStatus(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/charge-statuses";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.charge-status");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cps-case-statuses")
  public JsonEnvelope getCpsCaseStatusesreferencedataQueryCpsCaseStatuses(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cps-case-statuses";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cps-case-statuses");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.exhibit-media-types")
  public JsonEnvelope getExhibitMediaTypesreferencedataQueryExhibitMediaType(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/exhibit-media-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.exhibit-media-type");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.pre-charge-response-reasons")
  public JsonEnvelope getPreChargeResponseReasonsreferencedataQueryPreChargeResponseReason(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/pre-charge-response-reasons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.pre-charge-response-reason");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.file-build-information")
  public JsonEnvelope getFileBuildInformationreferencedataQueryFileBuildInformation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/file-build-information";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.file-build-information");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.particulars-classification-location")
  public JsonEnvelope getParticularsClassificationLocationsreferencedataQueryParticularsClassificationLocation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/particulars-classification-locations";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.particulars-classification-location");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.case-outline-headings")
  public JsonEnvelope getCaseOutlineHeadingsreferencedataQueryCaseOutlineHeadings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case-outline-headings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.case-outline-headings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.classification-information")
  public JsonEnvelope getClassificationInformationreferencedataQueryClassificationInformation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/classification-information";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.classification-information");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.case-analysis-headings")
  public JsonEnvelope getCaseAnalysisHeadingsreferencedataQueryCaseAnalysisHeadings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case-analysis-headings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.case-analysis-headings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cps-document-types")
  public JsonEnvelope getCpsDocumentTypesreferencedataQueryCpsDocumentTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cps-document-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cps-document-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cps-areas")
  public JsonEnvelope getCpsAreasreferencedataQueryCpsArea(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cps-areas";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cps-area");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cps-business-units")
  public JsonEnvelope getCpsBusinessUnitsreferencedataQueryCpsBusinessUnit(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cps-business-units";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("cmsAreaCode", false, ParameterType.NUMERIC));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cps-business-unit");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.witness-care-units")
  public JsonEnvelope getWitnessCareUnitsreferencedataQueryWitnessCareUnit(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/witness-care-units";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.witness-care-unit");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.active-witness-care-units")
  public JsonEnvelope getWitnessCareUnitsreferencedataQueryActiveWitnessCareUnit(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/witness-care-units";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.active-witness-care-unit");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.witness-care-units-with-police-force-code")
  public JsonEnvelope getWitnessCareUnitsreferencedataQueryWitnessCareUnitWithPoliceForceCode(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/witness-care-units";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.witness-care-unit-with-police-force-code");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cps-bu-wcu-mappings")
  public JsonEnvelope getCpsBuWcuMappingsreferencedataQueryCpsBuWcuMapping(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cps-bu-wcu-mappings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("unitCode", true, ParameterType.NUMERIC));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cps-bu-wcu-mapping");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cps-bu-invest-agency-mappings")
  public JsonEnvelope getCpsBuInvestAgencyMappingsreferencedataQueryCpsBuInvestAgencyMappings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cps-bu-invest-agency-mappings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("agencyCode", true, ParameterType.NUMERIC));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cps-bu-invest-agency-mappings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.adjudication-decision-responses")
  public JsonEnvelope getAdjudicationDecisionResponsesreferencedataQueryAdjudicationDecisionResponses(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/adjudication-decision-responses";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.adjudication-decision-responses");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.general-decision-responses")
  public JsonEnvelope getGeneralDecisionResponsesreferencedataQueryGeneralDecisionResponses(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/general-decision-responses";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.general-decision-responses");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cps-linked-reasons")
  public JsonEnvelope getCpsLinkedReasonsreferencedataQueryCpsLinkedReasons(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cps-linked-reasons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("method", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cps-linked-reasons");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.material-types")
  public JsonEnvelope getMaterialTypesreferencedataQueryMaterialTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/material-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.material-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.judiciary-types")
  public JsonEnvelope getJudiciaryTypesreferencedataQueryJudiciaryTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/judiciary-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.judiciary-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.judiciary-specialisms")
  public JsonEnvelope getJudiciarySpecialismsreferencedataQueryJudiciarySpecialisms(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/judiciary-specialisms";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("judiciaryIds", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.judiciary-specialisms");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.police-units")
  public JsonEnvelope getPoliceUnitsreferencedataQueryPoliceUnits(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/police-units";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.police-units");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.validate-supplied-cps-urn")
  public JsonEnvelope getValidateSuppliedCpsUrnreferencedataQueryValidateSuppliedCpsUrn(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/validate-supplied-cps-urn";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("cpsUrn", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.validate-supplied-cps-urn");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.police-forces-and-investigating-agencies")
  public JsonEnvelope getPoliceForcesAndInvestigatingAgenciesreferencedataQueryPoliceForcesAndInvestigatingAgencies(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/police-forces-and-investigating-agencies";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.police-forces-and-investigating-agencies");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.court-sessions")
  public JsonEnvelope getCourtSessionsreferencedataQueryCourtSessions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/court-sessions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.court-sessions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.public-holidays")
  public JsonEnvelope getPublicHolidaysreferencedataQueryPublicHolidays(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/public-holidays";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("division", false, ParameterType.STRING));
    queryParams.add(new QueryParam("dateFrom", false, ParameterType.STRING));
    queryParams.add(new QueryParam("dateTo", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.public-holidays");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.workflow-task-types")
  public JsonEnvelope getWorkflowTaskTypesreferencedataQueryWorkflowTaskTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/workflow-task-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("taskName", false, ParameterType.STRING));
    queryParams.add(new QueryParam("workQueueId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("customType", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.workflow-task-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.refdata-lookup")
  public JsonEnvelope getRefdataLookupreferencedataQueryRefdataLookup(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/refdata-lookup";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("lookupName", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.refdata-lookup");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cluster-information")
  public JsonEnvelope getClusterInformationreferencedataQueryClusterInformation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cluster-information";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cluster-information");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.correspondence-org-types")
  public JsonEnvelope getCorrespondenceOrgTypesreferencedataQueryCorrespondenceOrgTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/correspondence-org-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("caseContext", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.correspondence-org-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.correspondence-delete-archive-reasons")
  public JsonEnvelope getCorrespondenceDeleteArchiveReasonsreferencedataQueryCorrespondenceDeleteArchiveReasons(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/correspondence-delete-archive-reasons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.correspondence-delete-archive-reasons");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.document-templates")
  public JsonEnvelope getDocumentTemplatesreferencedataQueryDocumentTemplates(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/document-templates";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("templateUser", false, ParameterType.STRING));
    queryParams.add(new QueryParam("templateCategory", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.document-templates");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cracked-ineffective-sub-reasons")
  public JsonEnvelope getCrackedIneffectiveSubReasonsreferencedataQueryCrackedIneffectiveSubReasons(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cracked-ineffective-sub-reasons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("primaryReasonCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cracked-ineffective-sub-reasons");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cracked-ineffective-sub-reason")
  public JsonEnvelope getCrackedIneffectiveSubReasonsSubReasonIdReferencedataQueryCrackedIneffectiveSubReason(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cracked-ineffective-sub-reasons/{subReasonId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cracked-ineffective-sub-reason");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.extract-last-run-date")
  public JsonEnvelope getExtractLastRunDatereferencedataQueryExtractLastRunDate(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/extract-last-run-date";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("name", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.extract-last-run-date");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.moj-offences")
  public JsonEnvelope getReferencedataMojOffencesreferencedataQueryMojOffences(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/referencedata-moj-offences";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("cjsOffenceCode", false, ParameterType.STRING));
    queryParams.add(new QueryParam("offenceType", false, ParameterType.STRING));
    queryParams.add(new QueryParam("search", false, ParameterType.STRING));
    queryParams.add(new QueryParam("limit", false, ParameterType.NUMERIC));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.moj-offences");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.moj-offence")
  public JsonEnvelope getReferencedataMojOffencesOffenceIdReferencedataMojOffence(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/referencedata-moj-offences/{offenceId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.moj-offence");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.latest-pet-form")
  public JsonEnvelope getLatestPetFormreferencedataQueryLatestPetForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/latest-pet-form";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.latest-pet-form");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.pet-form")
  public JsonEnvelope getPetFormFormIdReferencedataQueryPetForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/pet-form/{formId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.pet-form");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.hearing-priorities")
  public JsonEnvelope getHearingPrioritiesreferencedataQueryHearingPriorities(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing-priorities";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.hearing-priorities");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.booking-types")
  public JsonEnvelope getBookingTypesreferencedataQueryBookingTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/booking-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.booking-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.person-titles")
  public JsonEnvelope getPersonTitlesreferencedataQueryPersonTitles(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/person-titles";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.person-titles");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.special-requirements")
  public JsonEnvelope getSpecialRequirementsreferencedataQuerySpecialRequirements(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/special-requirements";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.special-requirements");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.hearing-statuses")
  public JsonEnvelope getHearingStatusesreferencedataQueryHearingStatuses(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing-statuses";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.hearing-statuses");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.party-roles")
  public JsonEnvelope getPartyRolesreferencedataQueryPartyRoles(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/party-roles";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.party-roles");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.slot-statuses")
  public JsonEnvelope getSlotStatusesreferencedataQuerySlotStatuses(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/slot-statuses";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.slot-statuses");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.ejection-reasons")
  public JsonEnvelope getEjectionReasonsreferencedataQueryEjectionReasons(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/ejection-reasons";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.ejection-reasons");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get-ejection-reason")
  public JsonEnvelope getEjectionReasonsIdReferencedataQueryGetEjectionReason(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/ejection-reasons/{id}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.get-ejection-reason");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cotr-review-notes")
  public JsonEnvelope getCotrReviewNotesreferencedataQueryCotrReviewNotes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cotr-review-notes";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cotr-review-notes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.cluster-org-units")
  public JsonEnvelope getClusterOrganisationUnitsreferencedataQueryClusterOrgUnits(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cluster-organisation-units";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("clusterId", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.cluster-org-units");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.notepad.parse-result-definition")
  public JsonEnvelope getDefinitionreferencedataNotepadParseResultDefinition(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/definition";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("originalText", true, ParameterType.STRING));
    queryParams.add(new QueryParam("orderedDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("hearingJurisdiction", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.notepad.parse-result-definition");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.notepad.parse-result-prompt")
  public JsonEnvelope getPromptreferencedataNotepadParseResultPrompt(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prompt";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("resultCode", true, ParameterType.STRING));
    queryParams.add(new QueryParam("orderedDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("hearingJurisdiction", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.notepad.parse-result-prompt");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.day-names")
  public JsonEnvelope getDayNamesreferencedataQueryDayNames(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/day-names";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.day-names");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.artefact-meta-data")
  public JsonEnvelope getArtefactMetaDatareferencedataQueryArtefactMetaData(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/artefact-meta-data";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("artefactCode", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.artefact-meta-data");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.major-creditors")
  public JsonEnvelope getMajorCreditorsreferencedataQueryMajorCreditors(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/major-creditors";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("majorCreditorName", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.major-creditors");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.driver-audit-types")
  public JsonEnvelope getDriverAuditTypesreferencedataQueryDriverAuditTypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/driver-audit-types";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.driver-audit-types");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.work-queues")
  public JsonEnvelope getWorkQueuesreferencedataQueryWorkQueues(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/work-queues";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("workQueueId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "referencedata.query.work-queues");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("referencedata.query.get-all-parent-bundle-section")
  public JsonEnvelope getAllParentBundleSectionreferenceDataGetAllParentBundleSection(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/all-parent-bundle-section";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "reference-data.get-all-parent-bundle-section");
    return restClientProcessor.get(def, envelope);
  }
}
