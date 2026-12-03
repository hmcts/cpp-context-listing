package uk.gov.moj.cpp.listing.api;

import static uk.gov.moj.cpp.listing.api.RestAdapter.optional;
import static uk.gov.moj.cpp.listing.api.RestAdapter.required;
import static uk.gov.justice.services.adapter.rest.parameter.ParameterType.BOOLEAN;
import static uk.gov.justice.services.adapter.rest.parameter.ParameterType.NUMERIC;
import static uk.gov.justice.services.adapter.rest.parameter.ParameterType.STRING;
import static uk.gov.justice.services.core.annotation.Component.QUERY_API;

import uk.gov.justice.api.mapper.DefaultQueryApiCacheRefdataCourtroomsRefreshResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiCasesByOrganisationDefendantAndHearingDateResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiCasesByPersonDefendantAndHearingDateResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiCourtListPublishStatusCourtCentreIdResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiCourtlistpayloadResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiDailylistpayloadResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiHearingsAllocatedAndUnallocatedResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiHearingsAnyAllocationResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiHearingsAvailableSearchResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiHearingsCotrSearchResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiHearingsIdResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiHearingsRangeSearchResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiHearingsResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultQueryApiHearingsUnscheduledResourceActionMapper;
import uk.gov.justice.api.resource.DefaultQueryApiCourtScheduleDraftStatusResource;
import uk.gov.justice.api.resource.DefaultQueryApiCourtlistResource;
import uk.gov.justice.api.resource.DefaultQueryApiHearingSlotsResource;
import uk.gov.justice.api.resource.DefaultQueryApiHearingsDownloadHearingCsvReportResource;
import uk.gov.justice.api.resource.DefaultQueryApiSessionAvailabilityValidationResource;
import uk.gov.moj.cpp.listing.openapi.api.QueryCacheRefdataCourtroomsOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.QueryCasesOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.QueryCourtListPublishStatusOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.QueryCourtScheduleDraftStatusOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.QueryCourtlistOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.QueryCourtlistpayloadOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.QueryDailylistpayloadOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.QueryHearingSlotsOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.QueryHearingsOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.QuerySessionAvailabilityValidationOpenApi;

import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The query API's generated JAX-RS resources (listing-query-api RAML), one method each: the parameters,
 * their types, required/optional, the action mapper and the response strategy are exactly those of the
 * generated {@code DefaultQueryApi*Resource} method named in each comment (legacy build of team/ras).
 * Paths come from the OpenAPI interfaces (contract lock, PR 1) under the legacy {@code /listing-service}
 * context root.
 *
 * <p>Five paths had <b>hand-written</b> JAX-RS resources on WildFly ({@code /courtlist} PDF,
 * {@code /hearingSlots}, {@code /sessionAvailabilityValidation}, {@code /courtScheduleDraftStatus},
 * {@code /hearings/download-hearing-csv-report}); those classes are unchanged and called as they are, with the
 * arguments JAX-RS gave them ({@code @QueryParam}s, {@code @HeaderParam(CJSCPPUID)}, the body as a JSON-P
 * object).
 */
// one transaction per request, as WildFly's container transaction around the resource method; read-only: a query
// view mutates the entities it loads (per-row flattening of properties), which Hibernate 7 would otherwise write back
@RestController
@RequestMapping
@Transactional(readOnly = true)
public class QueryApiController implements QueryHearingsOpenApi, QueryCasesOpenApi, QueryCacheRefdataCourtroomsOpenApi,
        QueryCourtlistpayloadOpenApi, QueryDailylistpayloadOpenApi, QueryCourtListPublishStatusOpenApi,
        QueryCourtlistOpenApi, QueryHearingSlotsOpenApi, QuerySessionAvailabilityValidationOpenApi,
        QueryCourtScheduleDraftStatusOpenApi {

    private static final String CJSCPPUID = "CJSCPPUID";

    private final RestAdapter rest;
    private final ObjectProvider<DefaultQueryApiHearingsResourceActionMapper> hearings;
    private final ObjectProvider<DefaultQueryApiHearingsAllocatedAndUnallocatedResourceActionMapper> allocatedAndUnallocated;
    private final ObjectProvider<DefaultQueryApiHearingsAnyAllocationResourceActionMapper> anyAllocation;
    private final ObjectProvider<DefaultQueryApiHearingsAvailableSearchResourceActionMapper> availableSearch;
    private final ObjectProvider<DefaultQueryApiHearingsCotrSearchResourceActionMapper> cotrSearch;
    private final ObjectProvider<DefaultQueryApiHearingsIdResourceActionMapper> hearingById;
    private final ObjectProvider<DefaultQueryApiHearingsRangeSearchResourceActionMapper> rangeSearch;
    private final ObjectProvider<DefaultQueryApiHearingsUnscheduledResourceActionMapper> unscheduled;
    private final ObjectProvider<DefaultQueryApiCasesByOrganisationDefendantAndHearingDateResourceActionMapper> casesByOrganisation;
    private final ObjectProvider<DefaultQueryApiCasesByPersonDefendantAndHearingDateResourceActionMapper> casesByPerson;
    private final ObjectProvider<DefaultQueryApiCacheRefdataCourtroomsRefreshResourceActionMapper> courtroomsRefresh;
    private final ObjectProvider<DefaultQueryApiCourtlistpayloadResourceActionMapper> courtlistPayload;
    private final ObjectProvider<DefaultQueryApiDailylistpayloadResourceActionMapper> dailylistPayload;
    private final ObjectProvider<DefaultQueryApiCourtListPublishStatusCourtCentreIdResourceActionMapper> publishStatus;
    private final ObjectProvider<DefaultQueryApiCourtlistResource> courtlistResource;
    private final ObjectProvider<DefaultQueryApiHearingSlotsResource> hearingSlotsResource;
    private final ObjectProvider<DefaultQueryApiSessionAvailabilityValidationResource> sessionAvailabilityResource;
    private final ObjectProvider<DefaultQueryApiCourtScheduleDraftStatusResource> draftStatusResource;
    private final ObjectProvider<DefaultQueryApiHearingsDownloadHearingCsvReportResource> csvReportResource;

    @SuppressWarnings("java:S107")
    public QueryApiController(final RestAdapter rest,
                              final ObjectProvider<DefaultQueryApiHearingsResourceActionMapper> hearings,
                              final ObjectProvider<DefaultQueryApiHearingsAllocatedAndUnallocatedResourceActionMapper> allocatedAndUnallocated,
                              final ObjectProvider<DefaultQueryApiHearingsAnyAllocationResourceActionMapper> anyAllocation,
                              final ObjectProvider<DefaultQueryApiHearingsAvailableSearchResourceActionMapper> availableSearch,
                              final ObjectProvider<DefaultQueryApiHearingsCotrSearchResourceActionMapper> cotrSearch,
                              final ObjectProvider<DefaultQueryApiHearingsIdResourceActionMapper> hearingById,
                              final ObjectProvider<DefaultQueryApiHearingsRangeSearchResourceActionMapper> rangeSearch,
                              final ObjectProvider<DefaultQueryApiHearingsUnscheduledResourceActionMapper> unscheduled,
                              final ObjectProvider<DefaultQueryApiCasesByOrganisationDefendantAndHearingDateResourceActionMapper> casesByOrganisation,
                              final ObjectProvider<DefaultQueryApiCasesByPersonDefendantAndHearingDateResourceActionMapper> casesByPerson,
                              final ObjectProvider<DefaultQueryApiCacheRefdataCourtroomsRefreshResourceActionMapper> courtroomsRefresh,
                              final ObjectProvider<DefaultQueryApiCourtlistpayloadResourceActionMapper> courtlistPayload,
                              final ObjectProvider<DefaultQueryApiDailylistpayloadResourceActionMapper> dailylistPayload,
                              final ObjectProvider<DefaultQueryApiCourtListPublishStatusCourtCentreIdResourceActionMapper> publishStatus,
                              final ObjectProvider<DefaultQueryApiCourtlistResource> courtlistResource,
                              final ObjectProvider<DefaultQueryApiHearingSlotsResource> hearingSlotsResource,
                              final ObjectProvider<DefaultQueryApiSessionAvailabilityValidationResource> sessionAvailabilityResource,
                              final ObjectProvider<DefaultQueryApiCourtScheduleDraftStatusResource> draftStatusResource,
                              final ObjectProvider<DefaultQueryApiHearingsDownloadHearingCsvReportResource> csvReportResource) {
        this.rest = rest;
        this.hearings = hearings;
        this.allocatedAndUnallocated = allocatedAndUnallocated;
        this.anyAllocation = anyAllocation;
        this.availableSearch = availableSearch;
        this.cotrSearch = cotrSearch;
        this.hearingById = hearingById;
        this.rangeSearch = rangeSearch;
        this.unscheduled = unscheduled;
        this.casesByOrganisation = casesByOrganisation;
        this.casesByPerson = casesByPerson;
        this.courtroomsRefresh = courtroomsRefresh;
        this.courtlistPayload = courtlistPayload;
        this.dailylistPayload = dailylistPayload;
        this.publishStatus = publishStatus;
        this.courtlistResource = courtlistResource;
        this.hearingSlotsResource = hearingSlotsResource;
        this.sessionAvailabilityResource = sessionAvailabilityResource;
        this.draftStatusResource = draftStatusResource;
        this.csvReportResource = csvReportResource;
    }

    /** DefaultQueryApiHearingsResource.getHearings */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryHearings(final Boolean allocated, final String searchDate, final String courtCentreId,
                                                                final String courtRoomId, final String authorityId, final String hearingTypeId,
                                                                final String jurisdictionType, final String startTime, final String endTime) {
        return rest.query(QUERY_API, hearings.getObject(), "getHearings",
                required("allocated", allocated, BOOLEAN),
                optional("courtCentreId", courtCentreId, STRING),
                optional("courtRoomId", courtRoomId, STRING),
                optional("authorityId", authorityId, STRING),
                optional("hearingTypeId", hearingTypeId, STRING),
                optional("jurisdictionType", jurisdictionType, STRING),
                required("searchDate", searchDate, STRING),
                optional("startTime", startTime, STRING),
                optional("endTime", endTime, STRING));
    }

    /** DefaultQueryApiHearingsAllocatedAndUnallocatedResource.getHearingsAllocatedAndUnallocated */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryHearingsAllocatedAndUnallocated(final String caseId, final String applicationId) {
        return rest.query(QUERY_API, allocatedAndUnallocated.getObject(), "getHearingsAllocatedAndUnallocated",
                optional("caseId", caseId, STRING),
                optional("applicationId", applicationId, STRING));
    }

    /** DefaultQueryApiHearingsAnyAllocationResource.getHearingsAnyAllocation */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryHearingsAnyAllocation(final String caseUrn, final String startDate) {
        return rest.query(QUERY_API, anyAllocation.getObject(), "getHearingsAnyAllocation",
                required("caseUrn", caseUrn, STRING),
                required("startDate", startDate, STRING));
    }

    /** DefaultQueryApiHearingsAvailableSearchResource.getHearingsAvailableSearch */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryHearingsAvailableSearch(final String hearingId, final String caseUrn, final String searchCriteria,
                                                                               final String jurisdictionType, final String matchedDefendantIds,
                                                                               final String caseUrnForLinkedCases, final Boolean returnAllHearings) {
        return rest.query(QUERY_API, availableSearch.getObject(), "getHearingsAvailableSearch",
                optional("hearingId", hearingId, STRING),
                optional("caseUrn", caseUrn, STRING),
                optional("searchCriteria", searchCriteria, STRING),
                optional("jurisdictionType", jurisdictionType, STRING),
                optional("matchedDefendantIds", matchedDefendantIds, STRING),
                optional("caseUrnForLinkedCases", caseUrnForLinkedCases, STRING),
                optional("returnAllHearings", returnAllHearings, BOOLEAN));
    }

    /** DefaultQueryApiHearingsCotrSearchResource.getHearingsCotrSearch */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryHearingsCotrSearch(final String courtCentreId, final String startDate, final String endDate) {
        return rest.query(QUERY_API, cotrSearch.getObject(), "getHearingsCotrSearch",
                required("courtCentreId", courtCentreId, STRING),
                required("startDate", startDate, STRING),
                required("endDate", endDate, STRING));
    }

    /**
     * Hand-written DefaultQueryApiHearingsDownloadHearingCsvReportResource, unchanged. Its JAX-RS
     * {@code @QueryParam}s were never required (RAML's {@code required} applied to generated resources only): a
     * missing one reached the resource as {@code null}, so they are redeclared optional here (as for
     * {@link #getQueryCourtlist} and {@link #getQueryHearingSlots}).
     */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryHearingsDownloadHearingCsvReport(@RequestParam(value = "courtCentreId", required = false) final String courtCentreId,
                                                                                       @RequestParam(value = "startDate", required = false) final String startDate,
                                                                                       final Integer numberOfWeeks) {
        return rest.respond(csvReportResource.getObject().getHearingsDownloadHearingCsvReport(courtCentreId, startDate,
                numberOfWeeks == null ? null : String.valueOf(numberOfWeeks), userId()));
    }

    /** DefaultQueryApiHearingsIdResource.getHearingsById */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryHearingsId(final String id) {
        return rest.query(QUERY_API, hearingById.getObject(), "getHearingsById",
                required("id", id, STRING));
    }

    /** DefaultQueryApiHearingsRangeSearchResource.getHearingsRangeSearch */
    @Override
    @SuppressWarnings("java:S107")
    public ResponseEntity<Map<String, Object>> getQueryHearingsRangeSearch(final Boolean allocated, final String courtCentreId, final String ouCode,
                                                                           final String courtRoomId, final String authorityId, final String hearingTypeId,
                                                                           final String jurisdictionType, final String startDate, final String endDate,
                                                                           final String weekCommencingStartDate, final String weekCommencingEndDate,
                                                                           final Integer pageSize, final Boolean useMaxPageSize, final Integer pageNumber,
                                                                           final Boolean possibleDisqualification, final String businessType,
                                                                           final String courtSession, final String exactHearingStartDateTime) {
        return rest.query(QUERY_API, rangeSearch.getObject(), "getHearingsRangeSearch",
                required("allocated", allocated, BOOLEAN),
                optional("courtCentreId", courtCentreId, STRING),
                optional("ouCode", ouCode, STRING),
                optional("courtRoomId", courtRoomId, STRING),
                optional("authorityId", authorityId, STRING),
                optional("hearingTypeId", hearingTypeId, STRING),
                optional("jurisdictionType", jurisdictionType, STRING),
                optional("startDate", startDate, STRING),
                optional("endDate", endDate, STRING),
                optional("weekCommencingStartDate", weekCommencingStartDate, STRING),
                optional("weekCommencingEndDate", weekCommencingEndDate, STRING),
                optional("pageSize", pageSize, NUMERIC),
                optional("useMaxPageSize", useMaxPageSize, BOOLEAN),
                optional("pageNumber", pageNumber, NUMERIC),
                optional("possibleDisqualification", possibleDisqualification, BOOLEAN),
                optional("businessType", businessType, STRING),
                optional("courtSession", courtSession, STRING),
                optional("exactHearingStartDateTime", exactHearingStartDateTime, STRING));
    }

    /** DefaultQueryApiHearingsUnscheduledResource.getHearingsUnscheduled */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryHearingsUnscheduled(final String caseUrn, final String typeOfList, final String oucodeL2Code,
                                                                           final String courtCentreId, final Integer pageSize, final Integer pageNumber) {
        return rest.query(QUERY_API, unscheduled.getObject(), "getHearingsUnscheduled",
                optional("caseUrn", caseUrn, STRING),
                optional("typeOfList", typeOfList, STRING),
                optional("oucodeL2Code", oucodeL2Code, STRING),
                optional("courtCentreId", courtCentreId, STRING),
                optional("pageSize", pageSize, NUMERIC),
                optional("pageNumber", pageNumber, NUMERIC));
    }

    /** DefaultQueryApiCasesByOrganisationDefendantAndHearingDateResource.getCasesByOrganisationDefendantAndHearingDate */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryCasesByOrganisationDefendantAndHearingDate(final String organisationName, final String hearingDate,
                                                                                                 final Boolean isCivil, final Boolean isGroupMember) {
        return rest.query(QUERY_API, casesByOrganisation.getObject(), "getCasesByOrganisationDefendantAndHearingDate",
                required("organisationName", organisationName, STRING),
                required("hearingDate", hearingDate, STRING),
                optional("isCivil", isCivil, BOOLEAN),
                optional("isGroupMember", isGroupMember, BOOLEAN));
    }

    /** DefaultQueryApiCasesByPersonDefendantAndHearingDateResource.getCasesByPersonDefendantAndHearingDate */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryCasesByPersonDefendantAndHearingDate(final String firstName, final String lastName,
                                                                                           final String hearingDate, final String dateOfBirth,
                                                                                           final Boolean isCivil, final Boolean isGroupMember) {
        return rest.query(QUERY_API, casesByPerson.getObject(), "getCasesByPersonDefendantAndHearingDate",
                required("firstName", firstName, STRING),
                required("lastName", lastName, STRING),
                optional("dateOfBirth", dateOfBirth, STRING),
                required("hearingDate", hearingDate, STRING),
                optional("isCivil", isCivil, BOOLEAN),
                optional("isGroupMember", isGroupMember, BOOLEAN));
    }

    /** DefaultQueryApiCacheRefdataCourtroomsRefreshResource.getCacheRefdataCourtroomsRefresh */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryCacheRefdataCourtroomsRefresh() {
        return rest.query(QUERY_API, courtroomsRefresh.getObject(), "getCacheRefdataCourtroomsRefresh");
    }

    /** DefaultQueryApiCourtlistpayloadResource.getCourtlistpayload */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryCourtlistpayload(final String courtCentreId, final String listId, final String startDate,
                                                                        final String endDate, final String courtRoomId, final Boolean restricted,
                                                                        final Boolean includeApplications) {
        return rest.query(QUERY_API, courtlistPayload.getObject(), "getCourtlistpayload",
                required("courtCentreId", courtCentreId, STRING),
                optional("courtRoomId", courtRoomId, STRING),
                required("listId", listId, STRING),
                required("startDate", startDate, STRING),
                required("endDate", endDate, STRING),
                optional("restricted", restricted, BOOLEAN),
                optional("includeApplications", includeApplications, BOOLEAN));
    }

    /** DefaultQueryApiDailylistpayloadResource.getDailylistpayload */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryDailylistpayload(final String courtCentreId, final String publishCourtListType,
                                                                        final String startDate, final String endDate,
                                                                        final String weekCommencingStartDate, final String weekCommencingEndDate) {
        return rest.query(QUERY_API, dailylistPayload.getObject(), "getDailylistpayload",
                required("courtCentreId", courtCentreId, STRING),
                optional("startDate", startDate, STRING),
                required("publishCourtListType", publishCourtListType, STRING),
                optional("endDate", endDate, STRING),
                optional("weekCommencingStartDate", weekCommencingStartDate, STRING),
                optional("weekCommencingEndDate", weekCommencingEndDate, STRING));
    }

    /** DefaultQueryApiCourtListPublishStatusCourtCentreIdResource.getCourtListPublishStatusByCourtCentreId */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryCourtListPublishStatusCourtCentreId(final String courtCentreId, final String publishCourtListTypes,
                                                                                           final String publishDate, final Boolean weekCommencing) {
        return rest.query(QUERY_API, publishStatus.getObject(), "getCourtListPublishStatusByCourtCentreId",
                required("courtCentreId", courtCentreId, STRING),
                required("publishCourtListTypes", publishCourtListTypes, STRING),
                required("publishDate", publishDate, STRING),
                optional("weekCommencing", weekCommencing, BOOLEAN));
    }

    /** Hand-written DefaultQueryApiCourtlistResource (the PDF), unchanged. A missing {@code restricted} was JAX-RS's {@code false}. */
    @Override
    public ResponseEntity<Map<String, Object>> getQueryCourtlist(@RequestParam(value = "courtCentreId", required = false) final String courtCentreId,
                                                                 @RequestParam(value = "listId", required = false) final String listId,
                                                                 @RequestParam(value = "startDate", required = false) final String startDate,
                                                                 @RequestParam(value = "endDate", required = false) final String endDate, final String courtRoomId, final Boolean restricted) {
        return rest.respond(courtlistResource.getObject().getCourtList(courtCentreId, courtRoomId, listId, startDate, endDate,
                Boolean.TRUE.equals(restricted), userId()));
    }

    /** Hand-written DefaultQueryApiHearingSlotsResource, unchanged. */
    @Override
    @SuppressWarnings("java:S107")
    public ResponseEntity<Map<String, Object>> getQueryHearingSlots(@RequestParam(value = "panel", required = false) final String panel,
                                                                    @RequestParam(value = "sessionStartDate", required = false) final String sessionStartDate,
                                                                    @RequestParam(value = "sessionEndDate", required = false) final String sessionEndDate,
                                                                    @RequestParam(value = "pageSize", required = false) final String pageSize,
                                                                    @RequestParam(value = "pageNumber", required = false) final String pageNumber,
                                                                    @RequestParam(value = "jurisdiction", required = false) final String jurisdiction,
                                                                    final String hearingStartTime, final String oucodeL2Code, final String ouCode,
                                                                    final String courtRoomId, final String courtRoomNumber, final String businessType,
                                                                    final String courtSession, final Boolean isSlotBased, final Boolean showOverbookedSlots,
                                                                    final Integer availableDurationMins, final String status) {
        return rest.respond(hearingSlotsResource.getObject().getHearingSlots(panel, sessionStartDate, sessionEndDate, hearingStartTime,
                oucodeL2Code, ouCode, courtRoomId, courtRoomNumber, businessType, courtSession, isSlotBased, showOverbookedSlots,
                pageSize, pageNumber, availableDurationMins, status, jurisdiction));
    }

    /** Hand-written DefaultQueryApiSessionAvailabilityValidationResource, unchanged. */
    @Override
    public ResponseEntity<Map<String, Object>> postQuerySessionAvailabilityValidation(final Map<String, Object> body) {
        return rest.respond(sessionAvailabilityResource.getObject().validateSessionAvailability(rest.jsonBody()));
    }

    /** Hand-written DefaultQueryApiCourtScheduleDraftStatusResource, unchanged. */
    @Override
    public ResponseEntity<Map<String, Object>> postQueryCourtScheduleDraftStatus(final Map<String, Object> body) {
        return rest.respond(draftStatusResource.getObject().checkDraftStatus(rest.jsonBody()));
    }

    /** {@code @HeaderParam(CJSCPPUID) UUID userId}: JAX-RS converted the header with {@code UUID.fromString}. */
    private UUID userId() {
        final String userId = rest.header(CJSCPPUID);
        return userId == null ? null : UUID.fromString(userId);
    }
}
