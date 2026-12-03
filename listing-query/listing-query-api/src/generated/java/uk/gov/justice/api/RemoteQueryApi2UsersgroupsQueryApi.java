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
public final class RemoteQueryApi2UsersgroupsQueryApi {
  private static final Logger LOGGER = org.slf4j.LoggerFactory.getLogger(RemoteQueryApi2UsersgroupsQueryApi.class);

  private static final String BASE_URI = "http://localhost:8080/usersgroups-service/query/api/rest/usersgroups";

  @Inject
  RestClientProcessor restClientProcessor;

  @Inject
  RestClientHelper restClientHelper;

  @Inject
  Enveloper enveloper;

  @Inject
  TraceLogger traceLogger;

  @Handles("usersgroups.get-user-details")
  public JsonEnvelope getUsersUserIdUsersgroupsUserDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/{userId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.user-details");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-user-status")
  public JsonEnvelope getUsersUserIdUsersgroupsUserStatus(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/{userId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.user-status");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-logged-in-user-details")
  public JsonEnvelope getUsersLoggedInUserusersgroupsLoggedInUserDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/logged-in-user";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.logged-in-user-details");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-logged-in-user-groups")
  public JsonEnvelope getUsersLoggedInUserGroupsusersgroupsGetLoggedInUserGroups(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/logged-in-user/groups";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-logged-in-user-groups");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-logged-in-user-permissions")
  public JsonEnvelope getUsersLoggedInUserPermissionsusersgroupsGetLoggedInUserPermissions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/logged-in-user/permissions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("object", false, ParameterType.STRING));
    queryParams.add(new QueryParam("action", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-logged-in-user-permissions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.is-logged-in-user-has-permission-for-object")
  public JsonEnvelope getUsersLoggedInUserPermissionsusersgroupsIsLoggedInUserHasPermissionForObject(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/logged-in-user/permissions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("object", false, ParameterType.STRING));
    queryParams.add(new QueryParam("action", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.is-logged-in-user-has-permission-for-object");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.is-logged-in-user-has-permission-for-action")
  public JsonEnvelope getUsersLoggedInUserPermissionsusersgroupsIsLoggedInUserHasPermissionForAction(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/logged-in-user/permissions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("object", false, ParameterType.STRING));
    queryParams.add(new QueryParam("action", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.is-logged-in-user-has-permission-for-action");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-organisation-name-for-user")
  public JsonEnvelope getUsersUserIdOrganisationusersgroupsGetOrganisationNameForUser(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/{userId}/organisation";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-organisation-name-for-user");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-organisation-details-for-user")
  public JsonEnvelope getUsersUserIdOrganisationusersgroupsGetOrganisationDetailsForUser(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/{userId}/organisation";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-organisation-details-for-user");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-group-details")
  public JsonEnvelope getGroupsGroupIdUsersgroupsGroupDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/groups/{groupId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.group-details");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-groups-by-user")
  public JsonEnvelope getUsersUserIdGroupsusersgroupsGroups(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/{userId}/groups";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("groupName", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.groups");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-users-by-group")
  public JsonEnvelope getGroupsGroupIdUsersusersgroupsUsers(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/groups/{groupId}/users";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.users");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.search-users")
  public JsonEnvelope getUsersusersgroupsSearchUsers(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("groupName", false, ParameterType.STRING));
    queryParams.add(new QueryParam("email", false, ParameterType.STRING));
    queryParams.add(new QueryParam("emails", false, ParameterType.STRING));
    queryParams.add(new QueryParam("userIds", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.search-users");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.users-for-organisation-of-logged-in-user")
  public JsonEnvelope getOrganisationUsersusersgroupsUsersForOrganisationOfLoggedInUser(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisation/users";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.users-for-organisation-of-logged-in-user");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-organisation-details")
  public JsonEnvelope getOrganisationsOrganisationIdUsersgroupsGetOrganisationDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisations/{organisationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-organisation-details");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-organisation-details-by-laaContractNumber")
  public JsonEnvelope getOrganisationsLaaContractNumberUsersgroupsGetOrganisationDetailsByLaaContractNumber(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisations/{laaContractNumber}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-organisation-details-by-laaContractNumber");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-organisation-names-forids")
  public JsonEnvelope getOrganisationsusersgroupsGetOrganisationNamesForids(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisations";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("ids", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-organisation-names-forids");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-organisations-details-forids")
  public JsonEnvelope getOrganisationsusersgroupsGetOrganisationsDetailsForids(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisations";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("ids", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-organisations-details-forids");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-user-services")
  public JsonEnvelope getGetUserServicesusersgroupsGetUserServices(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/get-user-services";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-user-services");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-relevant-groups-for-organisation")
  public JsonEnvelope getGetRelevantGroupsForOrganisationusersgroupsGetRelevantGroupsForOrganisation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/get-relevant-groups-for-organisation";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-relevant-groups-for-organisation");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-groups-with-organisation")
  public JsonEnvelope getGroupsOrganisationusersgroupsGetGroupsWithOrganisation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/groups/organisation";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-groups-with-organisation");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.roles")
  public JsonEnvelope getRolesusersgroupsRoles(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/roles";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.roles");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-groups-with-roles")
  public JsonEnvelope getOrganisationsOrganisationIdGroupsRolesusersgroupsGetGroupsWithRoles(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisations/{organisationId}/groups/roles";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-groups-with-roles");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-users-for-organisation")
  public JsonEnvelope getOrganisationsOrganisationIdUsersusersgroupsGetUsersForOrganisation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisations/{organisationId}/users";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("email", false, ParameterType.STRING));
    queryParams.add(new QueryParam("searchString", false, ParameterType.STRING));
    queryParams.add(new QueryParam("limit", false, ParameterType.NUMERIC));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-users-for-organisation");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-users-for-organisation-and-role")
  public JsonEnvelope getOrganisationsOrganisationIdRoleRoleIdUsersusersgroupsGetUsersForOrganisationAndRole(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisations/{organisationId}/role/{roleId}/users";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("searchString", false, ParameterType.STRING));
    queryParams.add(new QueryParam("limit", false, ParameterType.NUMERIC));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-users-for-organisation-and-role");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-users-for-organisation-type")
  public JsonEnvelope getOrganisationsUsersusersgroupsGetUsersForOrganisationType(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisations/users";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("type", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-users-for-organisation-type");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-roles-for-organisation")
  public JsonEnvelope getOrganisationsOrganisationIdRolesusersgroupsGetRolesForOrganisation(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisations/{organisationId}/roles";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-roles-for-organisation");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.permissions")
  public JsonEnvelope getPermissionsusersgroupsPermissions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/permissions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("action", false, ParameterType.STRING));
    queryParams.add(new QueryParam("object", false, ParameterType.STRING));
    queryParams.add(new QueryParam("source", false, ParameterType.STRING));
    queryParams.add(new QueryParam("target", false, ParameterType.STRING));
    queryParams.add(new QueryParam("key", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.permissions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.role.based.permissions")
  public JsonEnvelope getPermissionsusersgroupsRoleBasedPermissions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/permissions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("action", false, ParameterType.STRING));
    queryParams.add(new QueryParam("object", false, ParameterType.STRING));
    queryParams.add(new QueryParam("source", false, ParameterType.STRING));
    queryParams.add(new QueryParam("target", false, ParameterType.STRING));
    queryParams.add(new QueryParam("key", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.role.based.permissions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-permissions-by-feature-key")
  public JsonEnvelope getPermissionsusersgroupsGetPermissionsByFeatureKey(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/permissions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("action", false, ParameterType.STRING));
    queryParams.add(new QueryParam("object", false, ParameterType.STRING));
    queryParams.add(new QueryParam("source", false, ParameterType.STRING));
    queryParams.add(new QueryParam("target", false, ParameterType.STRING));
    queryParams.add(new QueryParam("key", false, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-permissions-by-feature-key");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-roles-for-user")
  public JsonEnvelope getUsersUserIdRolesusersgroupsGetRolesForUser(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/{userId}/roles";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-roles-for-user");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-roles-for-logged-in-user")
  public JsonEnvelope getUsersLoggedInUserRolesusersgroupsGetRolesForLoggedInUser(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/logged-in-user/roles";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-roles-for-logged-in-user");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-organisation-roles-for-logged-in-user")
  public JsonEnvelope getUsersLoggedInUserOrganisationRolesusersgroupsGetOrganisationRolesForLoggedInUser(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/users/logged-in-user/organisation/roles";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-organisation-roles-for-logged-in-user");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.organisations")
  public JsonEnvelope getOrganisationlistusersgroupsOrganisations(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/organisationlist";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("name", false, ParameterType.STRING));
    queryParams.add(new QueryParam("type", false, ParameterType.STRING));
    queryParams.add(new QueryParam("limit", false, ParameterType.NUMERIC));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.organisations");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-group-details-byname")
  public JsonEnvelope getGroupsusersgroupsGetGroupDetailsByname(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/groups";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("groupName", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-group-details-byname");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-feature-by-key")
  public JsonEnvelope getFeaturesusersgroupsGetFeatureByKey(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/features";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("key", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-feature-by-key");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-users-by-placement-and-role")
  public JsonEnvelope getGetUsersByPlacementAndRoleusersgroupsGetUsersByPlacementAndRole(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/get-users-by-placement-and-role";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("placement", true, ParameterType.STRING));
    queryParams.add(new QueryParam("role", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-users-by-placement-and-role");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-users-by-role")
  public JsonEnvelope getGetUsersByRoleusersgroupsGetUsersByRole(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/get-users-by-role";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("role", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-users-by-role");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-users-by-role-and-name-part")
  public JsonEnvelope getGetUsersByRoleAndNamePartusersgroupsGetUsersByRoleAndNamePart(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/get-users-by-role-and-name-part";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    queryParams.add(new QueryParam("role", true, ParameterType.STRING));
    queryParams.add(new QueryParam("namePart", true, ParameterType.STRING));
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-users-by-role-and-name-part");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-enabled-features")
  public JsonEnvelope getFeaturesEnabledusersgroupsFeatures(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/features/enabled";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.features");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.flush-cache")
  public JsonEnvelope getFlushRedisCacheusersgroupsFlushCache(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/flush-redis-cache";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.flush-cache");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-banner")
  public JsonEnvelope getBannersusersgroupsGetBanner(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/banners";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-banner");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.restricted-case-permissions")
  public JsonEnvelope getPermissionsTargetIdUsersgroupsRestrictedCasePermissions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/permissions/{targetId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.restricted-case-permissions");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-role-id-details")
  public JsonEnvelope getRolesRoleIdUsersgroupsRoleIdDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/roles/{roleId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.role-id-details");
    return restClientProcessor.get(def, envelope);
  }

  @Handles("usersgroups.get-permission-id-by-feature-id")
  public JsonEnvelope getPermissionFeatureIdUsersgroupsGetPermissionIdByFeatureId(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/permission/{featureId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "usersgroups.get-permission-id-by-feature-id");
    return restClientProcessor.get(def, envelope);
  }
}
