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
@FrameworkComponent("QUERY_API")
public final class RemoteQueryApi2ProgressionQueryApi {
  private static final Logger LOGGER = org.slf4j.LoggerFactory.getLogger(RemoteQueryApi2ProgressionQueryApi.class);

  private static final String BASE_URI = "http://localhost:8080/progression-query-api/query/api/rest/progression";

  @Inject
  RestClientProcessor restClientProcessor;

  @Inject
  RestClientHelper restClientHelper;

  @Inject
  Enveloper enveloper;

  @Inject
  TraceLogger traceLogger;

  @Handles("progression.query.material-metadata")
  public JsonEnvelope getMaterialMaterialIdMetadataprogressionQueryMaterialMetadata(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/material/{materialId}/metadata";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.material-metadata");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.material-content")
  public JsonEnvelope getMaterialMaterialIdContentprogressionQueryMaterialContent(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/material/{materialId}/content";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.material-content");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.material-content-for-defence")
  public JsonEnvelope getMaterialMaterialIdContentprogressionQueryMaterialContentForDefence(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/material/{materialId}/content";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.material-content-for-defence");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.material-content-for-prosecution")
  public JsonEnvelope getMaterialMaterialIdContentprogressionQueryMaterialContentForProsecution(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/material/{materialId}/content";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.material-content-for-prosecution");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.material-content-bulk")
  public JsonEnvelope getMaterialsCasesprogressionQueryMaterialBulk(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/materials/cases";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("materialIds", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.material-bulk");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.court-extract")
  public JsonEnvelope getProsecutioncasesCaseIdDefendantsDefendantIdExtractTemplateProgressionQueryCourtExtract(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/defendants/{defendantId}/extract/{template}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("hearingIds", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.court-extract");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.record-sheet")
  public JsonEnvelope getProsecutioncasesCaseIdDefendantsDefendantIdRecordSheetprogressionQueryRecordSheet(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/defendants/{defendantId}/record-sheet";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("hearingIds", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.record-sheet");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.record-sheet-for-application")
  public JsonEnvelope getProsecutioncasesCaseIdRecordSheetForApplicationprogressionQueryRecordSheetForApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/record-sheet-for-application";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("offenceIds", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.record-sheet-for-application");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.case")
  public JsonEnvelope getProsecutioncasesCaseIdProgressionQueryCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orderDate", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isAllRelatedCases", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.case");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.prosecutioncase")
  public JsonEnvelope getProsecutioncasesCaseIdProgressionQueryProsecutioncase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orderDate", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isAllRelatedCases", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.prosecutioncase");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.prosecutioncase-v2")
  public JsonEnvelope getProsecutioncasesCaseIdProgressionQueryProsecutioncaseV2(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orderDate", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isAllRelatedCases", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.prosecutioncase-v2");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.prosecutioncase.caag")
  public JsonEnvelope getProsecutioncasesCaseIdProgressionQueryProsecutioncaseCaag(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orderDate", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isAllRelatedCases", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.prosecutioncase.caag");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.casehearings")
  public JsonEnvelope getProsecutioncasesCaseIdProgressionQueryCasehearings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orderDate", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isAllRelatedCases", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.casehearings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.case.hearingtypes")
  public JsonEnvelope getProsecutioncasesCaseIdProgressionQueryCaseHearingtypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orderDate", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isAllRelatedCases", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.case.hearingtypes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.case.allhearingtypes")
  public JsonEnvelope getProsecutioncasesCaseIdProgressionQueryCaseAllhearingtypes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orderDate", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isAllRelatedCases", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.case.allhearingtypes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.case.allhearings")
  public JsonEnvelope getProsecutioncasesCaseIdProgressionQueryCaseAllhearings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orderDate", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isAllRelatedCases", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.case.allhearings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.prosecutioncase-details")
  public JsonEnvelope getProsecutioncasesCaseIdProgressionQueryProsecutioncaseDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orderDate", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isAllRelatedCases", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.prosecutioncase-details");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.related-references")
  public JsonEnvelope getProsecutioncasesCaseIdProgressionQueryRelatedReferences(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("orderDate", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isAllRelatedCases", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.related-references");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.case-defendant-hearings")
  public JsonEnvelope getProsecutioncasesCaseIdDefendantsDefendantIdProgressionQueryCaseDefendantHearings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/defendants/{defendantId}/";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.case-defendant-hearings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.case-hearings-for-court-extract")
  public JsonEnvelope getProsecutioncasesCaseIdDefendantsDefendantIdProgressionQueryCaseHearingsForCourtExtract(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/defendants/{defendantId}/";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.case-hearings-for-court-extract");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.group-member-cases")
  public JsonEnvelope getProsecutioncasesGroupGroupIdProgressionQueryGroupMemberCases(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/group/{groupId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.group-member-cases");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.mastercase-details")
  public JsonEnvelope getProsecutioncasesGroupGroupIdProgressionQueryMastercaseDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/group/{groupId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.mastercase-details");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.defendant-request")
  public JsonEnvelope getDefendantRequestsDefendantIdProgressionQueryDefendantRequest(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defendant-requests/{defendantId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.defendant-request");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.courtdocument")
  public JsonEnvelope getCourtdocumentsCourtDocumentIdProgressionQueryCourtdocument(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocuments/{courtDocumentId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.courtdocument");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.courtdocuments")
  public JsonEnvelope getCourtdocumentsearchprogressionQueryCourtdocuments(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocumentsearch";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("caseId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("defendantId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("applicationId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("hearingId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("documentName", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sectionId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sortField", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sortOrder", false, ParameterType.STRING));
    queryParams.add(new QueryParam("page", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("pageSize", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("prosecutingCase", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.courtdocuments");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.courtdocuments-all")
  public JsonEnvelope getCourtdocumentsearchprogressionQueryCourtdocumentsAll(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocumentsearch";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("caseId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("defendantId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("applicationId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("hearingId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("documentName", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sectionId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sortField", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sortOrder", false, ParameterType.STRING));
    queryParams.add(new QueryParam("page", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("pageSize", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("prosecutingCase", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.courtdocuments-all");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.courtdocuments.for.defence")
  public JsonEnvelope getCourtdocumentsearchprogressionQueryCourtdocumentsForDefence(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocumentsearch";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("caseId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("defendantId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("applicationId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("hearingId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("documentName", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sectionId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sortField", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sortOrder", false, ParameterType.STRING));
    queryParams.add(new QueryParam("page", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("pageSize", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("prosecutingCase", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.courtdocuments.for.defence");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.courtdocuments.for.prosecution")
  public JsonEnvelope getCourtdocumentsearchprogressionQueryCourtdocumentsForProsecution(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocumentsearch";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("caseId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("defendantId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("applicationId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("hearingId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("documentName", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sectionId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sortField", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sortOrder", false, ParameterType.STRING));
    queryParams.add(new QueryParam("page", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("pageSize", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("prosecutingCase", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.courtdocuments.for.prosecution");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.courtdocuments.with.pagination")
  public JsonEnvelope getCourtdocumentsearchprogressionQueryCourtdocumentsWithPagination(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocumentsearch";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("caseId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("defendantId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("applicationId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("hearingId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("documentName", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sectionId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sortField", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sortOrder", false, ParameterType.STRING));
    queryParams.add(new QueryParam("page", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("pageSize", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("prosecutingCase", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.courtdocuments.with.pagination");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.search-cases")
  public JsonEnvelope getSearchprogressionQuerySearchCases(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/search";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("q", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseIds", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseUrn", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.search-cases");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.search-cases-by-caseurn")
  public JsonEnvelope getSearchprogressionQuerySearchCasesByCaseurn(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/search";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("q", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseIds", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseUrn", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.search-cases-by-caseurn");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.case-exist-by-caseurn")
  public JsonEnvelope getSearchprogressionQueryCaseExistsByCaseurn(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/search";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("q", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseIds", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseUrn", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.case-exists-by-caseurn");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.cases-search-by-material-id")
  public JsonEnvelope getSearchprogressionQueryCasesSearchByMaterialId(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/search";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("q", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseIds", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseUrn", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.cases-search-by-material-id");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.usergroups-by-material-id")
  public JsonEnvelope getSearchprogressionQueryUsergroupsByMaterialId(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/search";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("q", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseIds", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseUrn", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.usergroups-by-material-id");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.prosecutionauthorityid-by-case-id")
  public JsonEnvelope getSearchprogressionQuerySearchProsecutionAuthorityId(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/search";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("q", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseIds", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseUrn", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.search-prosecution-authority-id");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.prosecutorid-prosecutionauthorityid-by-case-id")
  public JsonEnvelope getSearchprogressionQuerySearchProsecutoridProsecutionauthorityid(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/search";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("q", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseIds", false, ParameterType.STRING));
    queryParams.add(new QueryParam("caseUrn", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.search-prosecutorid-prosecutionauthorityid");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.material-nows-content")
  public JsonEnvelope getMaterialNowsMaterialIdContentprogressionQueryMaterialNowsContent(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/material/nows/{materialId}/content";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.material-nows-content");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.application-laa")
  public JsonEnvelope getApplicationsApplicationIdProgressionQueryApplicationLaa(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.application-laa");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.application")
  public JsonEnvelope getApplicationsApplicationIdProgressionQueryApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.application");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.application-only")
  public JsonEnvelope getApplicationsApplicationIdProgressionQueryApplicationOnly(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.application-only");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.application.summary")
  public JsonEnvelope getApplicationsApplicationIdProgressionQueryApplicationSummary(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.application.summary");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.application.aaag")
  public JsonEnvelope getApplicationsApplicationIdProgressionQueryApplicationAaag(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.application.aaag");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.application.aaag-for-defence")
  public JsonEnvelope getApplicationsApplicationIdProgressionQueryApplicationAaagForDefence(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.application.aaag-for-defence");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.applicationhearings")
  public JsonEnvelope getApplicationsApplicationIdProgressionQueryApplicationhearings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.applicationhearings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.case.status-for-application")
  public JsonEnvelope getApplicationsApplicationIdCaseCaseIdProgressionQueryCaseStatusForApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}/case/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.case.status-for-application");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.active-applications-on-case")
  public JsonEnvelope getApplicationsProsecutionCaseIdProgressionQueryActiveApplicationsOnCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{prosecutionCaseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.active-applications-on-case");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.court-extract-application")
  public JsonEnvelope getApplicationsApplicationIdExtractprogressionQueryCourtExtractApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}/extract";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("hearingIds", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.court-extract-application");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.linked-application-hearings-for-court-extract")
  public JsonEnvelope getApplicationsApplicationIdDefendantsDefendantIdProgressionQueryLinkedApplicationHearingsForCourtExtract(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}/defendants/{defendantId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.linked-application-hearings-for-court-extract");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.linked-application-extract")
  public JsonEnvelope getApplicationsApplicationIdDefendantsDefendantIdExtractprogressionQueryLinkedApplicationExtract(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}/defendants/{defendantId}/extract";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("hearingIds", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.linked-application-extract");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.application-status")
  public JsonEnvelope getApplicationsApplicationStatusprogressionQueryApplicationStatus(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/application-status";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("applicationIds", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.application-status");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.application.notification-status")
  public JsonEnvelope getApplicationsApplicationIdNotificationStatusprogressionQueryApplicationNotificationStatus(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}/notification-status";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.application.notification-status");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.application.shared-court-documents-links")
  public JsonEnvelope getApplicationsApplicationIdHearingsHearingIdProgressionQueryApplicationSharedCourtDocumentsLinks(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}/hearings/{hearingId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.application.shared-court-documents-links");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.application-hearing-case-details")
  public JsonEnvelope getApplicationsApplicationIdHearingsHearingIdProgressionQueryApplicationHearingCaseDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}/hearings/{hearingId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.application-hearing-case-details");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.hearing")
  public JsonEnvelope getHearingSearchHearingIdProgressionQueryHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearingSearch/{hearingId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.hearing");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.prosecution.notification-status")
  public JsonEnvelope getProsecutioncasesCaseIdNotificationStatusprogressionQueryProsecutionNotificationStatus(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/notification-status";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.prosecution.notification-status");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.eject-case")
  public JsonEnvelope getProsecutioncasesCaseIdDefendantsDefendantIdEjectcaseProgressionQueryEjectCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/defendants/{defendantId}/ejectcase/";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.eject-case");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.case-notes")
  public JsonEnvelope getCasesCaseIdNotesprogressionQueryCaseNotes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}/notes";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.case-notes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.application-notes")
  public JsonEnvelope getApplicationsApplicationIdNotesprogressionQueryApplicationNotes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}/notes";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.application-notes");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.defendants-by-laacontractnumber")
  public JsonEnvelope getDefendantsLaaContractNumberProgressionQueryDefendantsByLaacontractnumber(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defendants/{laaContractNumber}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.defendants-by-laacontractnumber");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.case-lsm-info")
  public JsonEnvelope getProsecutioncasesCaseIdLsmInfoprogressionQueryCaseLsmInfo(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/lsm-info";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.case-lsm-info");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.now-document-requests-by-request-id")
  public JsonEnvelope getNowsRequestRequestIdProgressionQueryNowDocumentRequestsByRequestId(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/nows/request/{requestId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.now-document-requests-by-request-id");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.now-document-request-by-hearing")
  public JsonEnvelope getNowsHearingHearingIdProgressionQueryNowDocumentRequestByHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/nows/hearing/{hearingId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.now-document-request-by-hearing");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.court-register-document-request")
  public JsonEnvelope getCourtRegisterRequestRequestStatusProgressionQueryCourtRegisterDocumentRequest(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/court-register/request/{requestStatus}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.court-register-document-request");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.court-register-document-by-material")
  public JsonEnvelope getCourtRegisterMaterialMaterialIdProgressionQueryCourtRegisterDocumentByMaterial(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/court-register/material/{materialId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.court-register-document-by-material");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.court-register-document-by-request-date")
  public JsonEnvelope getCourtRegisterRequestByDateprogressionQueryCourtRegisterDocumentByRequestDate(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/court-register/requestByDate";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("registerDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("courtHouse", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.court-register-document-by-request-date");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.prison-court-register-document-by-court-centre")
  public JsonEnvelope getPrisonCourtRegisterRequestCourtCentreIdProgressionQueryPrisonCourtRegisterDocumentByCourtCentre(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prison-court-register/request/{courtCentreId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.prison-court-register-document-by-court-centre");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.court-proceedings-for-application")
  public JsonEnvelope getCourtProceedingsApplicationApplicationIdProgressionQueryCourtProceedingsForApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/court-proceedings/application/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.court-proceedings-for-application");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.pets-for-case")
  public JsonEnvelope getProsecutioncasesCaseIdPetprogressionQueryPetsForCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/pet";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.pets-for-case");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.pet")
  public JsonEnvelope getPetPetIdProgressionQueryPet(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/pet/{petId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.pet");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.pet-change-history")
  public JsonEnvelope getPetPetIdHistoryprogressionQueryPetChangeHistory(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/pet/{petId}/history";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.pet-change-history");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.pet-for-defendant")
  public JsonEnvelope getProsecutioncasesCaseIdDefendantDefendantIdPetprogressionQueryPetForDefendant(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/defendant/{defendantId}/pet";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.pet-for-defendant");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.forms-for-case")
  public JsonEnvelope getProsecutioncasesCaseIdFormprogressionQueryFormsForCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/form";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("formType", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.forms-for-case");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.form")
  public JsonEnvelope getProsecutioncasesCaseIdFormCourtFormIdProgressionQueryForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/form/{courtFormId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.form");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.form-change-history")
  public JsonEnvelope getProsecutioncasesCaseIdFormCourtFormIdHistoryprogressionQueryFormChangeHistory(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/form/{courtFormId}/history";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.form-change-history");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.cotr-trial-hearings")
  public JsonEnvelope getProsecutioncasesProsecutionCaseIdCotrTrialHearingsprogressionQueryCotrTrialHearings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/cotr-trial-hearings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.cotr-trial-hearings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.cotr-details")
  public JsonEnvelope getProsecutioncasesProsecutionCaseIdCotrDetailsprogressionQueryCotrDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/cotr-details";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.cotr-details");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.cotr-form")
  public JsonEnvelope getProsecutioncasesProsecutionCaseIdCotrCotrIdProgressionQueryCotrForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/cotr/{cotrId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.cotr-form");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.search-trial-readiness")
  public JsonEnvelope getSearchTrialReadinessprogressionQuerySearchTrialReadiness(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/search-trial-readiness";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("courtCentreId", true, ParameterType.STRING));
    queryParams.add(new QueryParam("startDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("endDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("remandStatus", false, ParameterType.STRING));
    queryParams.add(new QueryParam("trailWithOverdueDirection", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.search-trial-readiness");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.trial-readiness-details")
  public JsonEnvelope getTrialReadinessHearingsHearingIdProgressionQueryTrialReadinessDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/trial-readiness-hearings/{hearingId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.trial-readiness-details");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.public-list-opa-notices")
  public JsonEnvelope getOpaNoticeprogressionQueryPublicListOpaNotices(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/opa-notice";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.public-list-opa-notices");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.press-list-opa-notices")
  public JsonEnvelope getOpaNoticeprogressionQueryPressListOpaNotices(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/opa-notice";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.press-list-opa-notices");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.result-list-opa-notices")
  public JsonEnvelope getOpaNoticeprogressionQueryResultListOpaNotices(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/opa-notice";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.result-list-opa-notices");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.caseprogressiondetail")
  public JsonEnvelope getCasesCaseIdProgressionQueryCaseprogressiondetail(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.caseprogressiondetail");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.partial-match-defendants")
  public JsonEnvelope getPartialMatchDefendantsprogressionQueryPartialMatchDefendant(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/partial-match-defendants";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("sortField", false, ParameterType.STRING));
    queryParams.add(new QueryParam("sortOrder", false, ParameterType.STRING));
    queryParams.add(new QueryParam("page", false, ParameterType.NUMERIC));
    queryParams.add(new QueryParam("pageSize", false, ParameterType.NUMERIC));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.partial-match-defendant");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.search.court.list")
  public JsonEnvelope getCourtlistprogressionSearchCourtList(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtlist";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("courtCentreId", true, ParameterType.STRING));
    queryParams.add(new QueryParam("courtRoomId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("listId", true, ParameterType.STRING));
    queryParams.add(new QueryParam("startDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("endDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("restricted", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.search.court.list");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.search.court.list.data")
  public JsonEnvelope getCourtlistdataprogressionSearchCourtListData(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtlistdata";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("courtCentreId", true, ParameterType.STRING));
    queryParams.add(new QueryParam("courtRoomId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("listId", true, ParameterType.STRING));
    queryParams.add(new QueryParam("startDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("endDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("restricted", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("includeApplications", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.search.court.list.data");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.search.prison.court.list.data")
  public JsonEnvelope getCourtlistdataprogressionSearchPrisonCourtListData(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtlistdata";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("courtCentreId", true, ParameterType.STRING));
    queryParams.add(new QueryParam("courtRoomId", false, ParameterType.STRING));
    queryParams.add(new QueryParam("listId", true, ParameterType.STRING));
    queryParams.add(new QueryParam("startDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("endDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("restricted", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("includeApplications", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.search.prison.court.list.data");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.cotr.details.prosecutioncase")
  public JsonEnvelope getProsecutioncasesProsecutionCaseIdCotrDetailsProsecutioncaseprogressionQueryCotrDetailsProsecutioncase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/cotr-details-prosecutioncase";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.cotr.details.prosecutioncase");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.form-directions")
  public JsonEnvelope getDirectionsCaseIdCourtformFormIdProgressionQueryFormDirections(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/directions/{caseId}/courtform/{formId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("categories", false, ParameterType.STRING));
    queryParams.add(new QueryParam("formType", true, ParameterType.STRING));
    queryParams.add(new QueryParam("defendantIds", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.form-directions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.judicial-child-results")
  public JsonEnvelope getHearingsHearingIdChildResultsprogressionQueryJudicialChildResults(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearings/{hearingId}/childResults";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("masterDefendantId", true, ParameterType.STRING));
    queryParams.add(new QueryParam("judicialResultTypeId", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.judicial-child-results");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.judicial-child-results-v2")
  public JsonEnvelope getHearingsHearingIdV2ChildResultsprogressionQueryJudicialChildResultsV2(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearings/{hearingId}/v2/childResults";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("masterDefendantId", true, ParameterType.STRING));
    queryParams.add(new QueryParam("judicialResultTypeId", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.judicial-child-results-v2");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.civil-fee-details")
  public JsonEnvelope getCivilfeesprogressionQueryCivilFeeDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/civilfees";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("feeIds", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.civil-fee-details");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("progression.query.search-inactive-migrated-cases")
  public JsonEnvelope getSearchInactiveMigratedcasesprogressionQuerySearchInactiveMigratedCases(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/search-inactive-migratedcases";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("caseIds", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.query.search-inactive-migrated-cases");
    return restClientProcessor.get(def, envelope);
  }
}
