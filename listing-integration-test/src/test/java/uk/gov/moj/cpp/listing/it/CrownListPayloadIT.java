package uk.gov.moj.cpp.listing.it;

import static java.util.UUID.randomUUID;
import static uk.gov.justice.progression.courts.CaseLinked.caseLinked;
import static uk.gov.justice.services.test.utils.core.messaging.MetadataBuilderFactory.metadataOf;
import static uk.gov.justice.services.test.utils.core.random.RandomGenerator.STRING;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.COURT_CLERKS;
import static uk.gov.moj.cpp.listing.domain.RuleConstants.CROWN_COURT_ADMIN;
import static uk.gov.moj.cpp.listing.it.util.PublishRetryHelper.publishUntilReflected;
import static uk.gov.moj.cpp.listing.steps.data.UpdatedHearingData.updatedHearingDataForCrownAllocation;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubGetCourtSchedulesByIdWithSessions;
import static uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.stubListHearingInCourtSessionsWithMultipleSchedules;
import static uk.gov.moj.cpp.listing.utils.QueueUtil.publicEvents;
import static uk.gov.moj.cpp.listing.utils.QueueUtil.sendMessage;

import uk.gov.justice.progression.courts.CaseLinked;
import uk.gov.justice.progression.courts.Cases;
import uk.gov.justice.progression.courts.LinkActionType;
import uk.gov.justice.progression.courts.LinkedToCases;
import uk.gov.justice.services.common.converter.ObjectToJsonValueConverter;
import uk.gov.justice.services.common.converter.jackson.ObjectMapperProducer;
import uk.gov.justice.services.integrationtest.utils.jms.JmsMessageProducerClient;
import uk.gov.moj.cpp.listing.steps.EjectCaseApplicationSteps;
import uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps;
import uk.gov.moj.cpp.listing.steps.RestrictCourtListSteps;
import uk.gov.moj.cpp.listing.utils.CourtSchedulerServiceStub.CourtScheduleStubSession;
import uk.gov.moj.cpp.listing.steps.CrownListPayloadSteps;
import uk.gov.moj.cpp.listing.steps.UpdateHearingSteps;
import uk.gov.moj.cpp.listing.steps.data.HearingsData;
import uk.gov.moj.cpp.listing.steps.data.ListedCaseData;
import uk.gov.moj.cpp.listing.steps.data.UpdatedHearingData;

import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.UUID;

import javax.json.JsonObject;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Integration tests for {@code application/vnd.listing.search.crown.list.payload+json}, requested from the daily list
 * resource: the daily list plus linked cases, sitting notes, judge name parts and further court centre address details.
 */
public class CrownListPayloadIT extends AbstractIT {

    private static final Logger LOGGER = LoggerFactory.getLogger(CrownListPayloadIT.class);

    private static final String PUBLIC_EVENT_PROGRESSION_CASE_LINKED = "public.progression.case-linked";
    private static final UUID LINKED_CASE_ID_1 = randomUUID();
    private static final String LINKED_CASE_URN_1 = STRING.next();
    private static final UUID LINKED_CASE_ID_2 = randomUUID();
    private static final String LINKED_CASE_URN_2 = STRING.next();

    private final ObjectMapper objectMapper = new ObjectMapperProducer().objectMapper();
    private final ObjectToJsonValueConverter objectToJsonValueConverter = new ObjectToJsonValueConverter(objectMapper);

    private CrownListPayloadSteps crownListPayloadSteps;
    private HearingsData hearingsData;

    @BeforeEach
    public void setUp() {
        super.setUp();
        hearingsData = HearingsData.hearingsData();
        final ListCourtHearingSteps listCourtHearingSteps = new ListCourtHearingSteps(hearingsData);
        listCourtHearingSteps.whenCaseIsSubmittedForListing();
        listCourtHearingSteps.verifyHearingListedFromAPIWithJmsDelay(UNALLOCATED);

        final UpdatedHearingData updatedHearingData = updatedHearingDataForCrownAllocation(hearingsData.getHearingData().get(0).getId());

        // ccsph2n CROWN update enrichment: each nonDefaultDay's courtScheduleId is resolved via courtscheduler
        // search.court-schedules-by-id and the hearing day is re-derived from that session (date, centre, room),
        // so stub ONE session per nonDefaultDay on its own date.
        stubGetCourtSchedulesByIdWithSessions(updatedHearingData.getNonDefaultDays().stream()
                .map(nonDefaultDay -> new CourtScheduleStubSession(
                        nonDefaultDay.getCourtScheduleId().orElseThrow(),
                        ZonedDateTime.parse(nonDefaultDay.getStartTime()).toLocalDate(),
                        updatedHearingData.getCourtCentreId(),
                        updatedHearingData.getCourtRoomId(),
                        ZonedDateTime.parse(nonDefaultDay.getStartTime()),
                        false))
                .toList());
        stubListHearingInCourtSessionsWithMultipleSchedules(updatedHearingData);

        final UpdateHearingSteps updateHearingSteps = new UpdateHearingSteps(hearingsData, updatedHearingData);
        updateHearingSteps.whenHearingIsUpdatedForListing();
        updateHearingSteps.verifyHearingAllocatedWhenQueryingFromAPIWithJmsDelay();

        crownListPayloadSteps = new CrownListPayloadSteps(hearingsData, updatedHearingData);
    }

    @Test
    void shouldReturnTheDailyListDataAndJudiciaryNamePartsForDraft() {
        crownListPayloadSteps.verifyCrownListContainsTheDailyListDataAndJudiciaryNameParts("DRAFT");
    }

    @Test
    void shouldReturnTheDailyListDataAndJudiciaryNamePartsForFinal() {
        crownListPayloadSteps.verifyCrownListContainsTheDailyListDataAndJudiciaryNameParts("FINAL");
    }

    /**
     * courtlistpublishing-service asks for the crown list with the publishing user's id, who may be Crown Court Admin:
     * the crown list is returned to the daily list payload's groups and refused to anyone else. One test, as each runs
     * the whole set-up; the refusal only shows the rule works because the same stub lets the other groups in.
     */
    @Test
    void shouldReturnTheCrownListOnlyToTheDailyListGroups() {
        crownListPayloadSteps.verifyCrownListIsReturnedToAUserInGroup("FINAL", CROWN_COURT_ADMIN);
        crownListPayloadSteps.verifyCrownListIsReturnedToAUserInGroup("FINAL", COURT_CLERKS);
        crownListPayloadSteps.verifyCrownListIsRefusedToAUserInGroup("FINAL", "Random Group");
    }

    @Test
    void shouldReturnCourtCentreAddressDetails() {
        crownListPayloadSteps.verifyCrownListContainsCourtCentreAddressDetails("DRAFT");
    }

    @Test
    void shouldReturnTheSittingNoteForTheSittingsCourtRoomAndDate() {
        final String note = "Court sits late today " + STRING.next();

        crownListPayloadSteps.createSittingNote(note);

        crownListPayloadSteps.verifyCrownListContainsSittingNote("DRAFT", note);
        crownListPayloadSteps.verifyDailyListHasNoAdditionalData("DRAFT");
    }

    @Test
    void shouldReturnLinkedCasesAndLeaveThemOutOfTheDailyList() {
        final UUID hearingId = hearingsData.getHearingData().get(0).getId();
        final UUID caseId = hearingsData.getHearingData().get(0).getListedCases().get(0).getCaseId();
        final String caseUrn = hearingsData.getHearingData().get(0).getListedCases().get(0).getCaseReference();
        final JmsMessageProducerClient publicEventProgressionCaseLinked = publicEvents.createPublicProducer();

        // The case aggregate drops the link when it does not yet know the hearing, so re-publish until it is reflected
        publishUntilReflected(LOGGER, "crown-linked-cases", "cases-linked event for hearing " + hearingId,
                () -> publishCasesLinkedEvent(publicEventProgressionCaseLinked, createCaseLinkedEvent(caseId, caseUrn)),
                () -> crownListPayloadSteps.verifyCrownListContainsLinkedCases("DRAFT", LINKED_CASE_URN_1, LINKED_CASE_URN_2));

        crownListPayloadSteps.verifyDailyListHasNoAdditionalData("DRAFT");
    }

    @Test
    void shouldLeaveARestrictedLinkedCaseOutOfTheLinkedCases() {
        // a second case, listed in this context and restricted from the court list (as a youth case would be)
        final HearingsData restrictedCaseHearingsData = HearingsData.hearingsData();
        final ListCourtHearingSteps listRestrictedCaseSteps = new ListCourtHearingSteps(restrictedCaseHearingsData);
        listRestrictedCaseSteps.whenCaseIsSubmittedForListing();
        listRestrictedCaseSteps.verifyHearingListedFromAPI(false);
        final RestrictCourtListSteps restrictCourtListSteps = new RestrictCourtListSteps(restrictedCaseHearingsData);
        restrictCourtListSteps.whenRestrictingCaseOrStandaloneApplicationForCourtListing(
                restrictCourtListSteps.getRestrictListingFromCourtData(restrictedCaseHearingsData));
        restrictCourtListSteps.verifyCaseOrDefendantOrOffenceListingRestrictedInHearing(true, true, false);

        final ListedCaseData restrictedCase = restrictedCaseHearingsData.getHearingData().get(0).getListedCases().get(0);
        final UUID hearingId = hearingsData.getHearingData().get(0).getId();
        final UUID caseId = hearingsData.getHearingData().get(0).getListedCases().get(0).getCaseId();
        final String caseUrn = hearingsData.getHearingData().get(0).getListedCases().get(0).getCaseReference();
        final CaseLinked caseLinked = caseLinkedTo(caseId, caseUrn,
                LinkedToCases.linkedToCases().withCaseId(LINKED_CASE_ID_1).withCaseUrn(LINKED_CASE_URN_1).build(),
                LinkedToCases.linkedToCases().withCaseId(restrictedCase.getCaseId()).withCaseUrn(restrictedCase.getCaseReference()).build());
        final JmsMessageProducerClient publicEventProgressionCaseLinked = publicEvents.createPublicProducer();

        publishUntilReflected(LOGGER, "crown-restricted-linked-case", "cases-linked event for hearing " + hearingId,
                () -> publishCasesLinkedEvent(publicEventProgressionCaseLinked, caseLinked),
                () -> crownListPayloadSteps.verifyCrownListLinkedCasesKeepOneAndLeaveOutTheOther("DRAFT", LINKED_CASE_URN_1, restrictedCase.getCaseReference()));
    }

    @Test
    void shouldLeaveARestrictedLinkedCaseOutOfTheLinkedCasesAfterItIsEjected() {
        // a second case, listed in this context, restricted from the court list and then ejected from its only hearing
        final HearingsData restrictedCaseHearingsData = HearingsData.hearingsData();
        final ListCourtHearingSteps listRestrictedCaseSteps = new ListCourtHearingSteps(restrictedCaseHearingsData);
        listRestrictedCaseSteps.whenCaseIsSubmittedForListing();
        listRestrictedCaseSteps.verifyHearingListedFromAPI(false);
        final RestrictCourtListSteps restrictCourtListSteps = new RestrictCourtListSteps(restrictedCaseHearingsData);
        restrictCourtListSteps.whenRestrictingCaseOrStandaloneApplicationForCourtListing(
                restrictCourtListSteps.getRestrictListingFromCourtData(restrictedCaseHearingsData));
        restrictCourtListSteps.verifyCaseOrDefendantOrOffenceListingRestrictedInHearing(true, true, false);

        final EjectCaseApplicationSteps ejectCaseApplicationSteps = new EjectCaseApplicationSteps(restrictedCaseHearingsData);
        ejectCaseApplicationSteps.buildEjectCaseData();
        ejectCaseApplicationSteps.verifyCaseEjectedAndStillRestrictedOnHearing();

        final ListedCaseData restrictedCase = restrictedCaseHearingsData.getHearingData().get(0).getListedCases().get(0);
        final UUID hearingId = hearingsData.getHearingData().get(0).getId();
        final UUID caseId = hearingsData.getHearingData().get(0).getListedCases().get(0).getCaseId();
        final String caseUrn = hearingsData.getHearingData().get(0).getListedCases().get(0).getCaseReference();
        final CaseLinked caseLinked = caseLinkedTo(caseId, caseUrn,
                LinkedToCases.linkedToCases().withCaseId(LINKED_CASE_ID_1).withCaseUrn(LINKED_CASE_URN_1).build(),
                LinkedToCases.linkedToCases().withCaseId(restrictedCase.getCaseId()).withCaseUrn(restrictedCase.getCaseReference()).build());
        final JmsMessageProducerClient publicEventProgressionCaseLinked = publicEvents.createPublicProducer();

        publishUntilReflected(LOGGER, "crown-ejected-restricted-linked-case", "cases-linked event for hearing " + hearingId,
                () -> publishCasesLinkedEvent(publicEventProgressionCaseLinked, caseLinked),
                () -> crownListPayloadSteps.verifyCrownListLinkedCasesKeepOneAndLeaveOutTheOther("DRAFT", LINKED_CASE_URN_1, restrictedCase.getCaseReference()));
    }

    @Test
    void shouldLeaveTheAdditionalDataOutOfTheDailyListPayload() {
        crownListPayloadSteps.verifyDailyListHasNoAdditionalData("DRAFT");
    }

    private CaseLinked createCaseLinkedEvent(final UUID caseId, final String caseUrn) {
        return caseLinkedTo(caseId, caseUrn,
                LinkedToCases.linkedToCases().withCaseId(LINKED_CASE_ID_1).withCaseUrn(LINKED_CASE_URN_1).build(),
                LinkedToCases.linkedToCases().withCaseId(LINKED_CASE_ID_2).withCaseUrn(LINKED_CASE_URN_2).build());
    }

    private static CaseLinked caseLinkedTo(final UUID caseId, final String caseUrn, final LinkedToCases... linkedToCases) {
        return caseLinked()
                .withLinkActionType(LinkActionType.LINK)
                .withCases(Arrays.asList(
                        Cases.cases()
                                .withCaseId(caseId)
                                .withCaseUrn(caseUrn)
                                .withLinkedToCases(Arrays.asList(linkedToCases))
                                .build()))
                .build();
    }

    private void publishCasesLinkedEvent(final JmsMessageProducerClient producer, final CaseLinked caseLinked) {
        final JsonObject caseLinkedObject = (JsonObject) objectToJsonValueConverter.convert(caseLinked);

        sendMessage(
                producer,
                PUBLIC_EVENT_PROGRESSION_CASE_LINKED,
                caseLinkedObject,
                metadataOf(randomUUID(), PUBLIC_EVENT_PROGRESSION_CASE_LINKED).withUserId(randomUUID().toString()).build());
    }
}
