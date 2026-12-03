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
public final class RemoteQueryApi2DefenceQueryApi {
  private static final Logger LOGGER = org.slf4j.LoggerFactory.getLogger(RemoteQueryApi2DefenceQueryApi.class);

  private static final String BASE_URI = "http://localhost:8080/defence-query-api/query/api/rest/defence";

  @Inject
  RestClientProcessor restClientProcessor;

  @Inject
  RestClientHelper restClientHelper;

  @Inject
  Enveloper enveloper;

  @Inject
  TraceLogger traceLogger;

  @Handles("defence.query.defence-client-id")
  public JsonEnvelope getDefenceclientIndividualDefenceQueryDefenceClientId(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defenceclient/individual/";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("firstName", true, ParameterType.STRING));
    queryParams.add(new QueryParam("lastName", true, ParameterType.STRING));
    queryParams.add(new QueryParam("dateOfBirth", false, ParameterType.STRING));
    queryParams.add(new QueryParam("hearingDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("urn", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isCivil", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.defence-client-id");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.defence-client-organisation-id")
  public JsonEnvelope getDefenceclientOrganisationDefenceQueryDefenceClientId(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defenceclient/organisation/";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("organisationName", true, ParameterType.STRING));
    queryParams.add(new QueryParam("hearingDate", true, ParameterType.STRING));
    queryParams.add(new QueryParam("urn", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isCivil", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.defence-client-id");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.case-for-prosecutor-assignment")
  public JsonEnvelope getCaseCaseUrnDefenceQueryCaseForProsecutorAssignment(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case/{caseUrn}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("userId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.case-for-prosecutor-assignment");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("advocate.query.role-in-case")
  public JsonEnvelope getCaseCaseUrnAdvocateQueryRoleInCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case/{caseUrn}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("userId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "advocate.query.role-in-case");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.prosecutioncase-defence-caag")
  public JsonEnvelope getCaseCaseUrnDefenceQueryProsecutioncaseDefenceCaag(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case/{caseUrn}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("userId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.prosecutioncase-defence-caag");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("advocate.query.prosecutioncase-prosecutor-caag")
  public JsonEnvelope getCaseCaseUrnAdvocateQueryProsecutioncaseProsecutorCaag(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case/{caseUrn}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("userId", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "advocate.query.prosecutioncase-prosecutor-caag");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.defence-client-allegations")
  public JsonEnvelope getAllegationsdefenceQueryDefenceClientAllegations(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/allegations";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("defenceClientId", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.defence-client-allegations");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.defence-client-idpc")
  public JsonEnvelope getDefenceclientDefenceClientIdIdpcdefenceQueryDefenceClientIdpc(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defenceclient/{defenceClientId}/idpc";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.defence-client-idpc");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.defence-client-idpc-metadata")
  public JsonEnvelope getDefenceclientsDefenceClientIdIdpcMetadatadefenceQueryDefenceClientIdpcMetadata(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defenceclients/{defenceClientId}/idpc/metadata";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.defence-client-idpc-metadata");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.defendant-idpc-metadata")
  public JsonEnvelope getDefendantsDefendantIdIdpcMetadatadefenceQueryDefendantIdpcMetadata(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defendants/{defendantId}/idpc/metadata";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.defendant-idpc-metadata");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.associated-organisation")
  public JsonEnvelope getDefendantsDefendantIdAssociatedOrganisationdefenceQueryAssociatedOrganisation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defendants/{defendantId}/associatedOrganisation";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.associated-organisation");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.associated-organisations")
  public JsonEnvelope getDefendantsDefendantIdAssociatedOrganisationsdefenceQueryAssociatedOrganisations(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defendants/{defendantId}/associatedOrganisations";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.associated-organisations");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.defence-client-defendantId")
  public JsonEnvelope getDefenceclientDefendantIdDefenceQueryDefenceClientDefendantId(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defenceclient/{defendantId}/";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.defence-client-defendantId");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.grantees-organisation")
  public JsonEnvelope getDefenceclientDefendantClientIdGranteesdefenceQueryGranteesOrganisation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defenceclient/{defendantClientId}/grantees";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.grantees-organisation");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.case-defendants-organisation")
  public JsonEnvelope getCasesCaseIdDefenceQueryCaseDefendantsOrganisation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("withAddress", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.case-defendants-organisation");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("advocate.query.role-in-case-by-caseid")
  public JsonEnvelope getCasesCaseIdAdvocateQueryRoleInCaseByCaseid(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("withAddress", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "advocate.query.role-in-case-by-caseid");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("advocate.query.prosecutioncase-defence")
  public JsonEnvelope getCasesCaseIdAdvocateQueryProsecutioncaseDefence(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("withAddress", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "advocate.query.prosecutioncase-defence");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("advocate.query.prosecutioncase-prosecutor")
  public JsonEnvelope getCasesCaseIdAdvocateQueryProsecutioncaseProsecutor(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("withAddress", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "advocate.query.prosecutioncase-prosecutor");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.defence-access-for-case")
  public JsonEnvelope getCasesCaseIdDefenceuserGranteeUserIdDefenceQueryDefenceAccessForCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}/defenceuser/{granteeUserId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.defence-access-for-case");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.case-cps-assignees")
  public JsonEnvelope getCasesCaseIdCpsAssigneesdefenceQueryCaseCpsAssignees(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}/cps-assignees";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.case-cps-assignees");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.case-organisation-assignees")
  public JsonEnvelope getCasesCaseIdOrganisationsOrganisationIdAssigneesdefenceQueryCaseOrganisationAssignees(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}/organisations/{organisationId}/assignees";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.case-organisation-assignees");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.hearings-timeline")
  public JsonEnvelope getHearingsTimelinedefenceQueryHearingsTimeline(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearings/timeline";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("caseId", true, ParameterType.STRING));
    queryParams.add(new QueryParam("applicationIds", false, ParameterType.STRING));
    queryParams.add(new QueryParam("advocateRole", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.hearings-timeline");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("advocate.query.expired-prosecutor-assignments")
  public JsonEnvelope getAdvocateAccessadvocateQueryExpiredProsecutorAssignments(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/advocate-access";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "advocate.query.expired-prosecutor-assignments");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("advocate.query.expired-prosecutor-organisation-assignments")
  public JsonEnvelope getAdvocateAccessadvocateQueryExpiredProsecutorOrganisationAssignments(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/advocate-access";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "advocate.query.expired-prosecutor-organisation-assignments");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.hearings")
  public JsonEnvelope getHearingsdefenceQueryHearings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("date", true, ParameterType.STRING));
    queryParams.add(new QueryParam("courtCentreId", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.hearings");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.get-associated-defendants")
  public JsonEnvelope getDefenceusersUserIdDefenceQueryGetAssociatedDefendants(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defenceusers/{userId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.get-associated-defendants");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.get-case-by-person-defendant")
  public JsonEnvelope getCasePersonDefendantdefenceQueryGetCaseByPersonDefendant(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case/person-defendant";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("firstName", true, ParameterType.STRING));
    queryParams.add(new QueryParam("lastName", true, ParameterType.STRING));
    queryParams.add(new QueryParam("dateOfBirth", false, ParameterType.STRING));
    queryParams.add(new QueryParam("isCivil", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("isGroupMember", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.get-case-by-person-defendant");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.get-case-by-organisation-defendant")
  public JsonEnvelope getCaseOrganisationDefendantdefenceQueryGetCaseByOrganisationDefendant(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/case/organisation-defendant";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("organisationName", true, ParameterType.STRING));
    queryParams.add(new QueryParam("isCivil", false, ParameterType.BOOLEAN));
    queryParams.add(new QueryParam("isGroupMember", false, ParameterType.BOOLEAN));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.get-case-by-organisation-defendant");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.pleas-and-allocation")
  public JsonEnvelope getPleasallocationCaseIdDefenceQueryPleasAndAllocation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/pleasallocation/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.pleas-and-allocation");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("defence.query.eligible-for-online-plea")
  public JsonEnvelope getOnlinepleaCaseIdDefenceQueryEligibleForOnlinePlea(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/onlineplea/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "defence.query.eligible-for-online-plea");
    return restClientProcessor.get(def, envelope);
  }
}
