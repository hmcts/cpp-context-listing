package uk.gov.moj.cpp.listing.it;

import static com.jayway.jsonpath.matchers.JsonPathMatchers.withJsonPath;
import static org.hamcrest.CoreMatchers.allOf;
import static org.hamcrest.CoreMatchers.equalTo;
import static uk.gov.moj.cpp.listing.it.util.HearingHelper.pollForHearingByIdWithJmsDelay;
import static uk.gov.moj.cpp.listing.steps.data.HearingsData.hearingsDataWithAllocationDataAndJudiciary;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubGetProvisionalBookedSlotsSingleCourtScheduleCountBased;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubListHearingInCourtSessions;

import uk.gov.moj.cpp.listing.steps.CaseRemovedFromHearingSteps;
import uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps;
import uk.gov.moj.cpp.listing.steps.data.HearingsData;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class CaseRemovedFromHearingIT extends AbstractIT {

    @Test
    void shouldPublishOffencesRemovedFromAllocatedHearingWhenCaseRemovedFromHearing() {
        final HearingsData firstHearings = hearingsDataWithAllocationDataAndJudiciary();
        final String courtScheduleId = "8e837de0-743a-4a2c-9db3-b2e678c48729";
        final ListCourtHearingSteps listCourtHearingSteps = new ListCourtHearingSteps(firstHearings);
        stubGetProvisionalBookedSlotsSingleCourtScheduleCountBased();
        stubListHearingInCourtSessions(firstHearings.getHearingData().get(0).getId().toString(),
                courtScheduleId, firstHearings.getHearingData().get(0).getHearingStartTime());
        listCourtHearingSteps.whenCaseIsSubmittedForListing();
        listCourtHearingSteps.verifyHearingListedFromAPIWithJmsDelay(ALLOCATED);

        final UUID existedHearingId = firstHearings.getHearingData().get(0).getId();
        final UUID removedCaseId = firstHearings.getHearingData().get(0).getListedCases().get(0).getCaseId();
        final UUID remainingCaseId = firstHearings.getHearingData().get(0).getListedCases().get(1).getCaseId();

        // Use JMS-aware polling to handle asynchronous message processing
        pollForHearingByIdWithJmsDelay(USER_ID_VALUE, existedHearingId, withJsonPath("$.listedCases.length()", equalTo(2)));

        final CaseRemovedFromHearingSteps caseRemovedFromHearingSteps = new CaseRemovedFromHearingSteps();
        caseRemovedFromHearingSteps.whenRaisedCaseRemovedFromHearingPublicEvent(existedHearingId.toString(), removedCaseId.toString());
        caseRemovedFromHearingSteps.verifyPublicOffencesRemovedFromAllocatedHearing();

        // Use JMS-aware polling to handle asynchronous message processing
        pollForHearingByIdWithJmsDelay(USER_ID_VALUE, existedHearingId, allOf(
                withJsonPath("$.listedCases.length()", equalTo(1)),
                withJsonPath("$.listedCases[0].id", equalTo(remainingCaseId.toString()))));
    }
}
