package uk.gov.moj.cpp.listing.query;

import static java.util.Collections.singletonMap;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.ADVOCATES;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.CHAMBERS_ADMIN;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.CHAMBERS_CLERK;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.COURT_ADMINISTRATORS;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.COURT_ASSOCIATE;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.COURT_CLERKS;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.CPS;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.CROWN_COURT_ADMIN;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.DEFENCE_LAWYER;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.DEPUTIES;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.DJMC;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.GROUP_POLICE_ADMIN;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.GROUP_VICTIMS_WITNESS_CARE_ADMIN;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.JUDGE;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.LEGAL_ADVISERS;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.LISTING_OFFICERS;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.NON_CPS_PROSECUTOR_GROUP;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.NPS;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.OPERATIONAL_DELIVERY_ADMIN;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.PRISON_ADMIN;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.RECORDERS;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.SYSTEM_USERS;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.YOTS;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.bulkResultingForEnforcementAccessPermission;

import uk.gov.moj.cpp.accesscontrol.common.providers.UserAndGroupProvider;
import uk.gov.moj.cpp.accesscontrol.drools.Action;
import uk.gov.moj.cpp.accesscontrol.test.utils.BaseDroolsAccessControlTest;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.kie.api.runtime.ExecutionResults;
import org.mockito.Mock;


public class QueryAccessControlTest extends BaseDroolsAccessControlTest {

    private static final String ACTION_QUERY_RANGE_SEARCH = "listing.range.search.hearings";
    private static final String ACTION_QUERY_SEARCH = "listing.search.hearings";
    private static final String ACTION_QUERY_SEARCH_HEARING_SLOTS = "listing.search.hearing.slots";
    private static final String ACTION_QUERY_UNSCHEDULED_SEARCH = "listing.unscheduled.search.hearings";
    private static final String ACTION_SEARCH_CROWN_LIST_PAYLOAD = "listing.search.crown.list.payload";
    private static final String ACTION_SEARCH_DAILY_LIST_PAYLOAD = "listing.search.daily.list.payload";
    private static final String RANDOM_GROUP = "Random group";
    private static final String ACTION_ALLOCATED_AND_UNALLOCATED_HEARINGS = "listing.allocated.and.unallocated.hearings";
    private static final String ACTION_SEARCH_CASE_BY_PERSON_DEFENDANT_AND_HEARING_DATE = "listing.get.cases-by-person-defendant";
    private static final String ACTION_SEARCH_CASE_BY_ORGANISATION_DEFENDANT_AND_HEARING_DATE = "listing.get.cases-by-organisation-defendant";

    @Mock
    private UserAndGroupProvider userAndGroupProvider;

    public QueryAccessControlTest() {
        super("QUERY_API_SESSION");
    }

    @Override
    protected Map<Class<?>, Object> getProviderMocks() {
        return singletonMap(UserAndGroupProvider.class, userAndGroupProvider);
    }

    @Test
    public void shouldAllowAuthorisedUserToListHearing() {
        final Action action = createActionFor(ACTION_QUERY_RANGE_SEARCH);
        given(userAndGroupProvider.isMemberOfAnyOfTheSuppliedGroups(action, PRISON_ADMIN, LISTING_OFFICERS, COURT_CLERKS, LEGAL_ADVISERS, COURT_ADMINISTRATORS, CROWN_COURT_ADMIN, YOTS, CPS, NPS, COURT_ASSOCIATE, GROUP_POLICE_ADMIN, GROUP_VICTIMS_WITNESS_CARE_ADMIN, NON_CPS_PROSECUTOR_GROUP)).willReturn(true);

        final ExecutionResults results = executeRulesWith(action);
        assertSuccessfulOutcome(results);
    }

    @Test
    public void shouldNotAllowUnauthorisedUserToListHearing() {
        final Action action = createActionFor(ACTION_QUERY_RANGE_SEARCH);
        final ExecutionResults results = executeRulesWith(action);
        assertFailureOutcome(results);
    }

    @Test
    public void shouldAllowAuthorisedUserToSearchHearing() {
        final Action action = createActionFor(ACTION_QUERY_SEARCH);
        given(userAndGroupProvider.isMemberOfAnyOfTheSuppliedGroups(action, LISTING_OFFICERS, COURT_CLERKS, LEGAL_ADVISERS, COURT_ADMINISTRATORS, CROWN_COURT_ADMIN, YOTS, CPS, NPS, COURT_ASSOCIATE, NON_CPS_PROSECUTOR_GROUP,OPERATIONAL_DELIVERY_ADMIN)).willReturn(true);

        final ExecutionResults results = executeRulesWith(action);
        assertSuccessfulOutcome(results);
    }


    @Test
    public void shouldNotAllowAuthorisedUserToSearchHearing() {
        final Action action = createActionFor(ACTION_QUERY_SEARCH);

        final ExecutionResults results = executeRulesWith(action);
        assertFailureOutcome(results);
    }

    @Test
    public void shouldAllowAuthorisedUserToSearchUnscheduledHearing() {
        final Action action = createActionFor(ACTION_QUERY_UNSCHEDULED_SEARCH);
        given(userAndGroupProvider.isMemberOfAnyOfTheSuppliedGroups(action, LISTING_OFFICERS, COURT_CLERKS, LEGAL_ADVISERS, COURT_ADMINISTRATORS, CROWN_COURT_ADMIN, YOTS, CPS, NPS, COURT_ASSOCIATE)).willReturn(true);

        final ExecutionResults results = executeRulesWith(action);
        assertSuccessfulOutcome(results);
    }

    @Test
    public void shouldNotAllowAuthorisedUserToSearchUnscheduledHearing() {
        final Action action = createActionFor(ACTION_QUERY_UNSCHEDULED_SEARCH);

        final ExecutionResults results = executeRulesWith(action);
        assertFailureOutcome(results);
    }

    @Test
    public void shouldBeAsExpectedForListingSearchHearing() {
        assertAccessAsExpected("listing.search.hearing",
                COURT_CLERKS, COURT_ADMINISTRATORS, CROWN_COURT_ADMIN, LISTING_OFFICERS, LEGAL_ADVISERS, SYSTEM_USERS, COURT_ASSOCIATE,OPERATIONAL_DELIVERY_ADMIN);
    }

    @Test
    public void shouldAllowAuthorisedUserToGetAllocatedAndUnallocatedHearings() {
        final Action action = createActionFor(ACTION_ALLOCATED_AND_UNALLOCATED_HEARINGS);
        given(userAndGroupProvider.isMemberOfAnyOfTheSuppliedGroups(action, LISTING_OFFICERS, COURT_CLERKS, LEGAL_ADVISERS, COURT_ADMINISTRATORS, CROWN_COURT_ADMIN, YOTS, CPS, NPS, COURT_ASSOCIATE, GROUP_POLICE_ADMIN, GROUP_VICTIMS_WITNESS_CARE_ADMIN, JUDGE, DJMC, DEPUTIES, RECORDERS, SYSTEM_USERS)).willReturn(true);

        final ExecutionResults results = executeRulesWith(action);
        assertSuccessfulOutcome(results);
    }

    @Test
    public void shouldNotAllowUnauthorisedUserToGetAllocatedAndUnallocatedHearings() {
        final Action action = createActionFor(ACTION_ALLOCATED_AND_UNALLOCATED_HEARINGS);

        final ExecutionResults results = executeRulesWith(action);
        assertFailureOutcome(results);
    }

    @Test
    public void shouldAllowAuthorisedUserToSearchCasesByPersonDefendantAndHearingDate() {
        final Action action = createActionFor(ACTION_SEARCH_CASE_BY_PERSON_DEFENDANT_AND_HEARING_DATE);
        given(userAndGroupProvider.isMemberOfAnyOfTheSuppliedGroups(action, DEFENCE_LAWYER, CHAMBERS_CLERK, CHAMBERS_ADMIN, ADVOCATES)).willReturn(true);
        final ExecutionResults results = executeRulesWith(action);
        assertSuccessfulOutcome(results);
    }

    @Test
    public void shouldNotAllowAuthorisedUserToSearchCasesByPersonDefendantAndHearingDate() {
        final Action action = createActionFor(ACTION_SEARCH_CASE_BY_PERSON_DEFENDANT_AND_HEARING_DATE);
        final ExecutionResults results = executeRulesWith(action);
        assertFailureOutcome(results);
    }

    @Test
    public void shouldAllowAuthorisedUserToSearchCasesByOrganisationDefendantAndHearingDate() {
        final Action action = createActionFor(ACTION_SEARCH_CASE_BY_ORGANISATION_DEFENDANT_AND_HEARING_DATE);
        given(userAndGroupProvider.isMemberOfAnyOfTheSuppliedGroups(action, DEFENCE_LAWYER, CHAMBERS_CLERK, CHAMBERS_ADMIN, ADVOCATES)).willReturn(true);
        final ExecutionResults results = executeRulesWith(action);
        assertSuccessfulOutcome(results);
    }

    @Test
    public void shouldNotAllowAuthorisedUserToSearchCasesByOrganisationDefendantAndHearingDate() {
        final Action action = createActionFor(ACTION_SEARCH_CASE_BY_ORGANISATION_DEFENDANT_AND_HEARING_DATE);
        final ExecutionResults results = executeRulesWith(action);
        assertFailureOutcome(results);
    }

    /** The same groups as listing.search.daily.list.payload: the crown list is published by the same users. */
    @Test
    public void shouldAllowTheDailyListPayloadGroupsToGetCrownListPayload() {
        assertAccessAsExpected(ACTION_SEARCH_CROWN_LIST_PAYLOAD, LISTING_OFFICERS, COURT_CLERKS, LEGAL_ADVISERS,
                CROWN_COURT_ADMIN, COURT_ADMINISTRATORS, YOTS, CPS, NPS, GROUP_VICTIMS_WITNESS_CARE_ADMIN,
                GROUP_POLICE_ADMIN, COURT_ASSOCIATE, SYSTEM_USERS);
    }

    @Test
    public void shouldAllowTheDailyListPayloadGroupsToGetDailyListPayload() {
        assertAccessAsExpected(ACTION_SEARCH_DAILY_LIST_PAYLOAD, LISTING_OFFICERS, COURT_CLERKS, LEGAL_ADVISERS,
                CROWN_COURT_ADMIN, COURT_ADMINISTRATORS, YOTS, CPS, NPS, GROUP_VICTIMS_WITNESS_CARE_ADMIN,
                GROUP_POLICE_ADMIN, COURT_ASSOCIATE, SYSTEM_USERS);
    }

    @Test
    public void shouldNotAllowUnauthorisedUserToGetDailyListPayload() {
        final Action action = createActionFor(ACTION_SEARCH_DAILY_LIST_PAYLOAD);
        final ExecutionResults results = executeRulesWith(action);
        assertFailureOutcome(results);
    }

    @Test
    public void shouldNotAllowUnauthorisedUserToGetCrownListPayload() {
        final Action action = createActionFor(ACTION_SEARCH_CROWN_LIST_PAYLOAD);
        final ExecutionResults results = executeRulesWith(action);
        assertFailureOutcome(results);
    }

    private void assertAccessAsExpected(String actionName, String... expectedGroups) {
        final Action action = createActionFor(actionName);
        given(userAndGroupProvider.isMemberOfAnyOfTheSuppliedGroups(action, expectedGroups)).willReturn(true);
        final ExecutionResults results = executeRulesWith(action);
        assertSuccessfulOutcome(results);
    }

    @Test
    public void shouldAllowAuthorisedUserToSearchHearingSlots() {
        final Action action = createActionFor(ACTION_QUERY_SEARCH_HEARING_SLOTS);
        given(userAndGroupProvider.isMemberOfAnyOfTheSuppliedGroups(action, COURT_CLERKS, COURT_ADMINISTRATORS, CROWN_COURT_ADMIN, LISTING_OFFICERS, LEGAL_ADVISERS, COURT_ASSOCIATE)).willReturn(true);

        final ExecutionResults results = executeRulesWith(action);
        assertSuccessfulOutcome(results);
    }

    @Test
    public void shouldAllowUserWithBulkResultingPermissionToSearchHearingSlots() {
        final Action action = createActionFor(ACTION_QUERY_SEARCH_HEARING_SLOTS);
        given(userAndGroupProvider.hasPermission(action, bulkResultingForEnforcementAccessPermission())).willReturn(true);

        final ExecutionResults results = executeRulesWith(action);
        assertSuccessfulOutcome(results);
    }

    @Test
    public void shouldNotAllowUserWithUnrelatedPermissionToSearchHearingSlots() {
        final Action action = createActionFor(ACTION_QUERY_SEARCH_HEARING_SLOTS);
        final String unrelatedPermission = "{\"object\":\"Some other object\",\"action\":\"Some other action\"}";
        lenient().when(userAndGroupProvider.hasPermission(action, unrelatedPermission)).thenReturn(true);

        final ExecutionResults results = executeRulesWith(action);
        assertFailureOutcome(results);
    }
}
