package uk.gov.moj.cpp.listing.domain.aggregate;

import static com.google.common.collect.Lists.newArrayList;
import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static java.util.Arrays.asList;
import static java.util.Collections.emptyList;
import static java.util.Collections.singletonList;
import static java.util.Collections.emptySet;
import static java.util.Comparator.comparing;
import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static java.util.Optional.empty;
import static java.util.Optional.ofNullable;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;
import static java.util.stream.Stream.concat;
import static org.apache.commons.collections.CollectionUtils.isEmpty;
import static org.apache.commons.collections.CollectionUtils.isNotEmpty;
import static org.apache.commons.lang3.BooleanUtils.toBoolean;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.isNotEmpty;
import static uk.gov.justice.core.courts.JurisdictionType.CROWN;
import static uk.gov.justice.core.courts.JurisdictionType.valueFor;
import static uk.gov.justice.domain.aggregate.matcher.EventSwitcher.match;
import static uk.gov.justice.domain.aggregate.matcher.EventSwitcher.otherwiseDoNothing;
import static uk.gov.justice.domain.aggregate.matcher.EventSwitcher.when;
import static uk.gov.justice.listing.events.AllocatedHearingExtendedForListingV2.allocatedHearingExtendedForListingV2;
import static uk.gov.justice.listing.events.AllocatedHearingUpdatedForListingV2.allocatedHearingUpdatedForListingV2;
import static uk.gov.justice.listing.events.AvailableSlotsForHearingFreed.availableSlotsForHearingFreed;
import static uk.gov.justice.listing.events.CourtRoomChangedForHearing.courtRoomChangedForHearing;
import static uk.gov.justice.listing.events.DefendantCourtProceedingsUpdatedV2.defendantCourtProceedingsUpdatedV2;
import static uk.gov.justice.listing.events.EndDateChangedForHearing.endDateChangedForHearing;
import static uk.gov.justice.listing.events.EndDateRemovedFromHearing.endDateRemovedFromHearing;
import static uk.gov.justice.listing.events.HearingAllocatedForListingV2.hearingAllocatedForListingV2;
import static uk.gov.justice.listing.events.HearingDaysCancelled.hearingDaysCancelled;
import static uk.gov.justice.listing.events.HearingDaysChangedForHearing.hearingDaysChangedForHearing;
import static uk.gov.justice.listing.events.HearingDaysSequenced.hearingDaysSequenced;
import static uk.gov.justice.listing.events.HearingListed.hearingListed;
import static uk.gov.justice.listing.events.HearingUnallocatedCourtroomRemoved.hearingUnallocatedCourtroomRemoved;
import static uk.gov.justice.listing.events.HearingUnallocatedForListing.hearingUnallocatedForListing;
import static uk.gov.justice.listing.events.NonDefaultDaysChangedForHearing.nonDefaultDaysChangedForHearing;
import static uk.gov.justice.listing.events.NonSittingDaysAssignedToHearing.nonSittingDaysAssignedToHearing;
import static uk.gov.justice.listing.events.NonSittingDaysChangedForHearing.nonSittingDaysChangedForHearing;
import static uk.gov.justice.listing.events.StartDateChangedForHearing.startDateChangedForHearing;
import static uk.gov.justice.listing.events.StartDateRemovedForHearing.startDateRemovedForHearing;
import static uk.gov.justice.listing.events.TrialVacated.trialVacated;
import static uk.gov.justice.listing.events.TypeChangedForHearing.typeChangedForHearing;
import static uk.gov.justice.listing.events.WeekCommencingDateChangedForHearing.weekCommencingDateChangedForHearing;
import static uk.gov.justice.listing.events.WeekCommencingDateRemovedForHearing.weekCommencingDateRemovedForHearing;
import static uk.gov.moj.cpp.listing.domain.JurisdictionType.MAGISTRATES;
import static uk.gov.moj.cpp.listing.domain.aggregate.HearingDaysCalculator.calculate;
import static uk.gov.moj.cpp.listing.domain.aggregate.HearingDaysCalculator.calculateNewNonDefaultDaysForUnscheduled;
import static uk.gov.moj.cpp.listing.domain.aggregate.NewDomainToEventConverter.updateEventDefendant;
import static uk.gov.moj.cpp.listing.domain.event.CourtToEventConverter.buildListedCase;
import static uk.gov.moj.cpp.listing.domain.utils.HearingUtil.getAdjustedDuration;

import uk.gov.justice.core.courts.CourtCentre;
import uk.gov.justice.core.courts.ProsecutionCase;
import uk.gov.justice.domain.aggregate.Aggregate;
import uk.gov.justice.listing.event.CourtApplicationHearingDeleted;
import uk.gov.justice.listing.events.AddedCasesForHearing;
import uk.gov.justice.listing.events.AllocatedHearingDeleted;
import uk.gov.justice.listing.events.AllocatedHearingExtendedForListing;
import uk.gov.justice.listing.events.AllocatedHearingExtendedForListingV2;
import uk.gov.justice.listing.events.AllocatedHearingUpdatedForListing;
import uk.gov.justice.listing.events.AllocatedHearingUpdatedForListingV2;
import uk.gov.justice.listing.events.ApplicantRespondent;
import uk.gov.justice.listing.events.ApplicationEjected;
import uk.gov.justice.listing.events.CaseEjected;
import uk.gov.justice.listing.events.CaseIdentifier;
import uk.gov.justice.listing.events.CaseIdentifierUpdated;
import uk.gov.justice.listing.events.CaseRemovedFromGroupCases;
import uk.gov.justice.listing.events.CaseUpdateDefendantProceedingsUpdated;
import uk.gov.justice.listing.events.CasesAddedToHearing;
import uk.gov.justice.listing.events.CourtApplicationAddedForHearing;
import uk.gov.justice.listing.events.CourtApplicationUpdatedForHearing;
import uk.gov.justice.listing.events.CourtCentreChangedForHearing;
import uk.gov.justice.listing.events.CourtCentreDetails;
import uk.gov.justice.listing.events.CourtListRestricted;
import uk.gov.justice.listing.events.CourtRoomAssignedToHearing;
import uk.gov.justice.listing.events.CourtRoomChangedForHearing;
import uk.gov.justice.listing.events.CourtRoomRemovedFromHearing;
import uk.gov.justice.listing.events.DefendantCourtProceedingsUpdatedV2;
import uk.gov.justice.listing.events.DefendantLegalaidStatusUpdatedForHearing;
import uk.gov.justice.listing.events.EndDateChangedForHearing;
import uk.gov.justice.listing.events.EndDateRemovedFromHearing;
import uk.gov.justice.listing.events.HearingAllocatedForListing;
import uk.gov.justice.listing.events.HearingAllocatedForListingV2;
import uk.gov.justice.listing.events.HearingChangesSaved;
import uk.gov.justice.listing.events.CrownHearingMigratedToCourtschedule;
import uk.gov.justice.listing.events.HearingDayCourtSchedule;
import uk.gov.justice.listing.events.HearingDayCourtScheduleUpdated;
import uk.gov.justice.listing.events.HearingDaysCancelled;
import uk.gov.justice.listing.events.HearingDaysChangedForHearing;
import uk.gov.justice.listing.events.HearingDaysSequenced;
import uk.gov.justice.listing.events.HearingDaysWithoutCourtCentreCorrected;
import uk.gov.justice.listing.events.HearingDeleted;
import uk.gov.justice.listing.events.HearingLanguageChangedForHearing;
import uk.gov.justice.listing.events.HearingListed;
import uk.gov.justice.listing.events.HearingListedCaseUpdated;
import uk.gov.justice.listing.events.HearingMarkedAsDeleted;
import uk.gov.justice.listing.events.HearingMarkedAsDuplicate;
import uk.gov.justice.listing.events.HearingMarkedForPartialUpdate;
import uk.gov.justice.listing.events.HearingPartiallyUpdated;
import uk.gov.justice.listing.events.HearingRescheduled;
import uk.gov.justice.listing.events.HearingResultStatusUpdated;
import uk.gov.justice.listing.events.HearingTrialVacated;
import uk.gov.justice.listing.events.HearingUnallocatedForListing;
import uk.gov.justice.listing.events.HearingsUpdateCompleted;
import uk.gov.justice.listing.events.JudiciaryAssignmentSource;
import uk.gov.justice.listing.events.JudicialRoleType;
import uk.gov.justice.listing.events.JudiciaryAssignedToHearing;
import uk.gov.justice.listing.events.JudiciaryChangedForHearing;
import uk.gov.justice.listing.events.JudiciaryChangedForHearingsStatus;
import uk.gov.justice.listing.events.JudiciaryRemovedFromHearing;
import uk.gov.justice.listing.events.JurisdictionChangedForHearing;
import uk.gov.justice.listing.events.LinkedCasesUpdated;
import uk.gov.justice.listing.events.NewCaseMarkerUpdated;
import uk.gov.justice.listing.events.NewDefendantAddedForCourtProceedings;
import uk.gov.justice.listing.events.NewDefendantDetailsUpdated;
import uk.gov.justice.listing.events.NextHearingDayChanged;
import uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing;
import uk.gov.justice.listing.events.NonDefaultDaysChangedForHearing;
import uk.gov.justice.listing.events.NonSittingDaysAssignedToHearing;
import uk.gov.justice.listing.events.NonSittingDaysChangedForHearing;
import uk.gov.justice.listing.events.Offence;
import uk.gov.justice.listing.events.OffenceAdded;
import uk.gov.justice.listing.events.OffenceDeleted;
import uk.gov.justice.listing.events.OffenceUpdated;
import uk.gov.justice.listing.events.OffencesRemovedFromExistingAllocatedHearing;
import uk.gov.justice.listing.events.OffencesRemovedFromExistingUnallocatedHearing;
import uk.gov.justice.listing.events.OffencesRemovedFromHearing;
import uk.gov.justice.listing.events.ProsecutionCaseDefendantOffenceIdsV2;
import uk.gov.justice.listing.events.ProsecutionCases;
import uk.gov.justice.listing.events.PublicListNoteChangedForHearing;
import uk.gov.justice.listing.events.PublicListNoteRemovedFromHearing;
import uk.gov.justice.listing.events.SequencesResetOnHearingDays;
import uk.gov.justice.listing.events.StartDateChangedForHearing;
import uk.gov.justice.listing.events.StartDateRemovedForHearing;
import uk.gov.justice.listing.events.TypeChangedForHearing;
import uk.gov.justice.listing.events.TypeOfList;
import uk.gov.justice.listing.events.UnallocatedHearingDeleted;
import uk.gov.justice.listing.events.VideoLinkChangedForHearing;
import uk.gov.justice.listing.events.VideoLinkDetailsAssignedForHearing;
import uk.gov.justice.listing.events.VideoLinkDetailsChangedForHearing;
import uk.gov.justice.listing.events.VideoLinkDetailsRemovedForHearing;
import uk.gov.justice.listing.events.WeekCommencingDateChangedForHearing;
import uk.gov.justice.listing.events.WeekCommencingDateRemovedForHearing;
import uk.gov.moj.cpp.listing.domain.CaseMarker;
import uk.gov.moj.cpp.listing.domain.CourtApplication;
import uk.gov.moj.cpp.listing.domain.CourtApplicationPartyListingNeeds;
import uk.gov.moj.cpp.listing.domain.CourtCentreDefaults;
import uk.gov.moj.cpp.listing.domain.Defendant;
import uk.gov.moj.cpp.listing.domain.PtphDetail;
import uk.gov.moj.cpp.listing.domain.DefendantOffenceIds;
import uk.gov.moj.cpp.listing.domain.HearingLanguage;
import uk.gov.moj.cpp.listing.domain.HearingLanguageNeeds;
import uk.gov.moj.cpp.listing.domain.JudicialRole;
import uk.gov.moj.cpp.listing.domain.JurisdictionType;
import uk.gov.moj.cpp.listing.domain.LinkedToCases;
import uk.gov.moj.cpp.listing.domain.ListedCase;
import uk.gov.moj.cpp.listing.domain.NonDefaultDay;
import uk.gov.moj.cpp.listing.domain.OffenceIds;
import uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds;
import uk.gov.moj.cpp.listing.domain.RestrictCourtList;
import uk.gov.moj.cpp.listing.domain.SeedingHearing;
import uk.gov.moj.cpp.listing.domain.SequenceHearing;
import uk.gov.moj.cpp.listing.domain.SimpleOffence;
import uk.gov.moj.cpp.listing.domain.Type;
import uk.gov.moj.cpp.listing.domain.aggregate.rules.HearingLanguageRule;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Period;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SuppressWarnings({"squid:S1172", "squid:S2629", "squid:S1948", "squid:S00107", "squid:S3655", "squid:S1067", "squid:CommentedOutCodeLine", "squid:S1068", "squid:S4973", "PMD.BeanMembersShouldSerialize", "PMD.NullAssignment"})
public class Hearing implements Aggregate {

    private static final Logger LOGGER = LoggerFactory.getLogger(Hearing.class);

    private static final long serialVersionUID = 71669648937137987L;

    private static final String SUMMONS_APPROVED_RESULT_TYPE_ID = "0f44eeb9-2c81-430d-9a60-bbdaf8c4a093";
    private static final String SUMMONS_REJECTED_RESULT_TYPE_ID = "d8837a45-8281-49b3-8349-49b423193148";
    public static final String SOURCE_LISTING = "Listing";
    public static final String SOURCE_HEARING = "Hearing";
    private static final String HEARING_DAYS_NOT_ASSIGNED = "HearingDays for hearing with id {} is not assigned. Should have been assigned when first listed";

    private final List<uk.gov.moj.cpp.listing.domain.aggregate.ListedCase> unAllocatedListedCases = new ArrayList<>();
    private UUID hearingId;
    private Type type;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer estimatedMinutes;
    private String estimatedDuration;
    private UUID courtRoomId;
    private UUID courtCentreId;
    private List<JudicialRole> judiciary = emptyList();
    private List<ProsecutionCaseDefendantOffenceIds> prosecutionCaseDefendantOffenceIds;
    private JurisdictionType jurisdictionType;
    private HearingLanguage hearingLanguage;
    private String reportingRestrictionReason;
    private List<NonDefaultDay> nonDefaultDays;
    private List<LocalDate> nonSittingDays;
    private List<HearingDay> hearingDays;
    private List<UUID> confirmedCourtApplicationIds = new ArrayList<>();
    private Set<UUID> restrictedCaseIds = new HashSet<>();
    private Set<UUID> directlyRestrictedCourtApplicationIds = new HashSet<>();
    private LocalDate weekCommencingStartDate;
    private LocalDate weekCommencingEndDate;
    private Integer weekCommencingDurationInWeeks;
    private boolean updateSlot;
    private boolean hasAdjournmentDate;
    private boolean hasVideoLink;
    private String publicListNote;
    private boolean duplicate;
    private boolean deleted;
    private boolean resulted = false;
    private Map<UUID, List<UUID>> prosecutionCaseDefendants = new HashMap<>();
    private Map<UUID, List<UUID>> applicationOffenceIds = new HashMap<>();
    private uk.gov.justice.listing.events.Hearing currentHearingEventState;
    private Integer numberOfGroupCases;

    private boolean isSummonsApprovedExists = false;
    private String judiciaryAssignmentSource = JudiciaryAssignmentSource.AUTO.toString();

    @Override
    public Object apply(final Object event) {
        return match(event).with(
                when(HearingListed.class).apply(this::onHearingListed),
                when(HearingListedCaseUpdated.class).apply(this::onHearingListedCaseUpdated),
                when(HearingLanguageChangedForHearing.class).apply(this::onHearingLanguageChanged),
                when(TypeChangedForHearing.class).apply(this::onTypeChangedForHearing),
                when(StartDateChangedForHearing.class).apply(this::onStartDateChangedForHearing),
                when(StartDateRemovedForHearing.class).apply(this::onStartDateRemovedForHearing),
                when(EndDateChangedForHearing.class).apply(this::onEndDateChangedForHearing),
                when(EndDateRemovedFromHearing.class).apply(this::onEndDateRemovedFromHearing),
                when(WeekCommencingDateChangedForHearing.class).apply(this::onWeekCommencingDateChangedForHearing),
                when(WeekCommencingDateRemovedForHearing.class).apply(this::onWeekCommencingDateRemovedForHearing),
                when(NonSittingDaysChangedForHearing.class).apply(this::onNonSittingDaysChangedForHearing),
                when(NonSittingDaysAssignedToHearing.class).apply(this::onNonSittingDaysAssignedToHearing),
                when(NonDefaultDaysChangedForHearing.class).apply(this::onNonDefaultDaysChangedForHearing),
                when(NonDefaultDaysAssignedToHearing.class).apply(this::onNonDefaultDaysAssignedToHearing),
                when(HearingDaysChangedForHearing.class).apply(this::onHearingDaysChangedForHearing),
                when(HearingDayCourtScheduleUpdated.class).apply(this::onHearingDayCourtScheduleUpdated),
                when(CrownHearingMigratedToCourtschedule.class).apply(this::onCrownHearingMigratedToCourtSchedule),
                when(HearingDaysCancelled.class).apply(this::onHearingDaysCancelledForHearing),
                when(JurisdictionChangedForHearing.class).apply(this::onJurisdictionChangedForHearing),
                when(JudiciaryAssignedToHearing.class).apply(this::onJudiciaryAssignedToHearing),
                when(JudiciaryChangedForHearing.class).apply(this::onJudiciaryChangedForHearing),
                when(JudiciaryRemovedFromHearing.class).apply(this::onJudiciaryRemovedFromHearing),
                when(CourtRoomAssignedToHearing.class).apply(this::onCourtRoomAssignedToHearing),
                when(CourtRoomChangedForHearing.class).apply(this::onCourtRoomChangedForHearing),
                when(CourtRoomRemovedFromHearing.class).apply(this::onCourtRoomRemovedFromHearing),
                when(VideoLinkChangedForHearing.class).apply(this::onVideoLinkChangedForHearing),
                when(VideoLinkDetailsAssignedForHearing.class).apply(this::onVideoLinkAssignedForHearing),
                when(VideoLinkDetailsRemovedForHearing.class).apply(this::onVideoLinkRemovedForHearing),
                when(VideoLinkDetailsChangedForHearing.class).apply(this::onVideoLinkChangedForHearing),
                when(PublicListNoteChangedForHearing.class).apply(this::onPublicListNoteChangedForHearing),
                when(PublicListNoteRemovedFromHearing.class).apply(this::onPublicListNoteRemovedFromHearing),
                when(CourtCentreChangedForHearing.class).apply(this::onCourtCentreChangedForHearing),
                when(HearingAllocatedForListing.class).apply(this::onHearingAllocatedForListing),
                when(HearingAllocatedForListingV2.class).apply(this::onHearingAllocatedForListingV2),
                when(AllocatedHearingUpdatedForListing.class).apply(this::onAllocatedHearingUpdatedForListing),
                when(AllocatedHearingUpdatedForListingV2.class).apply(this::onAllocatedHearingUpdatedForListingV2),
                when(HearingUnallocatedForListing.class).apply(this::onHearingUnallocatedForListing),
                when(NewDefendantDetailsUpdated.class).apply(this::onNewDefendantDetailsUpdated),
                when(OffenceUpdated.class).apply(this::onOffenceUpdated),
                when(OffenceDeleted.class).apply(this::onOffenceDeleted),
                when(OffenceAdded.class).apply(this::onOffenceAdded),
                when(HearingDaysSequenced.class).apply(this::onHearingDaysSequenced),
                when(SequencesResetOnHearingDays.class).apply(this::onSequencesResetOnHearingDays),
                when(CourtApplicationUpdatedForHearing.class).apply(this::onCourtApplicationUpdatedForHearing),
                when(NewDefendantAddedForCourtProceedings.class).apply(this::onNewDefendantAddedForCourtProceedings),
                when(CaseUpdateDefendantProceedingsUpdated.class).apply(this::onCaseUpdateDefendantProceedingsUpdated),
                when(CaseEjected.class).apply(this::onCaseEjected),
                when(ApplicationEjected.class).apply(this::onApplicationEjected),
                when(HearingDaysWithoutCourtCentreCorrected.class).apply(this::onHearingDaysWithoutCourtCentreCorrected),
                when(HearingMarkedAsDuplicate.class).apply(this::onHearingMarkedAsDuplicate),
                when(AddedCasesForHearing.class).apply(this::onAddedCasesForHearing),
                when(HearingDeleted.class).apply(this::onHearingDeleted),
                when(AllocatedHearingDeleted.class).apply(this::onAllocatedHearingDeleted),
                when(UnallocatedHearingDeleted.class).apply(this::onUnallocatedHearingDeleted),
                when(OffencesRemovedFromHearing.class).apply(this::onOffencesRemovedFromHearing),
                when(CasesAddedToHearing.class).apply(this::onCasesAddedToHearing),
                when(AllocatedHearingExtendedForListingV2.class).apply(this::onAllocatedHearingExtendedForListingV2),
                when(AllocatedHearingExtendedForListing.class).apply(this::onAllocatedHearingExtendedForListing),
                when(OffencesRemovedFromExistingAllocatedHearing.class).apply(this::handleOffencesRemovedFromExistingAllocatedHearing),
                when(OffencesRemovedFromExistingUnallocatedHearing.class).apply(this::handleOffencesRemovedFromExistingUnallocatedHearing),
                when(CaseIdentifierUpdated.class).apply(this::onCaseIdentifierUpdated),
                when(HearingPartiallyUpdated.class).apply(this::onHearingPartiallyUpdated),
                when(NewCaseMarkerUpdated.class).apply(this::onNewCaseMarkerUpdated),
                when(DefendantCourtProceedingsUpdatedV2.class).apply(this::onDefendantCourtProceedingsUpdatedV2),
                when(AllocatedHearingExtendedForListingV2.class).apply(this::onAllocatedHearingExtendedForListingV2),
                when(AllocatedHearingExtendedForListing.class).apply(this::onAllocatedHearingExtendedForListing),
                when(CaseRemovedFromGroupCases.class).apply(this::onCaseRemovedFromGroupCases),
                when(HearingsUpdateCompleted.class).apply(this::onHearingsUpdateCompleted),
                when(HearingResultStatusUpdated.class).apply(this::onHearingResultStatusUpdated),
                when(CourtApplicationAddedForHearing.class).apply(this::onCourtApplicationAddedForHearing),
                when(CourtListRestricted.class).apply(this::onCourtListRestricted),
                otherwiseDoNothing());
    }

    private void onDefendantCourtProceedingsUpdatedV2(final DefendantCourtProceedingsUpdatedV2 defendantCourtProceedingsUpdatedV2) {
        updateCurrentHearingEventStateOnCaseAdded(asList(buildListedCase(defendantCourtProceedingsUpdatedV2.getProsecutionCase(), emptyList())));

        if (defendantCourtProceedingsUpdatedV2.getProsecutionCase().getDefendants().stream()
                .map(uk.gov.justice.core.courts.Defendant::getDefendantCaseJudicialResults)
                .filter(Objects::nonNull)
                .flatMap(Collection::stream)
                .anyMatch(judicialResult -> judicialResult.getJudicialResultTypeId().equals(UUID.fromString(SUMMONS_APPROVED_RESULT_TYPE_ID)))) {
            isSummonsApprovedExists = true;
        }

        if (defendantCourtProceedingsUpdatedV2.getProsecutionCase().getDefendants().stream()
                .map(uk.gov.justice.core.courts.Defendant::getDefendantCaseJudicialResults)
                .filter(Objects::nonNull)
                .flatMap(Collection::stream)
                .anyMatch(judicialResult -> judicialResult.getJudicialResultTypeId().equals(UUID.fromString(SUMMONS_REJECTED_RESULT_TYPE_ID)))) {
            isSummonsApprovedExists = false;
        }
    }

    private void onNewCaseMarkerUpdated(final NewCaseMarkerUpdated newCaseMarkerUpdated) {
        this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(this.currentHearingEventState)
                .withListedCases(this.currentHearingEventState.getListedCases().stream()
                        .map(listedCase -> !listedCase.getId().equals(newCaseMarkerUpdated.getCaseId()) ? listedCase :
                                uk.gov.justice.listing.events.ListedCase.listedCase().withValuesFrom(listedCase)
                                        .withMarkers(newCaseMarkerUpdated.getCaseMarkers())
                                        .build())
                        .collect(toList()))
                .build();

    }

    private void onHearingPartiallyUpdated(final HearingPartiallyUpdated hearingPartiallyUpdated) {
        hearingPartiallyUpdated.getProsecutionCases().forEach(prosecutionCase ->
                prosecutionCase.getDefendants().forEach(defendant ->
                        defendant.getOffences().forEach(offence ->
                                this.currentHearingEventState.getListedCases().stream()
                                        .filter(listedCase -> listedCase.getId().equals(prosecutionCase.getCaseId()))
                                        .flatMap(listedCase -> listedCase.getDefendants().stream())
                                        .filter(defendant1 -> defendant1.getId().equals(defendant.getDefendantId()))
                                        .forEach(defendant1 -> defendant1.getOffences().removeIf(offence1 -> offence1.getId().equals(offence.getOffenceId())))
                        ))
        );

        currentHearingEventState.getListedCases().forEach(listedCase -> listedCase.getDefendants().removeIf(defendant -> defendant.getOffences().isEmpty()));
        currentHearingEventState.getListedCases().removeIf(pc -> pc.getDefendants().isEmpty());


        hearingPartiallyUpdated.getProsecutionCases().forEach(prosecutionCase ->
                prosecutionCase.getDefendants().forEach(defendant ->
                        defendant.getOffences().forEach(offence ->
                                prosecutionCaseDefendantOffenceIds.stream()
                                        .filter(listedCase -> listedCase.getId().equals(prosecutionCase.getCaseId()))
                                        .flatMap(listedCase -> listedCase.getDefendants().stream())
                                        .filter(defendant1 -> defendant1.getId().equals(defendant.getDefendantId()))
                                        .forEach(defendant1 -> defendant1.getOffences().removeIf(offence1 -> offence1.getId().equals(offence.getOffenceId())))
                        ))
        );
        prosecutionCaseDefendantOffenceIds.forEach(listedCase -> listedCase.getDefendants().removeIf(defendant -> defendant.getOffences().isEmpty()));
        prosecutionCaseDefendantOffenceIds.removeIf(pc -> pc.getDefendants().isEmpty());
    }

    private void onCaseIdentifierUpdated(final CaseIdentifierUpdated caseIdentifierUpdated) {
        if (nonNull(this.currentHearingEventState) && nonNull(this.currentHearingEventState.getListedCases())) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withListedCases(currentHearingEventState.getListedCases().stream()
                            .map(listedCase -> listedCase.getId().equals(caseIdentifierUpdated.getProsecutionCaseId()) ? uk.gov.justice.listing.events.ListedCase.listedCase().withValuesFrom(listedCase)
                                    .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                            .withValuesFrom(listedCase.getCaseIdentifier())
                                            .withAuthorityId(caseIdentifierUpdated.getProsecutionAuthorityId())
                                            .withAuthorityCode(caseIdentifierUpdated.getProsecutionAuthorityCode())
                                            .build())
                                    .build() : listedCase)
                            .collect(toList()))
                    .build();
        }
    }

    private void handleOffencesRemovedFromExistingUnallocatedHearing(final OffencesRemovedFromExistingUnallocatedHearing offencesRemovedFromExistingUnallocatedHearing) {
        removeOffences(offencesRemovedFromExistingUnallocatedHearing.getOffenceIds());
    }

    private void handleOffencesRemovedFromExistingAllocatedHearing(final OffencesRemovedFromExistingAllocatedHearing offencesRemovedFromExistingAllocatedHearing) {
        removeOffences(offencesRemovedFromExistingAllocatedHearing.getOffenceIds());
    }

    @SuppressWarnings({"squid:S00107", "squid:S3776"})
    public Stream<Object> list(final UUID hearingId, final Type type,
                               final int estimateMinutes, final String estimatedDuration, final List<ListedCase> listedCases,
                               final UUID courtCentreId, final List<JudicialRole> judiciary,
                               final UUID courtRoomId, final String listingDirections,
                               final JurisdictionType jurisdictionType, final String prosecutorDatesToAvoid,
                               final String reportingRestrictionReason,
                               final ZonedDateTime startDate, final LocalDate endDate, final CourtCentreDefaults courtCentreDefaults,
                               final List<CourtApplication> courtApplications, final List<CourtApplicationPartyListingNeeds> courtApplicationPartyListingNeeds,
                               final Optional<String> adjournedFromDate, final Optional<LocalDate> weekCommencingStartDate,
                               final Optional<LocalDate> weekCommencingEndDate, final Optional<Integer> weekCommencingDurationInWeeks,
                               final List<uk.gov.moj.cpp.listing.domain.HearingDay> hearingDays, final List<NonDefaultDay> nonDefaultDays, final List<LocalDate> nonSittingDays,
                               final Boolean isSlotsBooked,
                               final String bookingType,
                               final String priority,
                               final List<String> specialRequirements,
                               final Optional<Boolean> isPossibleDisqualification,
                               final Optional<Boolean> isGroupProceedings,
                               final Optional<Integer> numberOfGroupCases,
                               final PtphDetail ptphDetail) {

        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (notCurrentlyListed()) {
            final CourtCentre defaultCourtCentre = CourtCentre.courtCentre()
                    .withId(courtCentreId)
                    .withRoomId(courtRoomId).build();

            final uk.gov.justice.listing.events.Hearing.Builder builder = uk.gov.justice.listing.events.Hearing.hearing();
            builder.withId(hearingId)
                    .withType(uk.gov.justice.listing.events.Type.type()
                            .withId(type.getId())
                            .withDescription(type.getDescription())
                            .withWelshDescription(type.getWelshDescription())
                            .build())
                    .withAllocated(false)
                    .withAdjournedFromDate(adjournedFromDate.orElse(null))
                    .withJudiciary(judiciary.stream()
                            .map(NewDomainToEventConverter::buildJudicialRole)
                            .collect(toList()))
                    .withListedCases(listedCases.isEmpty() ? null : listedCases.stream()
                            .map(NewDomainToEventConverter::buildListedCase)
                            .collect(toList()))
                    .withListingDirections(listingDirections)
                    .withHearingLanguage(HearingLanguageRule.apply(listedCases, getHearingLanguageNeedsForAllApplicants(courtApplicationPartyListingNeeds)))
                    .withReportingRestrictionReason(reportingRestrictionReason)
                    .withCourtRoomId(defaultCourtCentre.getRoomId())
                    .withCourtCentreId(defaultCourtCentre.getId())
                    .withEstimatedMinutes(estimateMinutes)
                    .withEstimatedDuration(estimatedDuration)
                    .withProsecutorDatesToAvoid(prosecutorDatesToAvoid)
                    .withJurisdictionType(valueFor(jurisdictionType.name()).orElse(null))
                    .withIsSlotsBooked(isSlotsBooked)
                    .withIsGroupProceedings(isGroupProceedings.orElse(null))
                    .withNumberOfGroupCases(numberOfGroupCases.orElse(null))
                    .withCourtCentreDetails(nonNull(courtCentreDefaults) ? CourtCentreDetails.courtCentreDetails()
                            .withDefaultDuration(courtCentreDefaults.getDefaultDuration())
                            .withId(courtCentreDefaults.getCourtCentreId())
                            .withDefaultStartTime(courtCentreDefaults.getDefaultStartTime())
                            .build() : null);

            if (nonNull(ptphDetail)) {
                builder.withTier(ptphDetail.getTier())
                        .withListType(ptphDetail.getListType())
                        .withKeyReason(ptphDetail.getKeyReason());
            }

            builder.withCourtApplications(courtApplications.stream()
                    .map(NewDomainToEventConverter::buildCourtApplications)
                    .collect((toList())));

            if (nonNull(startDate)) {
                builder.withStartDate(startDate.toLocalDate());
                builder.withNonDefaultDays(NewDomainToEventConverter.convertNonDefaultDaysDomainToEvent(nonDefaultDays));
                builder.withEndDate(endDate);
                builder.withNonSittingDays(nonSittingDays);
                builder.withHearingDays(NewDomainToEventConverter.convertHearingDaysDomainToEvent(hearingDays));
            } else {
                builder.withHearingDays(emptyList());
                builder.withNonDefaultDays(emptyList());
                builder.withNonSittingDays(emptyList());
                builder.withWeekCommencingDurationInWeeks(weekCommencingDurationInWeeks.orElse(null))
                        .withWeekCommencingStartDate(weekCommencingStartDate.orElse(null))
                        .withWeekCommencingEndDate(weekCommencingEndDate.orElse(null));
            }

            builder.withBookingType(bookingType);
            builder.withPriority(priority);
            builder.withSpecialRequirements(specialRequirements);

            isPossibleDisqualification.ifPresent(builder::withIsPossibleDisqualification);
            final Stream<Object> hearingListedEvents = apply(Stream.of(hearingListed()
                    .withHearing(builder.build())
                    .build()));
            if (weekCommencingStartDate.isPresent()) {
                return concat(hearingListedEvents, emitYouthCourtListRestrictions(weekCommencingStartDate.get()));
            }
            return hearingListedEvents;
        } else {
            LOGGER.error("Cannot list hearing with id {} as it has already been listed", hearingId);
            return Stream.empty();
        }
    }

    @SuppressWarnings({"squid:S00107"})
    public Stream<Object> listUnscheduled(final UUID hearingId,
                                          final Type type,
                                          final List<ListedCase> listedCases,
                                          final UUID courtCentreId,
                                          final List<JudicialRole> judiciary,
                                          final UUID courtRoomId,
                                          final String listingDirections,
                                          final JurisdictionType jurisdictionType,
                                          final String prosecutorDatesToAvoid,
                                          final String reportingRestrictionReason,
                                          final ZonedDateTime startDate,
                                          final LocalDate endDate,
                                          final CourtCentreDefaults courtCentreDefaults,
                                          final List<CourtApplication> courtApplications,
                                          final List<CourtApplicationPartyListingNeeds> courtApplicationPartyListingNeeds,
                                          final Integer hearingTypeDuration,
                                          final Optional<LocalDate> weekCommencingStartDate,
                                          final Optional<LocalDate> weekCommencingEndDate,
                                          final Optional<Integer> weekCommencingDurationInWeeks,
                                          final TypeOfList typeOfList,
                                          final PtphDetail ptphDetail) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        final CourtCentre courtCentre = CourtCentre.courtCentre().withId(courtCentreId).withRoomId(courtRoomId).build();

        final ZonedDateTime newStartDate = startDate != null ? startDate : ZonedDateTime.now();

        final LocalDate localStartDate = newStartDate.toLocalDate();

        final List<uk.gov.justice.listing.events.NonDefaultDay> newNonDefaultDays = calculateNewNonDefaultDaysForUnscheduled(
                hearingTypeDuration, newStartDate, courtCentreDefaults.getDefaultStartTime(), courtCentre);

        final CourtCentre defaultCourtCentre = CourtCentre.courtCentre()
                .withId(courtCentreId)
                .withRoomId(courtRoomId).build();


        final Stream<Object> unscheduledHearingListedEvents = apply(Stream.of(hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type()
                                .withId(type.getId())
                                .withDescription(type.getDescription())
                                .withWelshDescription(type.getWelshDescription())
                                .build())
                        .withAllocated(false)
                        .withUnscheduled(true)
                        .withEstimatedMinutes(hearingTypeDuration)
                        .withTypeOfList(typeOfList)
                        .withJudiciary(judiciary.stream()
                                .map(NewDomainToEventConverter::buildJudicialRole)
                                .collect(toList()))
                        .withListedCases(listedCases.isEmpty() ? null : listedCases.stream()
                                .map(NewDomainToEventConverter::buildListedCase)
                                .collect(toList()))
                        .withListingDirections(listingDirections)
                        .withHearingLanguage(HearingLanguageRule.apply(listedCases, getHearingLanguageNeedsForAllApplicants(courtApplicationPartyListingNeeds)))
                        .withReportingRestrictionReason(reportingRestrictionReason)
                        .withCourtRoomId(defaultCourtCentre.getRoomId())
                        .withCourtCentreId(defaultCourtCentre.getId())
                        .withProsecutorDatesToAvoid(prosecutorDatesToAvoid)
                        .withJurisdictionType(valueFor(jurisdictionType.name()).orElse(null))
                        .withStartDate(startDate != null ? startDate.toLocalDate() : null)
                        .withEndDate(endDate)
                        .withNonDefaultDays(newNonDefaultDays)
                        .withNonSittingDays(emptyList())
                        .withHearingDays(calculate(localStartDate, endDate, emptyList(), convertEventToDomain(newNonDefaultDays), courtCentreDefaults.getDefaultStartTime(), hearingTypeDuration, defaultCourtCentre))
                        .withCourtApplications(courtApplications.stream()
                                .map(NewDomainToEventConverter::buildCourtApplications)
                                .collect((toList())))
                        .withWeekCommencingDurationInWeeks(weekCommencingDurationInWeeks.orElse(null))
                        .withWeekCommencingStartDate(weekCommencingStartDate.orElse(null))
                        .withWeekCommencingEndDate(weekCommencingEndDate.orElse(null))
                        .withTier(nonNull(ptphDetail) ? ptphDetail.getTier() : null)
                        .withListType(nonNull(ptphDetail) ? ptphDetail.getListType() : null)
                        .withKeyReason(nonNull(ptphDetail) ? ptphDetail.getKeyReason() : null)
                        .build())
                .build()));
        if (isNull(startDate) && weekCommencingStartDate.isPresent()) {
            return concat(unscheduledHearingListedEvents, emitYouthCourtListRestrictions(weekCommencingStartDate.get()));
        }
        return unscheduledHearingListedEvents;
    }

    @SuppressWarnings("squid:S3358")
    private List<uk.gov.justice.listing.events.NonDefaultDay> generateNewNonDefaultDays(final int estimateMinutes,
                                                                                        final ZonedDateTime startDate,
                                                                                        final Integer hearingTypeDuration,
                                                                                        final List<NonDefaultDay> nonDefaultDays,
                                                                                        final UUID courtCentreId,
                                                                                        final UUID courtRoomId) {
        final List<uk.gov.justice.listing.events.NonDefaultDay> newList = new ArrayList<>();
        if (nonDefaultDays.isEmpty()) {
            newList.addAll(ImmutableList.of(uk.gov.justice.listing.events.NonDefaultDay.nonDefaultDay()
                    .withCourtCentreId(ofNullable(courtCentreId).map(UUID::toString).orElse(null))
                    .withRoomId(ofNullable(courtRoomId).map(UUID::toString).orElse(null))
                    .withDuration(estimateMinutes > 0 ? estimateMinutes : getAdjustedDuration(hearingTypeDuration))
                    .withStartTime(startDate)
                    .build()));
        } else {
            nonDefaultDays.forEach(ndd ->
                    newList.add(uk.gov.justice.listing.events.NonDefaultDay.nonDefaultDay()
                            .withCourtScheduleId(ndd.getCourtScheduleId().orElse(null))
                            .withOucode(ndd.getOucode().orElse(null))
                            .withSession(ndd.getSession().orElse(null))
                            .withDuration(estimateMinutes > 0 ? ndd.getDuration().get() : getAdjustedDuration(hearingTypeDuration))
                            .withCourtRoomId(ndd.getCourtRoomId().orElse(null))
                            .withStartTime(ndd.getStartTime())
                            .withRoomId(ndd.getRoomId().orElse(null))
                            .withCourtCentreId(ndd.getCourtCentreId().orElse(null))
                            .build())
            );

        }

        return newList;
    }

    private List<NonDefaultDay> convertEventToDomain(final List<uk.gov.justice.listing.events.NonDefaultDay> eventNonDefaults) {
        return eventNonDefaults.stream().map(this::getDomainNonDefaultDay).collect(toList());
    }

    private NonDefaultDay getDomainNonDefaultDay(final uk.gov.justice.listing.events.NonDefaultDay eventNonDefault) {
        final NonDefaultDay.Builder builder = NonDefaultDay.nonDefaultDay();
        if (nonNull(eventNonDefault.getStartTime())) {
            builder.withStartTime(eventNonDefault.getStartTime());
        }
        if (nonNull(eventNonDefault.getDuration())) {
            builder.withDuration(ofNullable(eventNonDefault.getDuration()));
        }
        if (nonNull(eventNonDefault.getSession())) {
            builder.withSession(ofNullable(eventNonDefault.getSession()));
        }
        if (nonNull(eventNonDefault.getOucode())) {
            builder.withOucode(ofNullable(eventNonDefault.getOucode()));
        }
        if (nonNull(eventNonDefault.getCourtScheduleId())) {
            builder.withCourtScheduleId(ofNullable(eventNonDefault.getCourtScheduleId()));
        }
        if (nonNull(eventNonDefault.getCourtRoomId())) {
            builder.withCourtRoomId(ofNullable(eventNonDefault.getCourtRoomId()));
        }
        builder.withCourtCentreId(ofNullable(eventNonDefault.getCourtCentreId()));
        builder.withRoomId(ofNullable(eventNonDefault.getRoomId()));
        return builder.build();
    }

    public Stream<Object> changeJurisdictionType(final JurisdictionType jurisdictionType, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (notCurrentlyAssigned(this.jurisdictionType)) {
            LOGGER.error("JurisdictionType for hearing with id {} is not assigned. Should have been assigned when first listed", hearingId);
            return Stream.empty();
        }

        if (hasChanged(this.jurisdictionType, jurisdictionType)) {
            return apply(Stream.of(JurisdictionChangedForHearing.jurisdictionChangedForHearing()
                    .withJurisdictionType(valueFor(jurisdictionType.toString())
                            .orElseThrow(IllegalArgumentException::new))
                    .withHearingId(hearingId)
                    .build()));
        } else {
            LOGGER.info("Incoming JurisdictionType {} is the same as current type {} for hearing with id {} - Ignore", jurisdictionType, this.jurisdictionType, hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> assignPublicListNote(final String publicListNote, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (isNotEmpty(this.publicListNote) && isBlank(publicListNote)) {
            return apply(Stream.of(PublicListNoteRemovedFromHearing.publicListNoteRemovedFromHearing()
                    .withHearingId(hearingId)
                    .build()));
        }

        if (hasChanged(publicListNote, this.publicListNote)) {
            return apply(Stream.of(PublicListNoteChangedForHearing.publicListNoteChangedForHearing()
                    .withPublicListNote(publicListNote)
                    .withHearingId(hearingId)
                    .build()));
        }

        return Stream.empty();

    }

    public Stream<Object> assignVideoLink(final boolean hasVideoLink, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (hasChanged(hasVideoLink, this.hasVideoLink)) {
            return apply(Stream.of(VideoLinkChangedForHearing.videoLinkChangedForHearing()
                    .withHasVideoLink(hasVideoLink)
                    .withHearingId(hearingId)
                    .build()));
        }

        return Stream.empty();

    }

    public Stream<Object> saveChanges(final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }
        return apply(Stream.of(HearingChangesSaved.hearingChangesSaved()
                .withHearingId(hearingId).build()));
    }

    public Stream<Object> changeType(final Type type, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (notCurrentlyAssigned(this.type)) {
            LOGGER.error("Type for hearing with id {} is not assigned. Should have been assigned when first listed", hearingId);
            return Stream.empty();
        }

        if (hasChanged(this.type, type)) {
            return apply(Stream.of(typeChangedForHearing()
                    .withType(uk.gov.justice.listing.events.Type.type()
                            .withId(type.getId())
                            .withWelshDescription(type.getWelshDescription())
                            .withDescription(type.getDescription()).build())
                    .withHearingId(hearingId)
                    .build()));
        } else {
            LOGGER.info("Incoming type {} is the same as current type {} for hearing with id {} - Ignore", type, this.type, hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> changeStartDate(final LocalDate startDate, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (hasChanged(this.startDate, startDate)) {
            final Stream<Object> startDateEvents = apply(Stream.of(startDateChangedForHearing()
                    .withStartDate(startDate.toString())
                    .withHearingId(hearingId)
                    .build()));

            if (canAllocate() || isAllocated()) {
                return concat(startDateEvents, emitYouthCourtListRestrictions(startDate));
            }
            return startDateEvents;
        } else {
            LOGGER.info("Incoming start date {} is the same as current start date {} for hearing with id {} - Ignore", startDate, this.startDate, hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> changeWeekCommencingDate(final LocalDate weekCommencingStartDate, final LocalDate weekCommencingEndDate, final Integer weekCommencingDurationInWeeks, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (hasChanged(this.weekCommencingStartDate, weekCommencingStartDate) || hasChanged(this.weekCommencingEndDate, weekCommencingEndDate)) {

            final Stream<Object> weekCommencingEvents = apply(Stream.of(weekCommencingDateChangedForHearing()
                    .withWeekCommencingStartDate(weekCommencingStartDate.toString())
                    .withWeekCommencingEndDate(weekCommencingEndDate.toString())
                    .withWeekCommencingDurationInWeeks(weekCommencingDurationInWeeks)
                    .withHearingId(hearingId)
                    .build()));

            return concat(weekCommencingEvents, emitYouthCourtListRestrictions(weekCommencingStartDate));

        } else {
            LOGGER.info("Incoming week commencing date {} is the same as current week commencing date {} for hearing with id {} - Ignore", this.weekCommencingStartDate, this.weekCommencingEndDate, hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> changeEndDate(final LocalDate endDate, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (hasChanged(this.endDate, endDate)) {
            return apply(Stream.of(endDateChangedForHearing()
                    .withEndDate(endDate.toString())
                    .withHearingId(hearingId)
                    .build()));
        } else {
            LOGGER.info("Incoming end date {} is the same as current end date {} for hearing with id {} - Ignore", endDate, this.endDate, hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> removeEndDate(final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (currentlyAssigned(this.endDate)) {
            return apply(Stream.of(endDateRemovedFromHearing()
                    .withHearingId(hearingId)
                    .build()));
        } else {
            LOGGER.info("No end date is currently assigned for hearing with id {} so cannot be removed - Ignore", hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> changeHearingLanguage(final HearingLanguage hearingLanguage, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (notCurrentlyAssigned(this.hearingLanguage)) {
            LOGGER.error("HearingLanguage' for hearing with id {} is not assigned. Should have been assigned when first listed", hearingId);
            return Stream.empty();
        }

        if (hasChanged(this.hearingLanguage, hearingLanguage)) {
            return apply(Stream.of(HearingLanguageChangedForHearing.hearingLanguageChangedForHearing()
                    .withHearingLanguage(uk.gov.justice.core.courts.HearingLanguage.valueOf(hearingLanguage.toString()))
                    .withHearingId(hearingId)
                    .build()));
        } else {
            LOGGER.info("Incoming hearingLanguage {} is the same as current hearingLanguage {} for hearing with id {} - Ignore", hearingLanguage, this.hearingLanguage, hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> assignNonDefaultDays(final List<uk.gov.moj.cpp.listing.domain.NonDefaultDay> nonDefaultDays, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (notCurrentlyAssigned(this.nonDefaultDays) || this.nonDefaultDays.isEmpty()) {
            return apply(Stream.of(NonDefaultDaysAssignedToHearing.nonDefaultDaysAssignedToHearing()
                    .withNonDefaultDays(convertNonDefaultDaysToEvents(nonDefaultDays))
                    .withHearingId(hearingId)
                    .withIsPublicEvent(false)
                    .build()));
        } else if (hasChanged(this.nonDefaultDays, nonDefaultDays)) {
            return apply(Stream.of(nonDefaultDaysChangedForHearing()
                    .withNonDefaultDays(convertNonDefaultDaysToEvents(nonDefaultDays))
                    .withHearingId(hearingId)
                    .withIsPublicEvent(false)
                    .build()
            ));
        } else {
            LOGGER.info("Incoming nonDefaultDays {} is the same as current nonDefaultDays {} for hearing with id {} - Ignore", nonDefaultDays, this.nonDefaultDays, hearingId);
            return Stream.empty();
        }
    }


    public Stream<Object> assignNonSittingDays(final List<LocalDate> nonSittingDays, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (isEmpty(nonSittingDays) && isEmpty(this.nonSittingDays)) {
            return Stream.empty();
        }

        if (notCurrentlyAssigned(this.nonSittingDays) || this.nonSittingDays.isEmpty()) {
            return apply(Stream.of(nonSittingDaysAssignedToHearing()
                    .withNonSittingDays(nonSittingDays)
                    .withHearingId(hearingId)
                    .build()));
        } else if (hasChanged(this.nonSittingDays, nonSittingDays)) {
            return apply(Stream.of(nonSittingDaysChangedForHearing()
                    .withNonSittingDays(nonSittingDays)
                    .withHearingId(hearingId)
                    .build()
            ));
        } else {
            LOGGER.info("Incoming nonSittingDays {} is the same as current nonSittingDays {} for hearing with id {} - Ignore", nonSittingDays, this.nonSittingDays, hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> updateJudiciary(final List<uk.gov.moj.cpp.listing.domain.JudicialRole> judiciary, final UUID hearingId,
                                          final String judiciaryAssignmentSource, final List<uk.gov.moj.cpp.listing.domain.HearingDay> newHearingDays,
                                          final boolean isJudiciaryFromCourtSchedule) {

        // need to revisit when we do judiciary assignment for CROWN
        // Judiciary filled from the court scheduler (user cleared it) is applied like a session change: AUTO, even over MANUAL
        if (MAGISTRATES.equals(this.jurisdictionType) && (isJudiciaryFromCourtSchedule || hasCourtSessionChanged(newHearingDays))) {
            return assignJudiciaryOnCourtSessionChange(judiciary, hearingId);
        }
        return assignJudiciary(judiciary, hearingId, judiciaryAssignmentSource);
    }

    public Stream<Object> assignJudiciary(final List<uk.gov.moj.cpp.listing.domain.JudicialRole> judiciary, final UUID hearingId, final String judiciaryAssignmentSource) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }
        // Empty judiciary always clears the hearing (source resets to AUTO), even if it was manually assigned
        if (isEmpty(judiciary)) {
            return removeJudiciary(hearingId);
        }
        if (!isEligibleToAutoAssignJudiciary(judiciaryAssignmentSource)) {
            LOGGER.info("Judiciary for hearing with id {} was manually assigned - ignoring auto update", hearingId);
            return Stream.empty();
        }
        if (notCurrentlyAssigned(this.judiciary) || this.judiciary.isEmpty()) {
            return apply(Stream.of(JudiciaryAssignedToHearing.judiciaryAssignedToHearing()
                    .withJudiciary(convertToEvents(judiciary))
                    .withHearingId(hearingId)
                    .withJudiciaryAssignmentSource(JudiciaryAssignmentSource.valueFor(judiciaryAssignmentSource).orElse(null))
                    .build()));
        } else if (hasChanged(this.judiciary, judiciary)) {
            return apply(Stream.of(JudiciaryChangedForHearing.judiciaryChangedForHearing()
                    .withJudiciary(convertToEvents(judiciary))
                    .withHearingId(hearingId)
                    .withJudiciaryAssignmentSource(JudiciaryAssignmentSource.valueFor(judiciaryAssignmentSource).orElse(null))
                    .build()));
        } else {
            LOGGER.info("Incoming judiciary {} is the same as current judiciary {} for hearing with id {} - Ignore", judiciary, this.judiciary, hearingId);
            return Stream.empty();
        }
    }



    private boolean hasCourtSessionChanged(final List<uk.gov.moj.cpp.listing.domain.HearingDay> newHearingDays) {
        if (isEmpty(newHearingDays)) {
            return false;
        }
        // Cancelled days are ignored on both sides - cancelling a day is not a reallocation
        final Set<UUID> incomingCourtScheduleIds = newHearingDays.stream()
                .filter(hearingDay -> !hearingDay.getIsCancelled().orElse(false))
                .map(hearingDay -> hearingDay.getCourtScheduleId().orElse(null))
                .filter(Objects::nonNull)
                .collect(toSet());
        final Set<UUID> currentCourtScheduleIds = isEmpty(this.hearingDays) ? emptySet() : this.hearingDays.stream()
                .filter(hearingDay -> !hearingDay.isCancelled())
                .map(HearingDay::getCourtScheduleId)
                .filter(Objects::nonNull)
                .collect(toSet());
        // A first allocation (no current court session) is not a reallocation
        if (currentCourtScheduleIds.isEmpty() || incomingCourtScheduleIds.isEmpty()) {
            return false;
        }
        // Only removing days (shorten) or only adding days (extend) is not a reallocation - a session must be both left and joined
        final boolean courtSessionLeft = !incomingCourtScheduleIds.containsAll(currentCourtScheduleIds);
        final boolean courtSessionJoined = !currentCourtScheduleIds.containsAll(incomingCourtScheduleIds);
        return courtSessionLeft && courtSessionJoined;
    }

    private Stream<Object> assignJudiciaryOnCourtSessionChange(final List<uk.gov.moj.cpp.listing.domain.JudicialRole> judiciary, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }
        if (isEmpty(judiciary)) {
            return removeJudiciary(hearingId);
        }
        if (!isManuallyAssigned(getJudiciaryAssignmentSource())) {
            return assignJudiciary(judiciary, hearingId, JudiciaryAssignmentSource.AUTO.toString());
        }
        LOGGER.info("Court session judiciary applied to manually assigned hearing with id {} - resetting judiciary to AUTO", hearingId);
        // Always emit, even if the judiciary is unchanged, so the assignment source flips MANUAL -> AUTO
        return apply(Stream.of(JudiciaryChangedForHearing.judiciaryChangedForHearing()
                .withJudiciary(convertToEvents(judiciary))
                .withHearingId(hearingId)
                .withJudiciaryAssignmentSource(JudiciaryAssignmentSource.AUTO)
                .build()));
    }

    private boolean isEligibleToAutoAssignJudiciary(final String judiciaryAssignmentSource) {
        return !isManuallyAssigned(getJudiciaryAssignmentSource()) || isManuallyAssigned(judiciaryAssignmentSource);
    }

    private boolean isManuallyAssigned(final String judiciaryAssignmentSource) {
        return JudiciaryAssignmentSource.MANUAL.toString().equals(judiciaryAssignmentSource);
    }

    public Stream<Object> removeJudiciary(final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (currentlyAssigned(this.judiciary) && !this.judiciary.isEmpty()) {
            return apply(Stream.of(JudiciaryRemovedFromHearing.judiciaryRemovedFromHearing()
                    .withHearingId(hearingId)
                    .build()));
        } else {
            LOGGER.info("No judiciary is currently assigned for hearing with id {} so cannot be removed - Ignore", hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> changeCourtCentre(final UUID courtCentreId, final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (notCurrentlyAssigned(this.courtCentreId)) {
            LOGGER.error("Court centre' for hearing with id {} is not assigned. Should have been assigned when first listed", hearingId);
            return Stream.empty();
        } else if (hasChanged(this.courtCentreId, courtCentreId)) {
            return apply(Stream.of(CourtCentreChangedForHearing.courtCentreChangedForHearing()
                    .withCourtCentreId(courtCentreId)
                    .withHearingId(hearingId)
                    .build()));
        } else {
            LOGGER.info("Incoming court centre id {}  is the same as current court room id {} for hearing with id {} - Ignore", courtCentreId, this.courtCentreId, hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> assignCourtRoom(final UUID courtRoomId, final UUID hearingId, Optional<String> panel) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (notCurrentlyAssigned(this.courtRoomId)) {
            final SequencesResetOnHearingDays sequencesResetOnHearingDaysEvent = createSequencesResetOnHearingDaysEvent(hearingId);
            final Stream<Object> appliedCourtRoomEvent = apply(Stream.of(CourtRoomAssignedToHearing.courtRoomAssignedToHearing()
                    .withCourtRoomId(courtRoomId)
                    .withHearingId(hearingId).withPanel(panel.orElse(null))
                    .build()));
            return concat(appliedCourtRoomEvent, apply(Stream.of(sequencesResetOnHearingDaysEvent)));
        } else if (hasChanged(this.courtRoomId, courtRoomId)) {
            final SequencesResetOnHearingDays sequencesResetOnHearingDaysEvent = createSequencesResetOnHearingDaysEvent(hearingId);
            final Stream<Object> appliedCourtRoomEvent = apply(Stream.of(courtRoomChangedForHearing()
                    .withCourtRoomId(courtRoomId)
                    .withHearingId(hearingId).withPanel(panel.orElse(null))
                    .build()));
            return concat(appliedCourtRoomEvent, apply(Stream.of(sequencesResetOnHearingDaysEvent)));
        } else {
            LOGGER.info("Incoming court room id {} is the same as current court room id {} for hearing with id {} - Ignore", courtRoomId, this.courtRoomId, hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> removeCourtRoom(final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (currentlyAssigned(this.courtRoomId)) {
            final SequencesResetOnHearingDays sequencesResetOnHearingDaysEvent = createSequencesResetOnHearingDaysEvent(hearingId);
            final Stream<Object> appliedCourtRoomEvent = apply(Stream.of(CourtRoomRemovedFromHearing.courtRoomRemovedFromHearing()
                    .withHearingId(hearingId)
                    .build()));

            if (JurisdictionType.CROWN.equals(this.jurisdictionType) && !this.resulted && !this.startDate.isBefore(LocalDate.now())) {
                var hearingUnallocatedCourtroomRemovedEvent  = apply(Stream.of(hearingUnallocatedCourtroomRemoved()
                        .withHearingId(hearingId)
                        .withEstimatedMinutes(this.estimatedMinutes)
                        .build()));
                return concat(hearingUnallocatedCourtroomRemovedEvent, concat(appliedCourtRoomEvent, apply(Stream.of(sequencesResetOnHearingDaysEvent))));
            } else {
                return concat(appliedCourtRoomEvent, apply(Stream.of(sequencesResetOnHearingDaysEvent)));
            }
        } else {
            LOGGER.info("No court room is currently assigned for hearing with id {} so cannot be removed - Ignore", hearingId);
            return Stream.empty();
        }
    }

    //Remove as it's not in use. Tests need to be updated to use assignHearingDaysV2
    public Stream<Object> assignHearingDays(final LocalDate startDate, final LocalDate endDate, final List<LocalDate> nonSittingDays, final List<NonDefaultDay> nonDefaultDays, final LocalTime defaultStartTime, final Integer defaultDuration, final UUID hearingId, final CourtCentre defaultCourtCentre) {
        if (this.duplicate) {
            return Stream.empty();
        }

        if (notCurrentlyAssigned(this.hearingDays)) {
            LOGGER.error(HEARING_DAYS_NOT_ASSIGNED, hearingId);
            return Stream.empty();
        }

        final List<uk.gov.justice.listing.events.HearingDay> hearingDaysChangedForHearing
                = calculate(startDate, endDate, nonSittingDays, nonDefaultDays, defaultStartTime, defaultDuration, defaultCourtCentre);

        if (!this.hearingDays.isEmpty()) {
            final Map<ZonedDateTime, HearingDay> existingHearingDays = this.hearingDays.stream()
                    .filter(hd -> hd.getStartTime() != null)
                    .collect(toMap(HearingDay::getStartTime, hearingDay -> hearingDay, (hd1, hd2) -> hd2));
            final List<uk.gov.justice.listing.events.HearingDay> newHearingDaysWithExistingSequences =
                    mergeHearingDaySequences(hearingDaysChangedForHearing, existingHearingDays);

            return apply(Stream.of(hearingDaysChangedForHearing()
                    .withHearingDays(newHearingDaysWithExistingSequences)
                    .withHearingId(hearingId)
                    .build()));
        }
        return apply(Stream.of(hearingDaysChangedForHearing()
                .withHearingDays(hearingDaysChangedForHearing)
                .withHearingId(hearingId)
                .build()));

    }

    public Stream<Object> assignHearingDaysV2(final UUID hearingId, final List<uk.gov.moj.cpp.listing.domain.HearingDay> updatedHearingDays, final UUID oldParentCourtRoom, final UUID newParentCourtRoom, final uk.gov.justice.core.courts.JurisdictionType newJurisdictionType, List<LocalDate> daysOfNonDefaultDays) {
        if (this.duplicate) {
            return Stream.empty();
        }

        if (notCurrentlyAssigned(this.hearingDays)) {
            LOGGER.error(HEARING_DAYS_NOT_ASSIGNED, hearingId);
            return Stream.empty();
        }

        final List<uk.gov.justice.listing.events.HearingDay> hearingDaysChangedForHearing = NewDomainToEventConverter.convertHearingDaysDomainToEvent(updatedHearingDays);

        if (!this.hearingDays.isEmpty()) {
            final Map<ZonedDateTime, HearingDay> existingHearingDays = this.hearingDays.stream()
                    .filter(hd -> hd.getStartTime() != null)
                    .collect(toMap(HearingDay::getStartTime, hearingDay -> hearingDay, (hd1, hd2) -> hd2));

            List<uk.gov.justice.listing.events.HearingDay> newHearingDaysWithExistingInfo =
                    mergeHearingDaySequences(hearingDaysChangedForHearing, existingHearingDays);

            /** We are trying to preserve old room info only if there is no change in parent courtRoom */
            if (CROWN.equals(newJurisdictionType) && newParentCourtRoom != null && newParentCourtRoom.equals(oldParentCourtRoom)) {
                final Map<LocalDate, HearingDay> existingHearingDaysWithChangedRooms = this.hearingDays.stream()
                        .filter(hd -> hd.getCourtRoomId() != null) // we do not want to preserve any null courtroom
                        .filter(hd -> !newParentCourtRoom.equals(hd.getCourtRoomId())) // The courtRoom on the parent is not the same as the one on this day
                        .filter(hd -> !daysOfNonDefaultDays.contains(hd.getHearingDate())) // if we are right now changing this room
                        .filter(hd -> hd.getHearingDate() != null) // skip unallocated days with no hearing date
                        .collect(toMap(HearingDay::getHearingDate, hearingDay -> hearingDay, (hd1, hd2) -> hd2));

               newHearingDaysWithExistingInfo = mergePreviouslyChangedCourtRooms(newHearingDaysWithExistingInfo, existingHearingDaysWithChangedRooms);
            }

            return apply(Stream.of(hearingDaysChangedForHearing()
                    .withHearingDays(newHearingDaysWithExistingInfo)
                    .withHearingId(hearingId)
                    .build()));
        }
        return apply(Stream.of(hearingDaysChangedForHearing()
                .withHearingDays(hearingDaysChangedForHearing)
                .withHearingId(hearingId)
                .build()));

    }

    /**
     * Change the courtroom of SELECTED days of a multiday CROWN or MAGISTRATES hearing. {@code changedDays} carries only the
     * days being changed; every other day is preserved verbatim from aggregate state. Emits the same event set
     * as today's update flow so downstream public events fire identically:
     * hearing-days-changed-for-hearing (full merged day set), allocation events, hearing-day-court-schedule-updated.
     */
    public Stream<Object> changeCourtRoomForMultidayHearing(final UUID hearingId,
            final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays,
            final List<HearingDayCourtSchedule> changedSchedules,
            final Boolean sendNotificationToParties) {
        return changeCourtRoomForMultidayHearing(hearingId, changedDays, changedSchedules, emptyList(), sendNotificationToParties);
    }

    /**
     * Multi-day courtroom change with mixed day types. {@code changedDays} are the days already
     * (re)booked in courtscheduler by COMMAND_API - every virtual day, plus any REAL day whose
     * courtScheduleId changed (SPRDT-1225) - merged into hearingDays with their court schedules
     * updated. {@code changedNonDefaultDays} are the REAL days (virtual false/absent): each is merged
     * by date into the aggregate's nonDefaultDays and persisted via NonDefaultDaysAssignedToHearing /
     * NonDefaultDaysChangedForHearing; a real day NOT pre-booked into {@code changedDays} derives its
     * hearing-day change here without any booking. At least one list is non-empty.
     */
    public Stream<Object> changeCourtRoomForMultidayHearing(final UUID hearingId,
            final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays,
            final List<HearingDayCourtSchedule> changedSchedules,
            final List<uk.gov.moj.cpp.listing.domain.NonDefaultDay> changedNonDefaultDays,
            final Boolean sendNotificationToParties) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        final boolean hasChangedDays = isNotEmpty(changedDays);
        final boolean hasChangedNonDefaultDays = isNotEmpty(changedNonDefaultDays);
        if (!hasChangedDays && !hasChangedNonDefaultDays) {
            return Stream.empty();
        }

        // EVERY submitted day - virtual or real - moves its hearing day to the new room. Days in
        // changedDays arrive pre-booked (new courtScheduleId + session isDraft): all virtual days, plus
        // real days whose schedule changed (SPRDT-1225 - COMMAND_API rebooks those in courtscheduler so
        // the old session pays its duration back). A real day pre-booked that way is ALSO present in
        // changedNonDefaultDays for nonDefaultDay persistence, so it must not derive a SECOND
        // hearing-day change here - the date filter below keeps exactly one change per date, preferring
        // the pre-booked entry. Real days keeping their schedule derive their hearing-day change from
        // the nonDefaultDay (no booking). Fields the change doesn't own (isDraft when absent,
        // isCancelled) are preserved from the existing day inside the merge.
        final List<uk.gov.moj.cpp.listing.domain.HearingDay> allChangedDays = new ArrayList<>(changedDays);
        if (hasChangedNonDefaultDays) {
            final Set<LocalDate> preBookedDates = changedDays.stream()
                    .map(uk.gov.moj.cpp.listing.domain.HearingDay::getHearingDate)
                    .collect(toSet());
            changedNonDefaultDays.stream()
                    .filter(realDay -> !preBookedDates.contains(realDay.getStartTime().toLocalDate()))
                    .forEach(realDay -> allChangedDays.add(toHearingDayChange(realDay)));
        }
        final Stream<Object> hearingDayEvents = raiseChangedHearingDayEvents(hearingId, allChangedDays, changedSchedules);

        // Real days (virtual false/absent) are additionally persisted as nonDefaultDays. Merge by date
        // so untouched nonDefaultDays are preserved and existing record fields survive the change.
        final Stream<Object> nonDefaultDayEvents = hasChangedNonDefaultDays
                ? assignNonDefaultDays(mergeNonDefaultDaysByDate(this.nonDefaultDays, changedNonDefaultDays), hearingId)
                : Stream.empty();

        // A courtroom change is by definition notification-relevant -> isNotificationRelatedAllocatedFieldsUpdated = TRUE.
        // Use the aggregate's own held cases explicitly; never an empty list.
        final Stream<Object> allocationEvents = getAllocationEvents(this.prosecutionCaseDefendantOffenceIds,
                empty(), sendNotificationToParties, TRUE, null);

        return Stream.of(hearingDayEvents, nonDefaultDayEvents, allocationEvents).flatMap(events -> events);
    }

    /**
     * Builds the hearing-day-change + court-schedule-updated events for the VIRTUAL (already booked) days.
     * The chosen target day per changed date is replaced by the changed day EXACTLY once; every other day --
     * including a same-date sibling -- is converted verbatim from aggregate state.
     */
    private Stream<Object> raiseChangedHearingDayEvents(final UUID hearingId,
            final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays,
            final List<HearingDayCourtSchedule> changedSchedules) {
        final Map<LocalDate, uk.gov.moj.cpp.listing.domain.HearingDay> changedByDate = changedDays.stream()
                .collect(toMap(uk.gov.moj.cpp.listing.domain.HearingDay::getHearingDate, day -> day));

        // Pick, per changed date, the ONE existing aggregate day the change replaces. Aggregate state can
        // legitimately hold two days on the same calendar date (e.g. a cancelled day + its re-listed
        // replacement -- the aggregate elsewhere keys by startTime precisely to tolerate this), so a plain
        // date-keyed getOrDefault would map BOTH rows onto the single changed day, emitting it twice and
        // silently dropping the other. Prefer the non-cancelled day as the target; if none is non-cancelled,
        // fall back to the first day encountered for that date.
        final Map<LocalDate, HearingDay> replacementTargetByDate = new LinkedHashMap<>();
        for (final HearingDay existing : this.hearingDays) {
            final LocalDate date = existing.getHearingDate();
            if (!changedByDate.containsKey(date)) {
                continue;
            }
            final HearingDay currentTarget = replacementTargetByDate.get(date);
            if (currentTarget == null
                    || (Boolean.TRUE.equals(currentTarget.isCancelled()) && !Boolean.TRUE.equals(existing.isCancelled()))) {
                replacementTargetByDate.put(date, existing);
            }
        }

        final List<uk.gov.moj.cpp.listing.domain.HearingDay> mergedDays = this.hearingDays.stream()
                .map(existing -> existing == replacementTargetByDate.get(existing.getHearingDate())
                        ? mergeChangedOntoExisting(existing, changedByDate.get(existing.getHearingDate()))
                        : toDomainHearingDay(existing))
                .toList();

        final UUID parentCourtRoom = getCurrentHearingEventState() == null
                ? null : getCurrentHearingEventState().getCourtRoomId();
        final List<LocalDate> changedDates = new ArrayList<>(changedByDate.keySet());

        // Passing oldParent == newParent deliberately triggers assignHearingDaysV2's preserve-previously-changed-rooms
        // branch; changedDates as daysOfNonDefaultDays exempts exactly the days being changed here. Sequence is
        // re-derived by startTime inside mergeHearingDaySequences, so it is not carried on the changed days.
        final Stream<Object> dayEvents = assignHearingDaysV2(hearingId, mergedDays, parentCourtRoom, parentCourtRoom,
                valueFor(this.jurisdictionType.toString()).orElseThrow(IllegalArgumentException::new), changedDates);
        // Schedule updates fire for every pre-booked day (virtual or rebooked real); a request whose
        // days all keep their existing schedule has none.
        final Stream<Object> scheduleEvents = changedSchedules.isEmpty()
                ? Stream.empty() : raiseHearingDayCourtSchedulesUpdated(hearingId, changedSchedules);
        return Stream.concat(dayEvents, scheduleEvents);
    }

    /**
     * The changed day owns the fields this command is allowed to move (times, duration, centre, room)
     * plus - when supplied by the booking - courtScheduleId and the session's isDraft. Everything the
     * change does NOT carry is preserved from the existing aggregate day, so a room change can never
     * silently null-out isDraft/isCancelled/courtScheduleId in the hearing json blob.
     */
    private uk.gov.moj.cpp.listing.domain.HearingDay mergeChangedOntoExisting(final HearingDay existing,
            final uk.gov.moj.cpp.listing.domain.HearingDay changed) {
        return uk.gov.moj.cpp.listing.domain.HearingDay.hearingDay()
                .withHearingDate(changed.getHearingDate())
                .withStartTime(changed.getStartTime())
                .withEndTime(changed.getEndTime())
                .withDurationMinutes(changed.getDurationMinutes())
                .withCourtCentreId(changed.getCourtCentreId().isPresent()
                        ? changed.getCourtCentreId() : ofNullable(existing.getCourtCentreId()))
                .withCourtRoomId(changed.getCourtRoomId().isPresent()
                        ? changed.getCourtRoomId() : ofNullable(existing.getCourtRoomId()))
                .withCourtScheduleId(changed.getCourtScheduleId().isPresent()
                        ? changed.getCourtScheduleId() : ofNullable(existing.getCourtScheduleId()))
                .withIsDraft(changed.getIsDraft().isPresent()
                        ? changed.getIsDraft() : ofNullable(existing.isDraft()))
                .withIsCancelled(changed.getIsCancelled().isPresent()
                        ? changed.getIsCancelled() : ofNullable(existing.isCancelled()))
                .build();
    }

    /**
     * A real (virtual=false/absent) changed day expressed as its equivalent hearing-day change: same
     * date/times/duration/centre with the NEW room; courtScheduleId is the day's existing schedule.
     * Only called for real days NOT pre-booked into changedDays (a schedule-changing real day is
     * rebooked by COMMAND_API and arrives there instead - SPRDT-1225). isDraft is deliberately left
     * absent so the merge preserves it.
     */
    private uk.gov.moj.cpp.listing.domain.HearingDay toHearingDayChange(final uk.gov.moj.cpp.listing.domain.NonDefaultDay realDay) {
        final ZonedDateTime start = realDay.getStartTime();
        final Integer duration = realDay.getDuration().orElse(null);
        return uk.gov.moj.cpp.listing.domain.HearingDay.hearingDay()
                .withHearingDate(start.toLocalDate())
                .withStartTime(start)
                .withEndTime(duration != null ? start.plusMinutes(duration) : null)
                .withDurationMinutes(duration)
                .withCourtCentreId(realDay.getCourtCentreId().map(UUID::fromString))
                .withCourtRoomId(realDay.getRoomId().map(UUID::fromString))
                .withCourtScheduleId(realDay.getCourtScheduleId().map(UUID::fromString))
                .build();
    }

    /**
     * Merge changed real days into the current nonDefaultDays by calendar date: a changed day replaces the
     * current nonDefaultDay on the same date, days on untouched dates are preserved verbatim, and a changed
     * day on a brand-new date is appended. Returns the full desired nonDefaultDays set for assignNonDefaultDays.
     */
    private List<uk.gov.moj.cpp.listing.domain.NonDefaultDay> mergeNonDefaultDaysByDate(
            final List<uk.gov.moj.cpp.listing.domain.NonDefaultDay> current,
            final List<uk.gov.moj.cpp.listing.domain.NonDefaultDay> changed) {
        final Map<LocalDate, uk.gov.moj.cpp.listing.domain.NonDefaultDay> changedByDate = new LinkedHashMap<>();
        for (final uk.gov.moj.cpp.listing.domain.NonDefaultDay day : changed) {
            changedByDate.put(day.getStartTime().toLocalDate(), day);
        }
        final List<uk.gov.moj.cpp.listing.domain.NonDefaultDay> merged = new ArrayList<>();
        final Set<LocalDate> replaced = new HashSet<>();
        if (current != null) {
            for (final uk.gov.moj.cpp.listing.domain.NonDefaultDay day : current) {
                final LocalDate date = day.getStartTime().toLocalDate();
                final uk.gov.moj.cpp.listing.domain.NonDefaultDay replacement = changedByDate.get(date);
                if (replacement != null) {
                    merged.add(mergeNonDefaultDayOntoExisting(day, replacement));
                    replaced.add(date);
                } else {
                    merged.add(day);
                }
            }
        }
        changedByDate.forEach((date, day) -> {
            if (!replaced.contains(date)) {
                merged.add(day);
            }
        });
        return merged;
    }

    /**
     * Field-preserving replacement of an existing nonDefaultDay by a changed one on the same date: the
     * change owns startTime/duration/courtCentreId/roomId/courtScheduleId; oucode and session survive
     * from the stored record. The legacy integer courtRoomId is deliberately DROPPED - it identifies
     * the OLD room, so carrying it across a room change would persist a stale reference.
     */
    private uk.gov.moj.cpp.listing.domain.NonDefaultDay mergeNonDefaultDayOntoExisting(
            final uk.gov.moj.cpp.listing.domain.NonDefaultDay existing,
            final uk.gov.moj.cpp.listing.domain.NonDefaultDay changed) {
        return uk.gov.moj.cpp.listing.domain.NonDefaultDay.nonDefaultDay()
                .withValuesFrom(existing)
                .withStartTime(changed.getStartTime())
                .withDuration(changed.getDuration().isPresent() ? changed.getDuration() : existing.getDuration())
                .withCourtCentreId(changed.getCourtCentreId().isPresent() ? changed.getCourtCentreId() : existing.getCourtCentreId())
                .withRoomId(changed.getRoomId().isPresent() ? changed.getRoomId() : existing.getRoomId())
                .withCourtScheduleId(changed.getCourtScheduleId().isPresent() ? changed.getCourtScheduleId() : existing.getCourtScheduleId())
                .withCourtRoomId(java.util.Optional.empty())
                .withVirtual(ofNullable(Boolean.FALSE))
                .build();
    }

    public Stream<Object> applyAllocationRules(final Optional<UUID> bookingReference, final Boolean sendNotificationToParties, final Boolean isNotificationRelatedAllocatedFieldsUpdated,
                                               final List<ProsecutionCaseDefendantOffenceIds> prosecutionCaseDefendantOffenceIds, Optional<String> source, final Boolean isGroupProceedings) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (canAllocate()) {
            return onAllocationEvents(bookingReference, prosecutionCaseDefendantOffenceIds, source, sendNotificationToParties, isNotificationRelatedAllocatedFieldsUpdated, isGroupProceedings);
        } else if (canUnallocate()) {
            return onUnallocationEvents(empty());
        } else {
            return Stream.empty();
        }
    }

    public Stream<Object> applyAllocationRules(final List<ProsecutionCaseDefendantOffenceIds> prosecutionCaseDefendantOffenceIds, final Boolean sendNotificationToParties, final Boolean isNotificationRelatedAllocatedFieldsUpdated) {
        return getAllocationEvents(prosecutionCaseDefendantOffenceIds, empty(), sendNotificationToParties, isNotificationRelatedAllocatedFieldsUpdated, null);
    }

    public Stream<Object> applyAllocationRules(final List<ProsecutionCaseDefendantOffenceIds> prosecutionCaseDefendantOffenceIds, final Optional<String> source, final Boolean sendNotificationToParties, final Boolean isNotificationRelatedAllocatedFieldsUpdated, final Boolean isGroupProceedings) {
        return getAllocationEvents(prosecutionCaseDefendantOffenceIds, source, sendNotificationToParties, isNotificationRelatedAllocatedFieldsUpdated, isGroupProceedings);
    }

    private Stream<Object> getAllocationEvents(final List<ProsecutionCaseDefendantOffenceIds> prosecutionCaseDefendantOffenceIds, final Optional<String> source, final Boolean sendNotificationToParties, final Boolean isNotificationRelatedAllocatedFieldsUpdated, final Boolean isGroupProceedings) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }
        if (canAllocate()) {
            return onAllocationEvents(empty(), prosecutionCaseDefendantOffenceIds, source, sendNotificationToParties, isNotificationRelatedAllocatedFieldsUpdated, isGroupProceedings);
        } else if (canUnallocate()) {
            return onUnallocationEvents(source);
        } else {
            return Stream.empty();
        }
    }

    public Stream<Object> updateDefendants(final UUID caseId, final List<uk.gov.moj.cpp.listing.domain.Defendant> defendants) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (!isHearingInThePast()) {
            final List<Object> events = defendants.stream()
                    .filter(this::thisHearingContainsDefendant)
                    .filter(defendant -> isCaseContainsDefendant(caseId, defendant.getId()))
                    .map(defendant -> defendantDetailsUpdatedEvent(caseId, defendant))
                    .collect(toList());

            final boolean dobChanged = hasDateOfBirthChanged(caseId, defendants);
            final Stream<Object> updatedStream = apply(events.stream());

            if (dobChanged) {
                return concat(updatedStream, emitYouthCourtListRestrictions());
            }
            return updatedStream;
        }
        return Stream.empty();
    }

    private boolean hasDateOfBirthChanged(final UUID caseId, final List<Defendant> defendants) {
        if (isNull(currentHearingEventState) || isNull(currentHearingEventState.getListedCases())) {
            return false;
        }
        return currentHearingEventState.getListedCases().stream()
                .filter(listedCase -> listedCase.getId().equals(caseId))
                .findFirst()
                .map(listedCase -> defendants.stream()
                        .filter(defendant -> isCaseContainsDefendant(caseId, defendant.getId()))
                        .anyMatch(defendant -> listedCase.getDefendants().stream()
                                .filter(eventDefendant -> eventDefendant.getId().equals(defendant.getId()))
                                .findFirst()
                                .map(eventDefendant -> !Objects.equals(
                                        eventDefendant.getDateOfBirth(),
                                        defendant.getDateOfBirth().orElse(null)))
                                .orElse(false)))
                .orElse(false);
    }


    public Stream<Object> updateCaseMarkers(final UUID caseId, final List<uk.gov.moj.cpp.listing.domain.CaseMarker> caseMarkers) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (!isHearingInThePast()) {
            final NewCaseMarkerUpdated newCaseMarkerUpdated = caseMarkerUpdateEvent(caseId, caseMarkers);
            return apply(Stream.of(newCaseMarkerUpdated));
        }
        return Stream.empty();
    }

    public Stream<Object> linkCaseToHearing(final String linkActionType, final UUID caseId, final String caseUrn, final List<LinkedToCases> linkedToCases) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (!isHearingInThePast()) {
            return apply(Stream.of(LinkedCasesUpdated.linkedCasesUpdated()
                    .withLinkActionType(linkActionType)
                    .withCaseId(caseId)
                    .withCaseUrn(caseUrn)
                    .withHearingId(this.hearingId)
                    .withLinkedToCases(NewDomainToEventConverter.convertDomainToLinkedToCasesEvent(linkedToCases))
                    .build()));
        }
        return Stream.empty();
    }

    public Stream<Object> vacateTrial(final UUID hearingId, final UUID vacatingTrialReasonId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        Stream<Object> eventsStream = Stream.of(trialVacated()
                .withHearingId(hearingId)
                .withVacatedTrialReasonId(vacatingTrialReasonId)
                .withAllocated(isAllocated())
                .build());

        return apply(eventsStream);
    }

    public Stream<Object> hearingVacateTrial(final Optional<UUID> vacatingTrialReasonId) {
        if (this.duplicate || this.deleted || isNull(this.hearingId)) {
            return Stream.empty();
        }

        Stream<Object> eventsStream = Stream.of(HearingTrialVacated.hearingTrialVacated()
                .withHearingId(this.hearingId)
                .withVacatedTrialReasonId(vacatingTrialReasonId.orElse(null))
                .build());

        if ((MAGISTRATES == jurisdictionType || JurisdictionType.CROWN == jurisdictionType) && vacatingTrialReasonId.isPresent()) {
            eventsStream = concat(eventsStream, Stream.of(availableSlotsForHearingFreed().withHearingId(this.hearingId).build()));
        }
        return apply(eventsStream);
    }

    public Stream<Object> applyRescheduledCheck(final List<Object> occurredEventList) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (isReschedulingEvent(occurredEventList)) {
            return apply(Stream.of(HearingRescheduled.hearingRescheduled()
                    .withHearingId(this.hearingId)
                    .withAllocated(isAllocated())
                    .build()));
        }

        return Stream.empty();

    }

    public Stream<Object> updatedListedCasesInHearing(final uk.gov.justice.listing.events.Hearing allocatedHearing,
                                                      final uk.gov.justice.listing.events.Hearing unAllocatedHearing,
                                                      final List<uk.gov.justice.listing.events.ListedCase> casesToAllocate) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }
        allocatedHearing.getListedCases().addAll(casesToAllocate);
        LOGGER.info("Cases added to allocated hearing: {}", casesToAllocate);
        return apply(Stream.of(HearingListedCaseUpdated.hearingListedCaseUpdated()
                .withHearing(allocatedHearing)
                .withHearingIdToBeDeleted(unAllocatedHearing.getId())
                .withUnAllocatedListedCases(casesToAllocate).build()));
    }


    public Stream<Object> addCasesToHearing(final List<ProsecutionCase> prosecutionCases, final List<UUID> shadowListedOffences, final Optional<UUID> seedingHearingId) {
        return addCasesToHearing(prosecutionCases, shadowListedOffences, seedingHearingId, null);
    }

    /**
     * LPT-2405: {@code ptphDetail} is the tier / list type inherited from the seeding hearing
     * when the next hearing already existed, so there was no hearing-listed event to carry it.
     * Null when nothing is inherited.
     */
    public Stream<Object> addCasesToHearing(final List<ProsecutionCase> prosecutionCases, final List<UUID> shadowListedOffences, final Optional<UUID> seedingHearingId,
                                            final PtphDetail ptphDetail) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }
        final Stream<Object> casesAddedEvents = apply(Stream.of(CasesAddedToHearing.casesAddedToHearing()
                .withUnAllocatedListedCases(prosecutionCases.stream()
                        .map(prosecutionCase -> buildListedCase(prosecutionCase, shadowListedOffences))
                        .collect(Collectors.toList()))
                .withHearingId(hearingId)
                .withSeedingHearingId(seedingHearingId.orElse(null))
                .withTier(nonNull(ptphDetail) ? ptphDetail.getTier() : null)
                .withListType(nonNull(ptphDetail) ? ptphDetail.getListType() : null)
                .withKeyReason(nonNull(ptphDetail) ? ptphDetail.getKeyReason() : null)
                .build()));
        return concat(casesAddedEvents, emitYouthCourtListRestrictions());
    }

    public Stream<Object> addCasesToUnAllocatedHearing(final List<uk.gov.justice.listing.events.ListedCase> listedCases, final UUID existingHearingId) {
        if (this.duplicate || this.deleted || (canAllocate() && isAllocated())) {
            return Stream.empty();
        }
        final Stream<Object> casesAddedEvents = apply(Stream.of(CasesAddedToHearing.casesAddedToHearing()
                .withUnAllocatedListedCases(listedCases)
                .withHearingId(hearingId)
                .withSeedingHearingId(existingHearingId)
                .withAddCasesToUnAllocatedHearing(true)
                .build()));
        return concat(casesAddedEvents, emitYouthCourtListRestrictions());
    }

    public Stream<Object> deleteUnAllocatedHearing() {
        if (this.deleted) {
            return Stream.empty();
        }
        return apply(Stream.of(HearingDeleted.hearingDeleted()
                .withHearingIdToBeDeleted(this.hearingId)
                .build()));
    }

    public Stream<Object> markHearingAsDeleted(final UUID hearingId) {

        if (this.deleted || this.resulted) {
            return Stream.empty();
        }

        return apply(Stream.of(HearingMarkedAsDeleted.hearingMarkedAsDeleted()
                .withHearingIdToDelete(hearingId)
                .build()));
    }

    public Stream<Object> updateUnallocatedHearingPartially(final UUID hearingToBeUpdated, final List<ProsecutionCases> caseList, final Optional<String> splitHearing) {
        if (this.duplicate || this.deleted || this.resulted) {
            return Stream.empty();
        }

        final Stream.Builder<Object> eventStreamBuilder = Stream.builder();

        if (splitHearing.isPresent()) {
            eventStreamBuilder.add(HearingPartiallyUpdated.hearingPartiallyUpdated()
                    .withHearingIdToBeUpdated(hearingToBeUpdated)
                    .withProsecutionCases(caseList)
                    .withSplitHearing(splitHearing.get())
                    .build());
        } else {
            eventStreamBuilder.add(HearingPartiallyUpdated.hearingPartiallyUpdated()
                    .withHearingIdToBeUpdated(hearingToBeUpdated)
                    .withProsecutionCases(caseList)
                    .build());
        }
        return apply(eventStreamBuilder.build());
    }

    public Stream<Object> markUnallocatedHearingForPartialUpdate(final UUID hearingToBeUpdated, final List<ProsecutionCases> caseList) {
        return apply(Stream.of(HearingMarkedForPartialUpdate.hearingMarkedForPartialUpdate()
                .withHearingIdToBeUpdated(hearingToBeUpdated)
                .withProsecutionCases(caseList)
                .build()));
    }

    public Stream<Object> applyAllocationRulesForExtendedHearing(final uk.gov.justice.listing.events.Hearing unallocatedHearing, final boolean fullExtension, final Boolean sendNotificationToParties) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (canAllocate() && isAllocated()) {
            return apply(Stream.of(allocatedHearingExtendedForListingEvent(unallocatedHearing, fullExtension, sendNotificationToParties)));
        } else {
            LOGGER.info("Incoming hearing cannot allocated with new list cases");
        }
        return Stream.empty();
    }

    public Stream<Object> cancelHearingDays(final UUID hearingId, final List<uk.gov.justice.listing.events.HearingDay> hearingDays) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        final List<HearingDay> updatedHearingDays = getAggregateHearingDaysAsCancelledFromCommand(hearingDays);

        Stream<Object> eventStream = Stream.of(hearingDaysCancelled().withHearingId(hearingId).withHearingDays(convertHearingDaysToEvent(updatedHearingDays)).build());

        eventStream = concat(eventStream, freeCancelledHearingDaySlots(hearingId, updatedHearingDays));

        return apply(eventStream);
    }

    public Stream<Object> updateCaseIdentifier(UUID prosecutionAuthorityId, String prosecutionAuthorityCode, UUID prosecutionCaseId) {
        final Stream<Object> eventStream = Stream.of(CaseIdentifierUpdated.caseIdentifierUpdated()
                .withHearingId(this.hearingId)
                .withProsecutionAuthorityCode(prosecutionAuthorityCode)
                .withProsecutionAuthorityId(prosecutionAuthorityId)
                .withProsecutionCaseId(prosecutionCaseId)
                .build());
        return apply(eventStream);
    }

    public Stream<Object> modifyCounselsInHearing(final List<ProsecutionCase> prosecutionCases, final List<UUID> shadowListedOffences) {
        return apply(Stream.of(AddedCasesForHearing.addedCasesForHearing()
                .withUnAllocatedListedCases(prosecutionCases.stream()
                        .map(prosecutionCase -> buildListedCase(prosecutionCase, shadowListedOffences))
                        .collect(Collectors.toList()))
                .withHearingId(hearingId)
                .build()));

    }

    public Stream<Object> deleteHearing(final UUID seedingHearingId, final UUID hearingId) {
        if (deleted || duplicate || resulted) {
            return Stream.empty();
        }

        Optional<uk.gov.moj.cpp.listing.domain.OffenceIds> offenceIdsSeededByOtherHearings = Optional.empty();
        Optional<uk.gov.moj.cpp.listing.domain.OffenceIds> offenceIdsExtendedByOtherHearings = Optional.empty();
        if (nonNull(prosecutionCaseDefendantOffenceIds)) {
            offenceIdsSeededByOtherHearings = prosecutionCaseDefendantOffenceIds.stream().flatMap(pc -> pc.getDefendants().stream())
                    .flatMap(defendantOffenceIds -> defendantOffenceIds.getOffences().stream())
                    .filter(offence -> nonNull(offence.getSeedingHearing()))
                    .filter(offence -> isNotSeededOffenceBySeedId(seedingHearingId, offence))
                    .findFirst();

            offenceIdsExtendedByOtherHearings = prosecutionCaseDefendantOffenceIds.stream().flatMap(pc -> pc.getDefendants().stream())
                    .flatMap(defendantOffenceIds -> defendantOffenceIds.getOffences().stream())
                    .filter(offence -> isNull(offence.getSeedingHearing())) // The offence was not added by another resulted hearing
                    .filter(offence -> !ofNullable(offence.getIsNewOffence()).orElse(false)) // The offence was not added because it was added the case.
                    .findFirst(); // So the offence was added by extended hearing.

        }


        if (offenceIdsSeededByOtherHearings.isPresent() || offenceIdsExtendedByOtherHearings.isPresent()) {
            // We need to remove Offences which are belongs only this seeded hearings and leave other offences in this hearing, if This hearing seeded or extended from another hearings.
            return getOffencesRemovedFromHearingStream(seedingHearingId, hearingId);
        } else {
            final List<UUID> caseIds = prosecutionCaseDefendants.keySet().stream().collect(toList());

            final Stream.Builder<Object> eventStreamBuilder = Stream.builder();

            if (isAllocated()) {
                eventStreamBuilder.add(AllocatedHearingDeleted.allocatedHearingDeleted()
                        .withHearingId(hearingId)
                        .withCaseIds(caseIds)
                        .build());

                if (MAGISTRATES == jurisdictionType || JurisdictionType.CROWN == jurisdictionType) {
                    eventStreamBuilder.add(availableSlotsForHearingFreed()
                            .withHearingId(hearingId).build());
                }
            } else {
                eventStreamBuilder.add(UnallocatedHearingDeleted.unallocatedHearingDeleted()
                        .withHearingId(hearingId)
                        .withCaseIds(caseIds)
                        .build());
            }

            return apply(eventStreamBuilder.build());
        }
    }

    public Stream<Object> removeOffencesFromExistingHearing(final UUID seedingHearingId, final UUID hearingId) {
        // when amend and reshare first hearing, if existing next hearing has new offences , we need to remove them as well.
        final Set<UUID> offenceIds = getOffencesFromSeededHearingAndNew(seedingHearingId);

        return removeSelectedOffencesFromExistingHearing(hearingId, offenceIds.stream().toList(), SOURCE_LISTING, true);

    }

    //isResultFlow -> These event uses for multiple purposes, we need to know it is raised by amend-reshare flow.
    public Stream<Object> removeSelectedOffencesFromExistingHearing(final UUID hearingId, final List<UUID> offenceIds, final String source, final Boolean isResultFlow) {

        if (deleted || duplicate || resulted) {
            return Stream.empty();
        }
        final List<UUID> existingOffenceIds = prosecutionCaseDefendantOffenceIds
                .stream().flatMap(pc -> pc.getDefendants().stream())
                .flatMap(defendantOffenceIds -> defendantOffenceIds.getOffences().stream())
                .filter(offence -> offenceIds.contains(offence.getId()))
                .map(OffenceIds::getId)
                .collect(toList());

        if (existingOffenceIds.isEmpty()) {
            return Stream.empty();
        }

        final Stream.Builder<Object> eventStreamBuilder = Stream.builder();

        if (isNotEmpty(offenceIds)) {
            if (isAllocated()) {
                eventStreamBuilder.add(OffencesRemovedFromExistingAllocatedHearing.offencesRemovedFromExistingAllocatedHearing()
                        .withHearingId(hearingId)
                        .withOffenceIds(offenceIds)
                        .withSourceContext(source)
                        .withIsResultFlow(isResultFlow)
                        .build());
            } else {
                eventStreamBuilder.add(OffencesRemovedFromExistingUnallocatedHearing.offencesRemovedFromExistingUnallocatedHearing()
                        .withHearingId(hearingId)
                        .withOffenceIds(offenceIds)
                        .withIsResultFlow(isResultFlow)
                        .build());
            }
        }

        return apply(eventStreamBuilder.build());

    }

    private boolean isReschedulingEvent(final List<Object> occuredEventList) {
        return occuredEventList.stream()
                .anyMatch(
                        o -> o instanceof StartDateChangedForHearing);

    }

    private NewCaseMarkerUpdated caseMarkerUpdateEvent(final UUID caseId, final List<CaseMarker> cm) {
        return NewCaseMarkerUpdated.newCaseMarkerUpdated()
                .withCaseId(caseId)
                .withHearingId(this.hearingId)
                .withCaseMarkers(NewDomainToEventConverter.convertCaseMarkersListToMarkers(cm))
                .build();
    }

    public Stream<Object> updateOffences(final UUID caseId, final UUID defendantId, final List<uk.gov.moj.cpp.listing.domain.Offence> offences) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (!isHearingInThePast()) {
            final List<Object> events = offences.stream()
                    .filter(offence -> thisHearingContainsDefendantAndOffence(caseId, defendantId, offence.getId()))
                    .map(offence -> offenceUpdatedEvent(caseId, defendantId, offence))
                    .collect(toList());
            return apply(events.stream());
        }
        return Stream.empty();
    }

    public Stream<Object> deleteOffences(final UUID caseId, final UUID defendantId, final List<SimpleOffence> offences) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (!isHearingInThePast()) {
            final List<Object> events = offences.stream()
                    .filter(simpleOffence -> thisHearingContainsDefendantAndOffence(caseId, defendantId, simpleOffence.getId()))
                    .map(simpleOffence -> this.offenceDeletedEvent(caseId, simpleOffence))
                    .collect(toList());
            return apply(events.stream());
        }
        return Stream.empty();
    }

    public Stream<Object> addOffences(final UUID caseId, final UUID defendantId, final List<uk.gov.moj.cpp.listing.domain.Offence> offences) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (!isHearingInThePast()) {
            final List<Object> events = offences.stream()
                    .filter(offence -> thisHearingContainsDefendant(caseId, defendantId))
                    .map(offence -> offenceAddedEvent(caseId, defendantId, offence))
                    .collect(toList());
            if (isNotEmpty(events)) {
                return apply(events.stream());
            }
        }
        return Stream.empty();
    }

    public Stream<Object> sequenceHearingDays(final SequenceHearing sequenceHearing) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (notCurrentlyAssigned(this.hearingDays)) {
            LOGGER.error(HEARING_DAYS_NOT_ASSIGNED, hearingId);
            return Stream.empty();
        }

        final Map<LocalDate, Integer> hearingDaysSequencesMap = sequenceHearing.getHearingDays().stream()
                .collect(Collectors.toMap(uk.gov.moj.cpp.listing.domain.HearingDay::getHearingDate, uk.gov.moj.cpp.listing.domain.HearingDay::getSequence));
        final boolean sequenceChanged = hasSequenceChanged(hearingDaysSequencesMap);

        final List<uk.gov.justice.listing.events.HearingDay> updatedHearingDays = this.hearingDays.stream()
                .map(d -> new uk.gov.justice.listing.events.HearingDay.Builder()
                        .withDurationMinutes(d.getDurationMinutes())
                        .withEndTime(d.getEndTime())
                        .withHearingDate(d.getHearingDate())
                        .withSequence(hearingDaysSequencesMap.containsKey(d.getHearingDate())
                                ? hearingDaysSequencesMap.get(d.getHearingDate())
                                : d.getSequence())
                        .withStartTime(d.getStartTime())
                        .withIsCancelled(d.isCancelled())
                        .withCourtCentreId(d.getCourtCentreId())
                        .withCourtRoomId(d.getCourtRoomId())
                        .withCourtScheduleId(d.getCourtScheduleId())
                        .build()
                ).collect(toList());
        // Only raise allocation events if sequence changed
        final HearingDaysSequenced hearingDaysSequenced = hearingDaysSequenced()
                .withHearingId(this.hearingId)
                .withHearingDays(updatedHearingDays)
                .build();
        if (sequenceChanged) {
            this.hearingDays = convertHearingDaysToDomain(updatedHearingDays);
            return concat(applyAllocationRules(ImmutableList.of(), false, false), apply(Stream.of(hearingDaysSequenced)));
        }
        LOGGER.info("Sequence not changed for hearing id {}", hearingId);
        return apply(Stream.of(hearingDaysSequenced));
    }

    public Stream<Object> addCourtApplication(final UUID hearingId, final CourtApplication courtApplication) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }
        final Stream<Object> courtApplicationAddedEvents = apply(Stream.of(CourtApplicationAddedForHearing.courtApplicationAddedForHearing()
                .withHearingId(hearingId)
                .withCourtApplication(NewDomainToEventConverter.buildCourtApplications(courtApplication))
                .build()));
        return concat(concat(courtApplicationAddedEvents, emitCourtListRestrictedForApplicationInHearingWithRestrictedCase(hearingId, courtApplication.getId())),
                emitYouthCourtListRestrictions());
    }

    private Stream<Object> emitCourtListRestrictedForApplicationInHearingWithRestrictedCase(final UUID hearingId, final UUID courtApplicationId) {
        if (isHearingInThePast() || getRestrictedCaseIdsInHearing().isEmpty()) {
            return Stream.empty();
        }
        return apply(Stream.of(CourtListRestricted.courtListRestricted()
                .withHearingId(hearingId)
                .withCourtApplicationIds(singletonList(courtApplicationId))
                .withRestrictCourtList(true)
                .build()));
    }

    public Stream<Object> updateCourtApplication(final UUID hearingId, final CourtApplication courtApplication) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (!isHearingInThePast()) {
            final ApplicantRespondent previousSubject = getCourtApplicationSubject(courtApplication.getId());
            final Stream<Object> courtApplicationUpdatedEvents = apply(Stream.of(CourtApplicationUpdatedForHearing.courtApplicationUpdatedForHearing()
                    .withHearingId(hearingId)
                    .withCourtApplication(NewDomainToEventConverter.buildCourtApplications(courtApplication))
                    .build()));
            return concat(courtApplicationUpdatedEvents, emitYouthCourtListRestrictionForNewUnder18Subject(courtApplication.getId(), previousSubject));
        }
        return Stream.empty();
    }

    private Stream<Object> emitYouthCourtListRestrictionForNewUnder18Subject(final UUID courtApplicationId,
                                                                            final ApplicantRespondent previousSubject) {
        if (!canRestrictYouths()) {
            return Stream.empty();
        }
        final LocalDate effectiveHearingDate = getEffectiveHearingDate();
        final ApplicantRespondent subject = getCourtApplicationSubject(courtApplicationId);
        if (isNull(subject) || isNull(subject.getId()) || !isUnder18OnHearingDate(subject.getDateOfBirth(), effectiveHearingDate)) {
            return Stream.empty();
        }
        final boolean alreadyUnder18Subject = nonNull(previousSubject) && subject.getId().equals(previousSubject.getId())
                && isUnder18OnHearingDate(previousSubject.getDateOfBirth(), effectiveHearingDate);
        if (alreadyUnder18Subject) {
            return Stream.empty();
        }

        LOGGER.info("Auto-restricting under-18 subject from court list for hearing {} on court application update", this.hearingId);

        return apply(Stream.of(CourtListRestricted.courtListRestricted()
                .withHearingId(this.hearingId)
                .withRestrictCourtList(true)
                .withCourtApplicationSubjectIds(singletonList(subject.getId()))
                .build()));
    }

    private ApplicantRespondent getCourtApplicationSubject(final UUID courtApplicationId) {
        if (isNull(this.currentHearingEventState) || isNull(this.currentHearingEventState.getCourtApplications())) {
            return null;
        }
        return this.currentHearingEventState.getCourtApplications().stream()
                .filter(courtApplication -> courtApplicationId.equals(courtApplication.getId()))
                .map(uk.gov.justice.listing.events.CourtApplication::getSubject)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    public Stream<Object> addDefendantsForCourtProceedings(final UUID caseId, final List<uk.gov.moj.cpp.listing.domain.Defendant> defendants) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (!isHearingInThePast() && isHearingContainsCase(caseId)) {
            final List<Object> events = defendants.stream()
                    .filter(defendant -> !isCaseContainsDefendant(caseId, defendant.getId()))
                    .map(defendant -> defendantsAddedForCourtProceedings(caseId, defendant))
                    .collect(toList());
            final Stream<Object> addedEvents = apply(events.stream());
            return concat(addedEvents, emitYouthCourtListRestrictions());
        }
        return Stream.empty();
    }

    public Stream<Object> updateDefendantCourtProceedingForHearing(final UUID hearingId, final ProsecutionCase prosecutionCase) {

        if (duplicate || isHearingInThePast() || this.deleted) {
            return Stream.empty();
        }

        final List<UUID> defendantIds = this.prosecutionCaseDefendants.get(prosecutionCase.getId());
        if (nonNull(defendantIds)) {
            prosecutionCase.getDefendants().removeIf(defendant -> !defendantIds.contains(defendant.getId()));
        }

        if (isEmpty(prosecutionCase.getDefendants())) {
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("No more defendant left ... returning");
            }
            return Stream.empty();
        }

        return apply(Stream.of(defendantCourtProceedingsUpdatedV2()
                .withHearingId(hearingId)
                .withProsecutionCase(prosecutionCase)
                .build()));
    }

    public Stream<Object> restrictDetailsFromCourt(final UUID hearingId, final RestrictCourtList restrictCourtList) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (!isHearingInThePast()) {
            final Set<UUID> masterDefendantIds = getMasterDefendantIdsForDefendants(restrictCourtList.getDefendantIds());

            return apply(Stream.of(CourtListRestricted.courtListRestricted()
                    .withHearingId(hearingId)
                    .withCaseIds(restrictCourtList.getCaseIds())
                    .withDefendantIds(restrictCourtList.getDefendantIds())
                    .withOffenceIds(restrictCourtList.getOffenceIds())
                    .withCourtApplicationApplicantIds(mergePartyIds(restrictCourtList.getCourtApplicationApplicantIds(), getApplicantIdsByMasterDefendantIds(masterDefendantIds)))
                    .withCourtApplicationIds(mergePartyIds(restrictCourtList.getCourtApplicationIds(), getCourtApplicationIdsForCaseRestriction(restrictCourtList.getCaseIds(), restrictCourtList.getRestrictFromCourtList())))
                    .withCourtApplicationRespondentIds(mergePartyIds(restrictCourtList.getCourtApplicationRespondentIds(), getRespondentIdsByMasterDefendantIds(masterDefendantIds)))
                    .withCourtApplicationSubjectIds(mergePartyIds(restrictCourtList.getCourtApplicationSubjectIds(), getSubjectIdsByMasterDefendantIds(masterDefendantIds)))
                    .withRestrictCourtList(restrictCourtList.getRestrictFromCourtList())
                    .withCourtApplicationType(restrictCourtList.getCourtApplicationType().orElse(null))
                    .build()));
        }

        return Stream.empty();
    }

    private Set<UUID> getMasterDefendantIdsForDefendants(final List<UUID> defendantIds) {
        if (isNull(currentHearingEventState) || isNull(currentHearingEventState.getListedCases()) || isEmpty(defendantIds)) {
            return new HashSet<>();
        }
        return currentHearingEventState.getListedCases().stream()
                .filter(listedCase -> nonNull(listedCase.getDefendants()))
                .flatMap(listedCase -> listedCase.getDefendants().stream())
                .filter(defendant -> defendantIds.contains(defendant.getId()))
                .map(uk.gov.justice.listing.events.Defendant::getMasterDefendantId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    // Restricting a case restricts every court application in the hearing; un-restricting only
    // releases them once no other case in the hearing is still restricted, and never releases an
    // application the user redacted directly
    private List<UUID> getCourtApplicationIdsForCaseRestriction(final List<UUID> caseIds, final Boolean restrictCourtList) {
        if (isNull(currentHearingEventState) || isNull(currentHearingEventState.getCourtApplications()) || isEmpty(caseIds)) {
            return emptyList();
        }
        final boolean unrestrict = !TRUE.equals(restrictCourtList);
        if (unrestrict && isAnotherCaseInHearingRestricted(caseIds)) {
            return emptyList();
        }
        return currentHearingEventState.getCourtApplications().stream()
                .map(uk.gov.justice.listing.events.CourtApplication::getId)
                .filter(courtApplicationId -> !unrestrict || !getDirectlyRestrictedCourtApplicationIds().contains(courtApplicationId))
                .collect(toList());
    }

    private boolean isAnotherCaseInHearingRestricted(final List<UUID> caseIds) {
        return getRestrictedCaseIdsInHearing().stream()
                .anyMatch(caseId -> !caseIds.contains(caseId));
    }

    private Set<UUID> getRestrictedCaseIdsInHearing() {
        if (isNull(currentHearingEventState) || isNull(currentHearingEventState.getListedCases())) {
            return new HashSet<>();
        }
        // An ejected case can no longer be un-restricted from the UI, so it must not hold applications restricted
        return currentHearingEventState.getListedCases().stream()
                .filter(listedCase -> !toBoolean(listedCase.getIsEjected()))
                .map(uk.gov.justice.listing.events.ListedCase::getId)
                .filter(getRestrictedCaseIds()::contains)
                .collect(Collectors.toSet());
    }

    private void onCourtListRestricted(final CourtListRestricted courtListRestricted) {
        final boolean restrict = TRUE.equals(courtListRestricted.getRestrictCourtList());
        if (isEmpty(courtListRestricted.getCaseIds())) {
            onCourtApplicationListRestricted(courtListRestricted.getCourtApplicationIds(), restrict);
            return;
        }
        if (restrict) {
            getRestrictedCaseIds().addAll(courtListRestricted.getCaseIds());
        } else {
            getRestrictedCaseIds().removeAll(courtListRestricted.getCaseIds());
        }
    }

    // An application-only restriction is a direct redaction unless a case in the hearing is already
    // restricted - then it is the one emitted for an application added to that hearing, which
    // follows the case (and the application is already redacted through the case anyway)
    private void onCourtApplicationListRestricted(final List<UUID> courtApplicationIds, final boolean restrict) {
        if (isEmpty(courtApplicationIds)) {
            return;
        }
        if (!restrict) {
            getDirectlyRestrictedCourtApplicationIds().removeAll(courtApplicationIds);
        } else if (getRestrictedCaseIdsInHearing().isEmpty()) {
            getDirectlyRestrictedCourtApplicationIds().addAll(courtApplicationIds);
        }
    }

    // Null when deserialised from a snapshot taken before this field existed
    private Set<UUID> getRestrictedCaseIds() {
        if (isNull(restrictedCaseIds)) {
            restrictedCaseIds = new HashSet<>();
        }
        return restrictedCaseIds;
    }

    // Null when deserialised from a snapshot taken before this field existed
    private Set<UUID> getDirectlyRestrictedCourtApplicationIds() {
        if (isNull(directlyRestrictedCourtApplicationIds)) {
            directlyRestrictedCourtApplicationIds = new HashSet<>();
        }
        return directlyRestrictedCourtApplicationIds;
    }

    private List<UUID> getSubjectIdsByMasterDefendantIds(final Set<UUID> masterDefendantIds) {
        if (isNull(currentHearingEventState) || isNull(currentHearingEventState.getCourtApplications()) || isEmpty(masterDefendantIds)) {
            return emptyList();
        }
        return currentHearingEventState.getCourtApplications().stream()
                .filter(courtApplication -> nonNull(courtApplication.getSubject()))
                .map(uk.gov.justice.listing.events.CourtApplication::getSubject)
                .filter(subject -> nonNull(subject.getMasterDefendantId()) && masterDefendantIds.contains(subject.getMasterDefendantId()))
                .map(ApplicantRespondent::getId)
                .collect(toList());
    }

    private List<UUID> getApplicantIdsByMasterDefendantIds(final Set<UUID> masterDefendantIds) {
        if (isNull(currentHearingEventState) || isNull(currentHearingEventState.getCourtApplications()) || isEmpty(masterDefendantIds)) {
            return emptyList();
        }
        return currentHearingEventState.getCourtApplications().stream()
                .filter(courtApplication -> nonNull(courtApplication.getApplicant()))
                .map(uk.gov.justice.listing.events.CourtApplication::getApplicant)
                .filter(applicant -> nonNull(applicant.getMasterDefendantId()) && masterDefendantIds.contains(applicant.getMasterDefendantId()))
                .map(ApplicantRespondent::getId)
                .collect(toList());
    }

    private List<UUID> getRespondentIdsByMasterDefendantIds(final Set<UUID> masterDefendantIds) {
        if (isNull(currentHearingEventState) || isNull(currentHearingEventState.getCourtApplications()) || isEmpty(masterDefendantIds)) {
            return emptyList();
        }
        return currentHearingEventState.getCourtApplications().stream()
                .filter(courtApplication -> nonNull(courtApplication.getRespondents()))
                .flatMap(courtApplication -> courtApplication.getRespondents().stream())
                .filter(respondent -> nonNull(respondent.getMasterDefendantId()) && masterDefendantIds.contains(respondent.getMasterDefendantId()))
                .map(ApplicantRespondent::getId)
                .collect(toList());
    }

    private List<UUID> mergePartyIds(final List<UUID> existingIds, final List<UUID> additionalIds) {
        if (isEmpty(additionalIds)) {
            return existingIds;
        }
        if (isEmpty(existingIds)) {
            return additionalIds;
        }
        return Stream.concat(existingIds.stream(), additionalIds.stream())
                .distinct()
                .collect(toList());
    }

    public Stream<Object> updateDefendantLegalAidStatusForHearing(final UUID hearingId, final UUID caseId,
                                                                  final UUID defendantId, final String legalAidStatus) {
        if (this.duplicate || this.deleted || !isCaseContainsDefendant(caseId, defendantId)) {
            return Stream.empty();
        }

        if (!isHearingInThePast()) {
            return apply(Stream.of(DefendantLegalaidStatusUpdatedForHearing.defendantLegalaidStatusUpdatedForHearing()
                    .withHearingId(hearingId)
                    .withCaseId(caseId)
                    .withDefendantId(defendantId)
                    .withLegalAidStatus(legalAidStatus)
                    .build()));
        }

        return Stream.empty();

    }

    boolean magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(final UUID ejectedItemId) {

        if (isNull(this.currentHearingEventState)) {
            return false;
        }


        if (!(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES.equals(this.currentHearingEventState.getJurisdictionType())
                || uk.gov.justice.core.courts.JurisdictionType.CROWN.equals(this.currentHearingEventState.getJurisdictionType()))) {
            return false;
        }

        if (this.currentHearingEventState.getStartDate() == null) {
            return false;
        }

        if (this.currentHearingEventState.getStartDate().isBefore(LocalDate.now())) {
            return false;
        }

        if (Boolean.TRUE.equals(this.resulted)) {
            return false;
        }

        var isAllCaseEjected = (isNull(this.currentHearingEventState.getListedCases()) ||
                (nonNull(this.currentHearingEventState
                        .getListedCases()) &&
                        this.currentHearingEventState
                                .getListedCases()
                                .stream()
                                .filter(c -> !c.getId().equals(ejectedItemId))
                                .allMatch(app -> Boolean.TRUE.equals(app.getIsEjected()))));

        var isAllApplicationEjected = (isNull(this.currentHearingEventState.getCourtApplications()) ||
                (nonNull(this.currentHearingEventState
                        .getCourtApplications()) &&
                        this.currentHearingEventState
                                .getCourtApplications()
                                .stream()
                                .filter(ap -> !ap.getId().equals(ejectedItemId))
                                .filter(ap -> !isLinkedToCase(ap, ejectedItemId))
                                .allMatch(app -> Boolean.TRUE.equals(app.getIsEjected()))));

        return isAllCaseEjected && isAllApplicationEjected;
    }

    public Stream<Object> ejectCase(final UUID hearingIdOfEjectCase, final UUID caseId, final String removalReason) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        final Stream.Builder<Object> eventStreamBuilder = Stream.builder();

        if (magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(caseId)) {
            eventStreamBuilder.add(availableSlotsForHearingFreed().
                    withHearingId(hearingIdOfEjectCase).
                    build());
        }

        if (nonNull(hearingIdOfEjectCase)) {
            eventStreamBuilder.add(CaseEjected.caseEjected()
                    .withProsecutionCaseId(caseId)
                    .withHearingId(hearingIdOfEjectCase)
                    .withRemovalReason(removalReason)
                    .build());

            return apply(eventStreamBuilder.build());
        }
        return Stream.empty();
    }

    public Stream<Object> ejectApplication(final UUID hearingIdForApplicationToBeEjected, final UUID applicationId, final String removalReason) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        final Stream.Builder<Object> eventStreamBuilder = Stream.builder();

        if (magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(applicationId)) {
            eventStreamBuilder.add(availableSlotsForHearingFreed().
                    withHearingId(hearingIdForApplicationToBeEjected).
                    build());
        }

        if (nonNull(hearingIdForApplicationToBeEjected) && hearingIdForApplicationToBeEjected.equals(this.hearingId)) {
            eventStreamBuilder.add(ApplicationEjected.applicationEjected()
                    .withApplicationId(applicationId)
                    .withHearingId(hearingIdForApplicationToBeEjected)
                    .withRemovalReason(removalReason)
                    .build());

            return apply(eventStreamBuilder.build());
        }
        return Stream.empty();

    }

    public Stream<Object> removeStartDate(final UUID hearingId, final Boolean unscheduled) {
        if (currentlyAssigned(this.startDate) && (!this.duplicate) && !this.deleted) {
            final StartDateRemovedForHearing.Builder startDateRemovedForHearing = startDateRemovedForHearing()
                    .withHearingId(hearingId);
            ofNullable(unscheduled).filter(v -> v).ifPresent(startDateRemovedForHearing::withUnscheduled);

            return apply(Stream.of(startDateRemovedForHearing.build()));

        } else {
            LOGGER.info("No start date is currently assigned for hearing with id {} so cannot be removed - Ignore", hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> removeStartDate(final UUID hearingId) {
        return removeStartDate(hearingId, null);
    }

    public Stream<Object> removeWeekCommencingDates(final UUID hearingId) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }

        if (currentlyAssigned(this.weekCommencingStartDate) && currentlyAssigned(this.weekCommencingEndDate)) {
            return apply(Stream.of(weekCommencingDateRemovedForHearing()
                    .withHearingId(hearingId)
                    .build()));
        } else {
            LOGGER.info("No week commencing date is currently assigned for hearing with id {} so cannot be removed - Ignore", hearingId);
            return Stream.empty();
        }
    }

    public Stream<Object> markHearingAsDuplicate(final UUID hearingId, final List<UUID> caseIds) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }
        return apply(Stream.of(HearingMarkedAsDuplicate.hearingMarkedAsDuplicate()
                .withHearingId(hearingId)
                .withCaseIds(caseIds)
                .build()));
    }

    private List<String> getCaseAndApplicationIds(final uk.gov.justice.listing.events.Hearing currentHearingEventState) {
        return Stream.concat(ofNullable(currentHearingEventState.getListedCases()).map(Collection::stream).orElseGet(Stream::empty).map(uk.gov.justice.listing.events.ListedCase::getId),
                        ofNullable(currentHearingEventState.getCourtApplications()).map(Collection::stream).orElseGet(Stream::empty).map(uk.gov.justice.listing.events.CourtApplication::getId))
                .map(UUID::toString)
                .collect(toList());
    }

    public Stream<Object> markUnallocatedHearingAsDuplicate(final UUID hearingId) {
        if (duplicate || isAllocated()) {
            return Stream.empty();
        }

        return apply(Stream.of(HearingMarkedAsDuplicate.hearingMarkedAsDuplicate()
                .withHearingId(hearingId)
                .build()));
    }

    private boolean isAllocated() {
        return nonNull(currentHearingEventState) && toBoolean(currentHearingEventState.getAllocated());
    }

    private void updateAllocated(final Boolean allocated) {
        this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing()
                .withValuesFrom(ofNullable(currentHearingEventState).orElse(uk.gov.justice.listing.events.Hearing.hearing().build()))
                .withAllocated(allocated)
                .build();
    }

    private boolean thisHearingContainsDefendant(final uk.gov.moj.cpp.listing.domain.Defendant defendant) {
        return isEmpty(this.prosecutionCaseDefendantOffenceIds) ? FALSE : this.prosecutionCaseDefendantOffenceIds.stream()
                .anyMatch(prosecutionCaseDefendantOffenceId ->
                        prosecutionCaseDefendantOffenceId.getDefendants().stream()
                                .anyMatch(defendantOffenceId ->
                                        defendantOffenceId.getId().equals(defendant.getId())));
    }

    private boolean isCaseContainsDefendant(final UUID caseId, final UUID defendantId) {
        final List<UUID> defendantIds = this.prosecutionCaseDefendants.get(caseId);

        return isNotEmpty(defendantIds) && defendantIds.contains(defendantId);
    }

    private boolean isHearingContainsCase(final UUID caseId) {
        return isEmpty(this.prosecutionCaseDefendantOffenceIds) ? FALSE : this.prosecutionCaseDefendantOffenceIds.stream()
                .anyMatch(prosecutionCaseDefendantOffenceId -> prosecutionCaseDefendantOffenceId.getId().equals(caseId));
    }

    private boolean thisHearingContainsDefendant(final UUID caseId, final UUID defendantId) {
        return isEmpty(this.prosecutionCaseDefendantOffenceIds) ? FALSE : this.prosecutionCaseDefendantOffenceIds.stream()
                .anyMatch(prosecutionCaseDefendantOffenceId ->
                        prosecutionCaseDefendantOffenceId.getId().equals(caseId) && prosecutionCaseDefendantOffenceId.getDefendants().stream().anyMatch(defendantOffenceIds ->
                                defendantOffenceIds.getId().equals(defendantId))
                );
    }

    private boolean thisHearingContainsDefendantAndOffence(final UUID caseId, final UUID defendantId, final UUID offenceId) {
        return isEmpty(this.prosecutionCaseDefendantOffenceIds) ? FALSE : this.prosecutionCaseDefendantOffenceIds.stream()
                .anyMatch(prosecutionCaseDefendantOffenceId ->
                        prosecutionCaseDefendantOffenceId.getId().equals(caseId) && prosecutionCaseDefendantOffenceId.getDefendants().stream().anyMatch(defendantOffenceIds ->
                                defendantOffenceIds.getId().equals(defendantId) && defendantOffenceIds.getOffences().stream().anyMatch(offence ->
                                        offence.getId().equals(offenceId)))
                );
    }

    private boolean isHearingInThePast() {
        return this.endDate != null && LocalDate.now().isAfter(this.endDate);
    }

    private Stream<Object> onAllocationEvents(final Optional<UUID> bookingReference, final List<ProsecutionCaseDefendantOffenceIds> prosecutionCaseDefendantOffenceIds, final Optional<String> source, final Boolean sendNotificationToParties,
                                              final Boolean isNotificationRelatedAllocatedFieldsUpdated, final Boolean isGroupProceedings) {
        if (isAllocated()) {
            return apply(Stream.of(allocatedHearingUpdatedForListingEvent(source, sendNotificationToParties, isNotificationRelatedAllocatedFieldsUpdated)));
        }
        final Stream<Object> allocationEvents = apply(Stream.of(Stream.of(hearingAllocatedForListingEvent(bookingReference, prosecutionCaseDefendantOffenceIds, source, sendNotificationToParties, isNotificationRelatedAllocatedFieldsUpdated, isGroupProceedings))).flatMap(i -> i));
        return concat(allocationEvents, emitYouthCourtListRestrictions());
    }

    public boolean isDuplicateOrDeleted() {
        return this.duplicate || this.deleted;
    }

    public Stream<Object> judiciaryChangedForHearingsStatus() {
        return apply(Stream.of(JudiciaryChangedForHearingsStatus.judiciaryChangedForHearingsStatus()
                .withStatus("Success")
                .build()));
    }

    public Stream<Object> hearingsUpdateCompleted(final Set<UUID> failedHearingIds) {
        final List<UUID> failedIdList = new ArrayList<>(failedHearingIds);
        return apply(Stream.of(HearingsUpdateCompleted
                .hearingsUpdateCompleted()
                .withFailedHearingIds(failedIdList).build()));
    }

    private Stream<Object> onUnallocationEvents(final Optional<String> source) {
        final Stream<Object> appliedBusinessRuleEvents = apply(onUnallocationBusinessRules());
        final HearingUnallocatedForListing unallocateEvent = hearingUnallocatedForListingEvent(source);
        return concat(appliedBusinessRuleEvents, apply(Stream.of(unallocateEvent)));
    }

    private Stream<Object> onUnallocationBusinessRules() {
        // Currently no unallocated business rules to apply
        return Stream.empty();
    }

    public Stream<Object> emitYouthCourtListRestrictions() {
        if (canRestrictYouths()) {
            return emitYouthCourtListRestrictions(getEffectiveHearingDate());
        }
        return Stream.empty();
    }

    // A fixed-date hearing is checked once it can be allocated; a week-commencing hearing has no court room
    // until it is allocated, so it is checked as soon as it has a week-commencing date
    private boolean canRestrictYouths() {
        return canAllocate() || isAllocated() || nonNull(this.weekCommencingStartDate);
    }

    private Stream<Object> emitYouthCourtListRestrictions(final LocalDate effectiveHearingDate) {
        if (isNull(effectiveHearingDate) || isNull(this.currentHearingEventState)) {
            return Stream.empty();
        }

        final List<UUID> under18DefendantIds = getUnder18DefendantIds(effectiveHearingDate);
        final List<UUID> under18SubjectIds = getUnder18CourtApplicationSubjectIds(effectiveHearingDate);
        final List<UUID> under18RespondentIds = getUnder18CourtApplicationRespondentIds(effectiveHearingDate);

        if (under18DefendantIds.isEmpty() && under18SubjectIds.isEmpty() && under18RespondentIds.isEmpty()) {
            return Stream.empty();
        }

        LOGGER.info("Auto-restricting under-18 parties from court list for hearing {}: {} defendant(s), {} subject(s), {} respondent(s)",
                this.hearingId, under18DefendantIds.size(), under18SubjectIds.size(), under18RespondentIds.size());

        return apply(Stream.of(CourtListRestricted.courtListRestricted()
                .withHearingId(this.hearingId)
                .withRestrictCourtList(true)
                .withDefendantIds(under18DefendantIds.isEmpty() ? null : under18DefendantIds)
                .withCourtApplicationSubjectIds(under18SubjectIds.isEmpty() ? null : under18SubjectIds)
                .withCourtApplicationRespondentIds(under18RespondentIds.isEmpty() ? null : under18RespondentIds)
                .build()));
    }

    private List<UUID> getUnder18DefendantIds(final LocalDate effectiveHearingDate) {
        if (isNull(this.currentHearingEventState.getListedCases())) {
            return emptyList();
        }
        return this.currentHearingEventState.getListedCases().stream()
                .filter(listedCase -> nonNull(listedCase.getDefendants()))
                .flatMap(listedCase -> listedCase.getDefendants().stream())
                .filter(defendant -> isUnder18OnHearingDate(defendant.getDateOfBirth(), effectiveHearingDate))
                .filter(defendant -> !toBoolean(defendant.getRestrictFromCourtList()))
                .map(uk.gov.justice.listing.events.Defendant::getId)
                .collect(toList());
    }

    private List<UUID> getUnder18CourtApplicationSubjectIds(final LocalDate effectiveHearingDate) {
        if (isNull(this.currentHearingEventState.getCourtApplications())) {
            return emptyList();
        }
        return this.currentHearingEventState.getCourtApplications().stream()
                .filter(courtApplication -> nonNull(courtApplication.getSubject()))
                .map(uk.gov.justice.listing.events.CourtApplication::getSubject)
                .filter(subject -> nonNull(subject.getId()))
                .filter(subject -> isUnder18OnHearingDate(subject.getDateOfBirth(), effectiveHearingDate))
                .filter(subject -> !toBoolean(subject.getRestrictFromCourtList()))
                .map(ApplicantRespondent::getId)
                .collect(toList());
    }

    private List<UUID> getUnder18CourtApplicationRespondentIds(final LocalDate effectiveHearingDate) {
        if (isNull(this.currentHearingEventState.getCourtApplications())) {
            return emptyList();
        }
        return this.currentHearingEventState.getCourtApplications().stream()
                .filter(courtApplication -> nonNull(courtApplication.getRespondents()))
                .flatMap(courtApplication -> courtApplication.getRespondents().stream())
                .filter(respondent -> nonNull(respondent.getId()))
                .filter(respondent -> isUnder18OnHearingDate(respondent.getDateOfBirth(), effectiveHearingDate))
                .filter(respondent -> !toBoolean(respondent.getRestrictFromCourtList()))
                .map(uk.gov.justice.listing.events.ApplicantRespondent::getId)
                .collect(toList());
    }

    private LocalDate getEffectiveHearingDate() {
        return nonNull(this.startDate) ? this.startDate : this.weekCommencingStartDate;
    }

    private boolean isUnder18OnHearingDate(final String dateOfBirth, final LocalDate hearingDate) {
        if (isBlank(dateOfBirth) || isNull(hearingDate)) {
            return false;
        }
        try {
            return Period.between(LocalDate.parse(dateOfBirth), hearingDate).getYears() < 18;
        } catch (final Exception e) {
            LOGGER.warn("Unable to parse date of birth '{}' for youth check", dateOfBirth, e);
            return false;
        }
    }

    private boolean canAllocate() {
        return canAllocateForMags() || canAllocateForCrown();
    }

    private boolean canAllocateForCrown() {
        final boolean basicCriteria = currentlyAssigned(this.hearingLanguage) && currentlyAssigned(this.jurisdictionType) && JurisdictionType.CROWN.equals(this.jurisdictionType)
                && currentlyAssigned(this.courtRoomId) && currentlyAssigned(this.endDate) && currentlyAssigned(this.startDate);
        if (!basicCriteria) {
            return false;
        }
        // Crown hearings require courtScheduleIds on all hearingDays, and none can be draft
        return hasCourtScheduleIds(this.hearingDays) && noneHasDraftSession(this.hearingDays);
    }

    private boolean noneHasDraftSession(final List<HearingDay> hearingDays) {
        return isNotEmpty(hearingDays) &&
                hearingDays.stream()
                        .noneMatch(HearingDay::isDraft);
    }

    private boolean canAllocateForMags() {
        return currentlyAssigned(this.hearingLanguage) && currentlyAssigned(this.jurisdictionType) && MAGISTRATES.equals(this.jurisdictionType) && hasCourtScheduleIds(this.hearingDays)
                && currentlyAssigned(this.courtRoomId) && currentlyAssigned(this.endDate) && currentlyAssigned(this.startDate);
    }

    private boolean hasCourtScheduleIds(final List<HearingDay> hearingDays) {
        return isNotEmpty(hearingDays) &&
                hearingDays.stream()
                        .allMatch(hearingDay -> nonNull(hearingDay.getCourtScheduleId()));
    }

    @SuppressWarnings({"squid:S1067"})
    private boolean canUnallocate() {
        return isAllocated() && (notCurrentlyAssigned(this.hearingLanguage) || notCurrentlyAssigned(this.courtRoomId)
                || notCurrentlyAssigned(this.jurisdictionType) || notCurrentlyAssigned(this.endDate));
    }

    private boolean notCurrentlyListed() {
        return notCurrentlyAssigned(this.hearingId) && notCurrentlyAssigned(this.type)
                && notCurrentlyAssigned(this.startDate) && notCurrentlyAssigned(this.estimatedMinutes);
    }

    private <T> boolean notCurrentlyAssigned(final T hearingData) {
        return hearingData == null;
    }

    private <T> boolean currentlyAssigned(final T hearingData) {
        return !notCurrentlyAssigned(hearingData);
    }

    private <T> boolean hasChanged(final T currentValue, final T newValue) {
        return !Objects.equals(currentValue, newValue);
    }

    // Helper methods to create events

    private HearingAllocatedForListingV2 hearingAllocatedForListingEvent(final Optional<UUID> bookingReference, List<ProsecutionCaseDefendantOffenceIds> prosecutionCaseDefendantOffenceIds, final Optional<String> source,
                                                                         final Boolean sendNotificationToParties, final Boolean isNotificationRelatedAllocatedFieldsUpdated, final Boolean isGroupProceedings) {

        if (isEmpty(prosecutionCaseDefendantOffenceIds)) {
            prosecutionCaseDefendantOffenceIds = this.prosecutionCaseDefendantOffenceIds;
        }
        return hearingAllocatedForListingV2()
                .withHearingId(this.hearingId)
                .withBookingId(bookingReference.orElse(null))
                .withType(buildHearingType())
                .withEstimatedMinutes(this.estimatedMinutes)
                .withEstimatedDuration(this.estimatedDuration)
                .withCourtCentreId(this.courtCentreId)
                .withJudiciary(this.judiciary.stream()
                        .map(this::buildJudicialRole)
                        .collect(toList()))
                .withHearingLanguage(uk.gov.justice.core.courts.HearingLanguage.valueFor(this.hearingLanguage.toString())
                        .orElseThrow(IllegalArgumentException::new))
                .withJurisdictionType(valueFor(this.jurisdictionType.toString())
                        .orElseThrow(IllegalArgumentException::new))
                .withReportingRestrictionReason(this.reportingRestrictionReason)
                .withCourtRoomId(this.courtRoomId)
                .withHearingDays(convertHearingDaysToEvent(this.hearingDays))
                .withProsecutionCaseDefendantsOffenceIds(isEmpty(prosecutionCaseDefendantOffenceIds) ? null : prosecutionCaseDefendantOffenceIds.stream()
                        .map(lc -> ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(lc.getId())
                                .withGroupId(lc.getGroupId())
                                .withIsGroupMaster(lc.getIsGroupMaster())
                                .withIsGroupMember(lc.getIsGroupMember())
                                .withIsCivil(lc.getIsCivil())
                                .withDefendants(lc.getDefendants().stream()
                                        .filter(defendant -> !defendant.getOffences().isEmpty())
                                        .map(this::buildEventDefendantOffenceIdsV2)
                                        .collect(toList()))
                                .build()
                        ).filter(prosecutionCaseDefendantOffenceIdsV2 -> !prosecutionCaseDefendantOffenceIdsV2.getDefendants().isEmpty())
                        .collect(toList()))
                .withCourtApplicationIds(this.confirmedCourtApplicationIds.isEmpty() ? null : this.confirmedCourtApplicationIds)
                .withUpdateSlot(this.updateSlot)
                .withHasAdjournmentDate(this.hasAdjournmentDate)
                .withApplicationOffenceIds(getAllOffenceIds())
                .withSource(source.orElse(null))
                .withIsGroupProceedings(isGroupProceedings)
                .withNumberOfGroupCases(this.numberOfGroupCases)
                .withSource(source.isPresent() ? source.get() : null)
                .withSendNotificationToParties(sendNotificationToParties)
                .withIsNotificationAllocationFieldUpdated(isNotificationRelatedAllocatedFieldsUpdated)
                .build();
    }


    private uk.gov.justice.listing.events.Type buildHearingType() {
        return uk.gov.justice.listing.events.Type.type()
                .withId(this.type.getId())
                .withDescription(this.type.getDescription())
                .withWelshDescription(this.type.getWelshDescription())
                .build();
    }

    private AllocatedHearingUpdatedForListingV2 allocatedHearingUpdatedForListingEvent(final Optional<String> source, final Boolean sendNotificationToParties, final Boolean isNotificationRelatedAllocatedFieldsUpdated) {

        return allocatedHearingUpdatedForListingV2()
                .withHearingId(this.hearingId)
                .withType(buildHearingType())
                .withEstimatedMinutes(this.estimatedMinutes)
                .withCourtCentreId(this.courtCentreId)
                .withJudiciary(this.judiciary.stream()
                        .map(this::buildJudicialRole)
                        .collect(toList()))
                .withHearingLanguage(uk.gov.justice.core.courts.HearingLanguage.valueFor(this.hearingLanguage.toString())
                        .orElseThrow(IllegalArgumentException::new))
                .withJurisdictionType(valueFor(this.jurisdictionType.toString())
                        .orElseThrow(IllegalArgumentException::new))
                .withReportingRestrictionReason(this.reportingRestrictionReason)
                .withCourtRoomId(this.courtRoomId)
                .withHearingDays(convertHearingDaysToEvent(this.hearingDays))
                .withProsecutionCaseDefendantsOffenceIds(isEmpty(this.prosecutionCaseDefendantOffenceIds) ? null : this.prosecutionCaseDefendantOffenceIds.stream()
                        .map(lc -> uk.gov.justice.listing.events.ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(lc.getId())
                                .withDefendants(lc.getDefendants().stream()
                                        .filter(defendant -> !defendant.getOffences().isEmpty())
                                        .map(this::buildEventDefendantOffenceIdsV2)
                                        .collect(toList()))
                                .build()
                        ).filter(pc -> !pc.getDefendants().isEmpty())
                        .collect(toList()))
                .withCourtApplicationIds(this.confirmedCourtApplicationIds.isEmpty() ? null : this.confirmedCourtApplicationIds)
                .withUpdateSlot(this.updateSlot)
                .withNumberOfGroupCases(this.numberOfGroupCases)
                .withSource(source.isPresent() ? source.get() : null)
                .withSendNotificationToParties(sendNotificationToParties)
                .withIsNotificationAllocationFieldUpdated(isNotificationRelatedAllocatedFieldsUpdated)
                .build();
    }


    private HearingUnallocatedForListing hearingUnallocatedForListingEvent(final Optional<String> source) {
        final boolean isSeeded = nonNull(prosecutionCaseDefendantOffenceIds) &&
                prosecutionCaseDefendantOffenceIds.stream()
                        .flatMap(pc -> pc.getDefendants().stream())
                        .flatMap(defendantOffenceIds -> defendantOffenceIds.getOffences().stream())
                        .anyMatch(o -> nonNull(o.getSeedingHearing()));

        return hearingUnallocatedForListing()
                .withHearingId(this.hearingId)
                .withCourtCentreId(this.courtCentreId)
                .withSeededHearing(isSeeded ? true : null)
                .withSource(source.orElse(null))
                .build();
    }

    private NewDefendantDetailsUpdated defendantDetailsUpdatedEvent(final UUID caseId, final Defendant defendant) {
        return NewDefendantDetailsUpdated.newDefendantDetailsUpdated()
                .withCaseId(caseId)
                .withDefendant(NewDomainToEventConverter.buildNewBaseDefendant(defendant))
                .withHearingId(this.hearingId)
                .build();
    }

    private NewDefendantAddedForCourtProceedings defendantsAddedForCourtProceedings(final UUID caseId, final Defendant defendant) {
        final ZonedDateTime hearingDateTime = getEarliestStartDate();

        return NewDefendantAddedForCourtProceedings.newDefendantAddedForCourtProceedings()
                .withCaseId(caseId)
                .withDefendant(NewDomainToEventConverter.buildDefendant(defendant))
                .withHearingId(this.hearingId)
                .withCourtCentreId(this.courtCentreId)
                .withCourtRoomId(this.courtRoomId)
                .withHearingDateTime(hearingDateTime)
                .build();
    }

    private OffenceUpdated offenceUpdatedEvent(final UUID caseId, final UUID defendantId, final uk.gov.moj.cpp.listing.domain.Offence offence) {
        return OffenceUpdated.offenceUpdated()
                .withOffence(NewDomainToEventConverter.buildOffence(offence))
                .withHearingId(this.hearingId)
                .withCaseId(caseId)
                .withDefendantId(defendantId)
                .build();
    }

    private OffenceDeleted offenceDeletedEvent(final UUID caseId, final SimpleOffence offence) {
        return OffenceDeleted.offenceDeleted()
                .withDefendantId(offence.getDefendantId())
                .withOffenceId(offence.getId())
                .withHearingId(this.hearingId)
                .withCaseId(caseId)
                .build();
    }

    private OffenceAdded offenceAddedEvent(final UUID caseId, final UUID defendantId, final uk.gov.moj.cpp.listing.domain.Offence offence) {
        return OffenceAdded.offenceAdded()
                .withHearingId(this.hearingId)
                .withOffence(NewDomainToEventConverter.buildOffence(offence))
                .withCaseId(caseId)
                .withDefendantId(defendantId)
                .build();
    }

    // Methods to apply aggregate state
    @SuppressWarnings({"squid:S1172"})
    private void onNewDefendantDetailsUpdated(final NewDefendantDetailsUpdated event) {
        if (nonNull(this.currentHearingEventState) && nonNull(currentHearingEventState.getListedCases())) {
            currentHearingEventState.getListedCases().stream()
                    .filter(listedCase -> listedCase.getId().equals(event.getCaseId()))
                    .findFirst()
                    .ifPresent(listedCase -> listedCase.getDefendants().stream().filter(defendant -> defendant.getId().equals(event.getDefendant().getId())).findFirst()
                            .ifPresent(defendant -> {
                                final int index = listedCase.getDefendants().indexOf(defendant);
                                listedCase.getDefendants().set(index, updateEventDefendant(event.getDefendant(), defendant));
                            })
                    );
        }
    }

    @SuppressWarnings({"squid:S1172"})
    private void onOffenceUpdated(final OffenceUpdated offenceUpdated) {
        updateCurrentHearingEventStateWithOffence(offenceUpdated.getCaseId(), offenceUpdated.getDefendantId(), offenceUpdated.getOffence().getId(), offenceUpdated.getOffence());
    }

    @SuppressWarnings({"squid:S1172"})
    private void onCourtApplicationUpdatedForHearing(final CourtApplicationUpdatedForHearing courtApplicationUpdatedForHearing) {
        if (nonNull(this.currentHearingEventState) && nonNull(currentHearingEventState.getCourtApplications())) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withCourtApplications(currentHearingEventState.getCourtApplications().stream()
                            .map(courtApplication -> courtApplication.getId().equals(courtApplicationUpdatedForHearing.getCourtApplication().getId()) ?
                                    courtApplicationUpdatedForHearing.getCourtApplication() : courtApplication)
                            .collect(toList()))
                    .build();
        }
    }

    private void onOffenceAdded(final OffenceAdded offenceAdded) {
        final UUID caseId = offenceAdded.getCaseId();
        final Offence offence = offenceAdded.getOffence();
        final UUID defendantId = offenceAdded.getDefendantId();

        final Optional<DefendantOffenceIds> defendantOffences = getDefendantOffenceIds(caseId, defendantId);
        // the offence was added to case so it is added all future hearings as well. I need to know this offence is a new offence, not seeded or extended from another hearings.
        defendantOffences.ifPresent(defendantOffenceIds -> defendantOffenceIds.getOffences().add(EventToDomainConverter.buildOffenceIdsForNewOffence(offence)));

        updateCurrentHearingEventStateWithOffence(offenceAdded.getCaseId(), offenceAdded.getDefendantId(), null, offenceAdded.getOffence());
    }

    private void onOffenceDeleted(final OffenceDeleted offenceDeleted) {
        final UUID caseId = offenceDeleted.getCaseId();
        final UUID offenceId = offenceDeleted.getOffenceId();
        final UUID defendantId = offenceDeleted.getDefendantId();

        final Optional<DefendantOffenceIds> defendantOffences = getDefendantOffenceIds(caseId, defendantId);

        defendantOffences.ifPresent(defendantOffenceIds -> defendantOffenceIds.getOffences().removeIf(d -> d.getId().equals(offenceId)));

        updateCurrentHearingEventStateWithOffence(offenceDeleted.getCaseId(), offenceDeleted.getDefendantId(), offenceDeleted.getOffenceId(), null);
    }


    @SuppressWarnings({"squid:S3655"})
    private Optional<DefendantOffenceIds> getDefendantOffenceIds(final UUID caseId, final UUID defendantId) {
        if (isEmpty(this.prosecutionCaseDefendantOffenceIds)) {
            return empty();
        }
        final Optional<ProsecutionCaseDefendantOffenceIds> caseDefendants = this.prosecutionCaseDefendantOffenceIds.stream()
                .filter(prosecutionCaseDefendantOffenceId -> prosecutionCaseDefendantOffenceId.getId().equals(caseId))
                .findFirst();

        return caseDefendants.map(pcDefendantOffenceIds ->
                pcDefendantOffenceIds.getDefendants().stream()
                        .filter(defendantOffenceIds -> defendantOffenceIds.getId().equals(defendantId))
                        .findFirst()
        ).orElse(empty());
    }

    private void onNewDefendantAddedForCourtProceedings(final NewDefendantAddedForCourtProceedings event) {

        final UUID caseId = event.getCaseId();
        final UUID defendantId = event.getDefendant().getId();

        final Optional<ProsecutionCaseDefendantOffenceIds> prosecutionCaseDefendantOffenceIdsList = this.prosecutionCaseDefendantOffenceIds.stream()
                .filter(prosecutionCaseDefendantOffenceId -> prosecutionCaseDefendantOffenceId.getId().equals(caseId))
                .findFirst();
        prosecutionCaseDefendantOffenceIdsList.ifPresent(caseDefendantOffences ->
                caseDefendantOffences.getDefendants().add(DefendantOffenceIds.defendantOffenceIds().withId(defendantId).
                        withOffences(event.getDefendant().getOffences().stream().map(EventToDomainConverter::buildOffenceIds).collect(toList())).build())
        );

        if (nonNull(this.currentHearingEventState) && nonNull(currentHearingEventState.getListedCases())) {
            currentHearingEventState.getListedCases().stream()
                    .filter(listedCase -> listedCase.getId().equals(event.getCaseId()))
                    .findFirst()
                    .ifPresent(listedCase -> listedCase.getDefendants().add(event.getDefendant()));
        }

    }

    private void onHearingListed(final HearingListed event) {
        LOGGER.info("onHearingListed() event:{}", event);
        final uk.gov.justice.listing.events.Hearing hearing = event.getHearing();
        this.hearingId = hearing.getId();
        this.type = Type.type()
                .withId(hearing.getType().getId())
                .withDescription(hearing.getType().getDescription())
                .withWelshDescription(hearing.getType().getWelshDescription())
                .build();
        this.startDate = hearing.getStartDate();
        this.endDate = hearing.getEndDate();
        this.estimatedMinutes = coerceToValidDuration(hearing.getEstimatedMinutes());
        this.estimatedDuration = hearing.getEstimatedDuration();
        this.nonSittingDays = hearing.getNonSittingDays();

        if (hearing.getJudiciary() != null) {
            this.judiciary = hearing.getJudiciary().stream().map(jr -> JudicialRole.judicialRole()
                            .withJudicialRoleType(uk.gov.moj.cpp.listing.domain.JudicialRoleType.judicialRoleType()
                                    .withJudiciaryType(jr.getJudicialRoleType().getJudiciaryType())
                                    .withJudicialRoleTypeId(jr.getJudicialRoleType().getJudicialRoleTypeId())
                                    .build())
                            .withJudicialId(jr.getJudicialId())
                            .withIsDeputy(ofNullable(jr.getIsDeputy()))
                            .withIsBenchChairman(ofNullable(jr.getIsBenchChairman()))
                            .build())
                    .filter(Objects::nonNull)
                    .collect(toList());
        }

        this.hearingLanguage = HearingLanguage.valueFor(hearing.getHearingLanguage().toString())
                .orElseThrow(IllegalArgumentException::new);
        this.courtRoomId = hearing.getCourtRoomId();
        this.courtCentreId = hearing.getCourtCentreId();
        if (hearing.getNonDefaultDays() != null) {
            this.nonDefaultDays = hearing.getNonDefaultDays().stream()
                    .map(ndd -> NonDefaultDay.nonDefaultDay().withCourtScheduleId(ofNullable(ndd.getCourtScheduleId()))
                            .withStartTime(ndd.getStartTime())
                            .withDuration(ofNullable(ndd.getDuration()))
                            .build())
                    .collect(toList());
        }
        this.reportingRestrictionReason = hearing.getReportingRestrictionReason();
        this.jurisdictionType = JurisdictionType.valueFor(hearing.getJurisdictionType().name()).orElse(null);
        // Standalone CourtApplication will not have any associated case
        if (nonNull(hearing.getListedCases())) {
            this.prosecutionCaseDefendantOffenceIds = hearing.getListedCases().stream()
                    .map(lc -> ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                            .withId(lc.getId())
                            .withDefendants(lc.getDefendants().stream()
                                    .filter(defendant -> !defendant.getOffences().isEmpty())
                                    .map(this::buildDomainDefendantOffenceIds)
                                    .collect(toList()))
                            .build()
                    ).filter(pcd -> !pcd.getDefendants().isEmpty())
                    .collect(toList());
            hearing.getListedCases().forEach(
                    listedCase -> prosecutionCaseDefendants.put(listedCase.getId(), listedCase.getDefendants().stream()
                            .map(uk.gov.justice.listing.events.Defendant::getId)
                            .collect(toList())));
        }
        this.hearingDays = convertHearingDaysToDomain(hearing.getHearingDays());

        if (hearing.getCourtApplications() != null) {
            this.confirmedCourtApplicationIds = hearing.getCourtApplications().stream().distinct()
                    .map(uk.gov.justice.listing.events.CourtApplication::getId).collect(toList());
            hearing.getCourtApplications().stream().distinct().filter(ca -> isNotEmpty(ca.getOffences())).forEach(courtApplication ->
                    applicationOffenceIds.put(courtApplication.getId(), courtApplication.getOffences().stream().map(Offence::getId).collect(toList())));
        }

        this.hasAdjournmentDate = StringUtils.isNotEmpty(hearing.getAdjournedFromDate());
        this.numberOfGroupCases = hearing.getNumberOfGroupCases();

        this.weekCommencingStartDate = hearing.getWeekCommencingStartDate();
        this.weekCommencingEndDate = hearing.getWeekCommencingEndDate();
        this.weekCommencingDurationInWeeks = hearing.getWeekCommencingDurationInWeeks();

        initialiseCurrentHearingState(hearing);
    }

    private void onAddedCasesForHearing(AddedCasesForHearing event) {
        if (nonNull(event.getUnAllocatedListedCases())) {
            event.getUnAllocatedListedCases().forEach(
                    listedCase -> prosecutionCaseDefendants.put(listedCase.getId(), listedCase.getDefendants().stream()
                            .map(uk.gov.justice.listing.events.Defendant::getId)
                            .collect(toList())));
        }
        if (nonNull(this.currentHearingEventState)) {
            updateCurrentHearingEventStateOnCaseAdded(event.getUnAllocatedListedCases());
        }
    }

    private List<uk.gov.justice.listing.events.HearingDay> mergeHearingDaySequences(final List<uk.gov.justice.listing.events.HearingDay> hearingDaysChangedForHearing, final Map<ZonedDateTime, HearingDay> existingHearingDays) {
        return hearingDaysChangedForHearing.stream()
                .map(cd -> uk.gov.justice.listing.events.HearingDay.hearingDay()
                        .withDurationMinutes(cd.getDurationMinutes())
                        .withEndTime(cd.getEndTime())
                        .withSequence(existingHearingDays.containsKey(cd.getStartTime())
                                ? existingHearingDays.get(cd.getStartTime()).getSequence()
                                : 0)
                        .withHearingDate(cd.getHearingDate())
                        .withStartTime(cd.getStartTime())
                        .withIsCancelled(cd.getIsCancelled())
                        .withCourtScheduleId(cd.getCourtScheduleId())
                        .withCourtRoomId(cd.getCourtRoomId())
                        .withCourtCentreId(cd.getCourtCentreId())
                        .withIsDraft(cd.getIsDraft())
                        .build())
                .collect(toList());
    }

    private List<uk.gov.justice.listing.events.HearingDay> mergePreviouslyChangedCourtRooms(final List<uk.gov.justice.listing.events.HearingDay> hearingDaysChangedForHearing, final Map<LocalDate, HearingDay> existingHearingDays) {
        return hearingDaysChangedForHearing.stream()
                .map(cd -> {
                    final HearingDay existingHearingDay = existingHearingDays.get(cd.getHearingDate());
                    return uk.gov.justice.listing.events.HearingDay.hearingDay()
                            .withDurationMinutes(cd.getDurationMinutes())
                            .withEndTime(cd.getEndTime())
                            .withSequence(cd.getSequence())
                            .withHearingDate(cd.getHearingDate())
                            .withStartTime(cd.getStartTime())
                            .withIsCancelled(cd.getIsCancelled())
                            .withCourtScheduleId(cd.getCourtScheduleId())
                            .withCourtRoomId(existingHearingDay !=null? existingHearingDay.getCourtRoomId(): cd.getCourtRoomId())
                            .withCourtCentreId(existingHearingDay !=null? existingHearingDay.getCourtCentreId(): cd.getCourtCentreId())
                            .withIsDraft(cd.getIsDraft())
                            .build();
                })
                .collect(toList());
    }

    private SequencesResetOnHearingDays createSequencesResetOnHearingDaysEvent(final UUID hearingId) {
        return SequencesResetOnHearingDays.sequencesResetOnHearingDays()
                .withHearingId(hearingId)
                .build();
    }

    private void onTypeChangedForHearing(final TypeChangedForHearing event) {
        this.type = Type.type().withId(event.getType().getId()).withDescription(event.getType().getDescription()).withWelshDescription(event.getType().getWelshDescription()).build();
        if (nonNull(this.currentHearingEventState)) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withType(event.getType())
                    .build();
        }
    }

    private void onStartDateChangedForHearing(final StartDateChangedForHearing event) {
        this.startDate = LocalDate.parse(event.getStartDate());
    }

    private void onEndDateChangedForHearing(final EndDateChangedForHearing event) {
        this.endDate = LocalDate.parse(event.getEndDate());
    }

    private void onWeekCommencingDateChangedForHearing(final WeekCommencingDateChangedForHearing event) {
        updateWeekCommencings(LocalDate.parse(event.getWeekCommencingStartDate()), LocalDate.parse(event.getWeekCommencingEndDate()), event.getWeekCommencingDurationInWeeks());
    }

    private void onNonSittingDaysChangedForHearing(final NonSittingDaysChangedForHearing event) {
        this.nonSittingDays = event.getNonSittingDays();
    }

    private void onNonSittingDaysAssignedToHearing(final NonSittingDaysAssignedToHearing event) {
        this.nonSittingDays = event.getNonSittingDays();
    }

    private void onNonDefaultDaysAssignedToHearing(final NonDefaultDaysAssignedToHearing event) {
        this.nonDefaultDays = convertNonDefaultDaysToDomain(event.getNonDefaultDays());
        this.updateSlot = event.getNonDefaultDays().stream().anyMatch(ndd -> StringUtils.isNotEmpty(ndd.getCourtScheduleId()));
        updateCurrentHearingEventStateWithNonDefaultDays();
    }

    private void onHearingLanguageChanged(final HearingLanguageChangedForHearing event) {
        this.hearingLanguage = HearingLanguage.valueFor(event.getHearingLanguage().toString())
                .orElseThrow(IllegalArgumentException::new);
        if (nonNull(currentHearingEventState)) {
            currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing()
                    .withValuesFrom(currentHearingEventState)
                    .withHearingLanguage(event.getHearingLanguage())
                    .build();
        }
    }

    private void initialiseCurrentHearingState(final uk.gov.justice.listing.events.Hearing hearing) {
        currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing()
                .withValuesFrom(hearing)
                .withEstimatedMinutes(coerceToValidDuration(hearing.getEstimatedMinutes()))
                .withCourtApplications(nonNull(hearing.getCourtApplications()) ? hearing.getCourtApplications().stream().distinct().collect(toList()) : null)
                .build();
    }

    private boolean hasSequenceChanged(final Map<LocalDate, Integer> hearingDaysSequencesMap) {
        return this.hearingDays.stream().anyMatch(d -> ((!hearingDaysSequencesMap.containsKey(d.getHearingDate()))
                || (hearingDaysSequencesMap.containsKey(d.getHearingDate()) && !(hearingDaysSequencesMap.get(d.getHearingDate()).equals(d.getSequence())))));
    }

    private void onNonDefaultDaysChangedForHearing(final NonDefaultDaysChangedForHearing event) {
        this.nonDefaultDays = convertNonDefaultDaysToDomain(event.getNonDefaultDays());
        this.updateSlot = event.getNonDefaultDays().stream().anyMatch(ndd -> StringUtils.isNotEmpty(ndd.getCourtScheduleId()));
        updateCurrentHearingEventStateWithNonDefaultDays();
    }

    private void onHearingDaysChangedForHearing(final HearingDaysChangedForHearing hearingDaysChangedForHearing) {
        updateHearingDays(hearingDaysChangedForHearing.getHearingDays());
    }

    private void onHearingDaysCancelledForHearing(final HearingDaysCancelled hearingDaysCancelled) {
        updateHearingDays(hearingDaysCancelled.getHearingDays());
    }

    private void onJudiciaryAssignedToHearing(final JudiciaryAssignedToHearing event) {
        withJudiary(event.getJudiciary());
        if (nonNull(event.getJudiciaryAssignmentSource())) {
            this.judiciaryAssignmentSource = event.getJudiciaryAssignmentSource().toString();
        }
    }

    private void onJurisdictionChangedForHearing(final JurisdictionChangedForHearing event) {
        this.jurisdictionType = JurisdictionType.valueFor(event.getJurisdictionType().toString())
                .orElseThrow(IllegalArgumentException::new);
        if (nonNull(this.currentHearingEventState)) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withJurisdictionType(event.getJurisdictionType())
                    .build();
        }
    }

    private void onJudiciaryChangedForHearing(final JudiciaryChangedForHearing event) {
        withJudiary(event.getJudiciary());
        List<uk.gov.justice.listing.events.JudicialRole> judiciary = event.getJudiciary();
        if (nonNull(judiciary) && judiciary.isEmpty()) {
            this.judiciaryAssignmentSource = JudiciaryAssignmentSource.AUTO.toString();
        } else if (nonNull(event.getJudiciaryAssignmentSource())) {
            this.judiciaryAssignmentSource = event.getJudiciaryAssignmentSource().toString();
        }
    }

    @SuppressWarnings({"squid:S1172"})
    private void onJudiciaryRemovedFromHearing(final JudiciaryRemovedFromHearing event) {
        this.judiciary = emptyList();
        this.judiciaryAssignmentSource = JudiciaryAssignmentSource.AUTO.toString();
    }

    private void onCourtRoomAssignedToHearing(final CourtRoomAssignedToHearing event) {
        updateCourtRoomId(event.getCourtRoomId());
    }

    private void onCourtCentreChangedForHearing(final CourtCentreChangedForHearing event) {
        this.courtCentreId = event.getCourtCentreId();
        if (nonNull(this.currentHearingEventState)) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withCourtCentreId(courtCentreId).build();
        }
    }

    private void onCourtRoomChangedForHearing(final CourtRoomChangedForHearing event) {
        updateCourtRoomId(event.getCourtRoomId());
    }

    private void onVideoLinkChangedForHearing(final VideoLinkDetailsChangedForHearing event) {
        this.publicListNote = event.getVideoLinkDetails();
        this.hasVideoLink = event.getHasVideoLink();
    }

    private void onVideoLinkAssignedForHearing(final VideoLinkDetailsAssignedForHearing event) {
        this.publicListNote = event.getVideoLinkDetails();
        this.hasVideoLink = event.getHasVideoLink();
    }

    private void onVideoLinkRemovedForHearing(final VideoLinkDetailsRemovedForHearing event) {
        this.publicListNote = null;
        this.hasVideoLink = false;
    }

    private void onVideoLinkChangedForHearing(final VideoLinkChangedForHearing event) {
        this.hasVideoLink = event.getHasVideoLink();
    }

    private void onPublicListNoteChangedForHearing(final PublicListNoteChangedForHearing event) {
        this.publicListNote = event.getPublicListNote();
    }

    private void onPublicListNoteRemovedFromHearing(final PublicListNoteRemovedFromHearing event) {
        this.publicListNote = null;
    }

    @SuppressWarnings({"squid:S1172"})
    private void onCourtRoomRemovedFromHearing(final CourtRoomRemovedFromHearing event) {
        updateCourtRoomId(null);
    }

    @SuppressWarnings({"squid:S1172"})
    private void onSequencesResetOnHearingDays(final SequencesResetOnHearingDays event) {
        if (!this.hearingDays.isEmpty()) {
            this.hearingDays = this.hearingDays.stream()
                    .map(cd -> HearingDay.hearingDay()
                            .withDurationMinutes(cd.getDurationMinutes())
                            .withEndTime(cd.getEndTime())
                            .withSequence(0)
                            .withStartTime(cd.getStartTime())
                            .withHearingDate(cd.getHearingDate())
                            .withIsCancelled(cd.isCancelled())
                            .withCourtScheduleId(cd.getCourtScheduleId())
                            .withCourtRoomId(cd.getCourtRoomId())
                            .withCourtCentreId(cd.getCourtCentreId())
                            .withIsDraft(cd.isDraft())
                            .build())
                    .collect(toList());

            updateCurrentHearingEventStateWithHearingDays();

        }
    }

    @SuppressWarnings({"squid:S1172"})
    private void onEndDateRemovedFromHearing(final EndDateRemovedFromHearing event) {
        this.endDate = null;
    }

    private void onStartDateRemovedForHearing(final StartDateRemovedForHearing event) {
        this.startDate = null;
        final boolean unscheduled = ofNullable(event.getUnscheduled()).orElse(false);
        this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(this.currentHearingEventState)
                .withUnscheduled(unscheduled)
                .build();
    }

    private void onWeekCommencingDateRemovedForHearing(final WeekCommencingDateRemovedForHearing event) {
        updateWeekCommencings(null, null, null);
    }

    private void onHearingDaysSequenced(final HearingDaysSequenced hearingDaysSequenced) {
        updateHearingDays(hearingDaysSequenced.getHearingDays());
    }

    @SuppressWarnings({"squid:S1172"})
    private void onHearingAllocatedForListing(final HearingAllocatedForListing event) {
        updateAllocated(TRUE);

        if (isNotEmpty(event.getProsecutionCaseDefendantsOffenceIds())) {
            this.prosecutionCaseDefendantOffenceIds = event.getProsecutionCaseDefendantsOffenceIds().stream()
                    .map(lc -> ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                            .withId(lc.getId())
                            .withDefendants(lc.getDefendants().stream()
                                    .filter(d -> !d.getOffenceIds().isEmpty())
                                    .map(d -> DefendantOffenceIds.defendantOffenceIds()
                                            .withId(d.getId())
                                            .withOffences(nonNull(d.getOffenceIds()) ?
                                                    d.getOffenceIds().stream().map(offence -> OffenceIds.offenceIds()
                                                            .withId(offence)
                                                            .build()).collect(toList()) : null)
                                            .build())
                                    .collect(toList()))
                            .build()
                    ).filter(pcd -> !pcd.getDefendants().isEmpty())
                    .collect(toList());

            this.prosecutionCaseDefendants.clear();
            event.getProsecutionCaseDefendantsOffenceIds().forEach(
                    prosecutionCase -> this.prosecutionCaseDefendants.put(prosecutionCase.getId(), prosecutionCase.getDefendants().stream()
                            .filter(defendant -> !defendant.getOffenceIds().isEmpty())
                            .map(uk.gov.justice.listing.events.DefendantOffenceIds::getId)
                            .collect(toList())));
        } else {
            this.prosecutionCaseDefendantOffenceIds = emptyList();
        }
    }

    @SuppressWarnings({"squid:S1172"})
    private void onHearingAllocatedForListingV2(final HearingAllocatedForListingV2 event) {
        updateAllocated(TRUE);

        if (isNotEmpty(event.getProsecutionCaseDefendantsOffenceIds())) {
            final Map<UUID, SeedingHearing> seedingHearingMap = getOffencesSeedingHearingMap();

            this.prosecutionCaseDefendantOffenceIds = event.getProsecutionCaseDefendantsOffenceIds().stream()
                    .map(lc -> ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                            .withId(lc.getId())
                            .withDefendants(lc.getDefendants().stream()
                                    .filter(d -> !d.getOffenceIds().isEmpty())
                                    .map(d -> DefendantOffenceIds.defendantOffenceIds()
                                            .withId(d.getId())
                                            .withOffences(nonNull(d.getOffenceIds()) ?
                                                    d.getOffenceIds().stream().map(offence -> OffenceIds.offenceIds()
                                                            .withId(offence.getId())
                                                            .withSeedingHearing(seedingHearingMap.get(offence.getId()))
                                                            .build()).collect(toList()) : null)
                                            .build())
                                    .collect(toList()))
                            .build()
                    ).collect(toList());

            this.prosecutionCaseDefendants.clear();
            event.getProsecutionCaseDefendantsOffenceIds().forEach(
                    prosecutionCase -> this.prosecutionCaseDefendants.put(prosecutionCase.getId(), prosecutionCase.getDefendants().stream()
                            .map(uk.gov.justice.listing.events.DefendantOffenceIdsV2::getId)
                            .collect(toList())));
        } else {
            this.prosecutionCaseDefendantOffenceIds = emptyList();
        }
    }

    /**
     * This method is for seedingHearing for each offences. Map is populated by
     * prosecutionCaseDefendantOffenceIds which is loaded when the hearing listed or updated.
     *
     * @return Map<UUID, SeedingHearing>
     */
    private Map<UUID, SeedingHearing> getOffencesSeedingHearingMap() {
        final Map<UUID, SeedingHearing> seedingHearingMap = new HashMap<>();
        if (isNotEmpty(this.prosecutionCaseDefendantOffenceIds)) {
            this.prosecutionCaseDefendantOffenceIds.stream()
                    .filter(pc -> isNotEmpty(pc.getDefendants()))
                    .forEach(pc -> pc.getDefendants()
                            .forEach(d -> d.getOffences().stream()
                                    .filter(o -> nonNull(o.getSeedingHearing()))
                                    .forEach(o -> seedingHearingMap.put(o.getId(), o.getSeedingHearing()))));
        }
        return seedingHearingMap;
    }

    @SuppressWarnings({"squid:S1172"})
    private void onAllocatedHearingUpdatedForListing(final AllocatedHearingUpdatedForListing event) {
        // Do nothing
    }

    private void onAllocatedHearingUpdatedForListingV2(final AllocatedHearingUpdatedForListingV2 event) {
        // Do nothing
    }

    private void onHearingsUpdateCompleted(final HearingsUpdateCompleted event) {
        // Do nothing
    }


    private void onAllocatedHearingExtendedForListingV2(final AllocatedHearingExtendedForListingV2 event) {
        // Do nothing
    }

    private void onAllocatedHearingExtendedForListing(final AllocatedHearingExtendedForListing event) {
        // Do nothing
    }

    @SuppressWarnings({"squid:S1172"})
    private void onHearingUnallocatedForListing(final HearingUnallocatedForListing event) {
        updateAllocated(FALSE);
    }

    private void onCasesAddedToHearing(final CasesAddedToHearing casesAddedToHearing) {
        this.prosecutionCaseDefendantOffenceIds = ofNullable(this.prosecutionCaseDefendantOffenceIds).orElseGet(ArrayList::new);
        casesAddedToHearing.getUnAllocatedListedCases().forEach(listedCase ->
        {
            final Optional<ProsecutionCaseDefendantOffenceIds> prosecutionCaseDefendantOffenceId =
                    prosecutionCaseDefendantOffenceIds.stream().filter(pc -> pc.getId().equals(listedCase.getId())).findFirst();
            if (prosecutionCaseDefendantOffenceId.isPresent()) {
                listedCase.getDefendants().forEach(defendant ->
                        addDefendantToProsecutionCaseDefendantsOffenceIds(prosecutionCaseDefendantOffenceId, defendant));
            } else {
                addCaseToProsecutionCaseDefendantsOffenceIds(listedCase);
            }
        });

        if (nonNull(this.currentHearingEventState)) {
            updateCurrentHearingEventStateOnCaseAdded(casesAddedToHearing.getUnAllocatedListedCases());
        }
    }

    private void addCaseToProsecutionCaseDefendantsOffenceIds(final uk.gov.justice.listing.events.ListedCase listedCase) {
        prosecutionCaseDefendantOffenceIds.add(ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                .withId(listedCase.getId())
                .withDefendants(listedCase.getDefendants().stream()
                        .filter(defendant -> !defendant.getOffences().isEmpty())
                        .map(this::buildDomainDefendantOffenceIds)
                        .collect(toList()))
                .build());
    }

    private void addDefendantToProsecutionCaseDefendantsOffenceIds(final Optional<ProsecutionCaseDefendantOffenceIds> prosecutionCaseDefendantOffenceId, final uk.gov.justice.listing.events.Defendant defendant) {
        final Optional<DefendantOffenceIds> defendantOffenceId = prosecutionCaseDefendantOffenceId.get().getDefendants().stream()
                .filter(defendantOffenceIds -> defendantOffenceIds.getId().equals(defendant.getId()))
                .findFirst();
        if (defendantOffenceId.isPresent()) {
            defendant.getOffences()
                    .forEach(offence ->
                            addOffenceToProsecutionCaseDefendantsOffenceIds(defendantOffenceId, offence));
        } else {
            prosecutionCaseDefendantOffenceId.get().getDefendants().add(buildDomainDefendantOffenceIds(defendant));
        }
    }

    private void addOffenceToProsecutionCaseDefendantsOffenceIds(final Optional<DefendantOffenceIds> defendantOffenceId, final Offence offence) {
        final Optional<OffenceIds> offenceIds = defendantOffenceId.get().getOffences().stream()
                .filter(o -> o.getId().equals(offence.getId()))
                .findFirst();
        if (!offenceIds.isPresent()) {
            defendantOffenceId.get().getOffences().add(EventToDomainConverter.buildOffenceIds(offence));
        }
    }

    private void onOffencesRemovedFromHearing(final OffencesRemovedFromHearing event) {
        removeSeededOffences(event);
    }

    /**
     * @param event if previous hearings that contains offence id seeded by another hearing, delete
     *              all offences match the seedId and also delete case which all offences seeded by
     *              seedingHearingId but not delete all hearing
     */
    private void removeSeededOffences(final OffencesRemovedFromHearing event) {
        prosecutionCaseDefendantOffenceIds.removeIf(pc -> event.getCaseIdsSeededByOnlySeedingHearingId().contains(pc.getId()));

        prosecutionCaseDefendantOffenceIds.forEach(pc -> pc.getDefendants()
                .forEach(defendantOffenceIds -> defendantOffenceIds.getOffences().removeIf(o -> nonNull(o.getSeedingHearing()) &&
                        event.getSeedingHearingId().equals(o.getSeedingHearing().getSeedingHearingId()))));

        prosecutionCaseDefendantOffenceIds.removeIf(pc -> pc.getDefendants().isEmpty());

        prosecutionCaseDefendants.clear();
        prosecutionCaseDefendantOffenceIds.forEach(pc -> prosecutionCaseDefendants.put(pc.getId(), pc.getDefendants().stream().map(DefendantOffenceIds::getId).collect(toList())));


        if (nonNull(this.currentHearingEventState) && nonNull(currentHearingEventState.getListedCases())) {
            currentHearingEventState.getListedCases().removeIf(pc -> event.getCaseIdsSeededByOnlySeedingHearingId().contains(pc.getId()));

            currentHearingEventState.getListedCases().stream()
                    .flatMap(listedCase -> listedCase.getDefendants().stream())
                    .forEach(defendant -> defendant.getOffences().removeIf(offence -> nonNull(offence.getSeedingHearing()) &&
                            event.getSeedingHearingId().equals(offence.getSeedingHearing().getSeedingHearingId())));

            currentHearingEventState.getListedCases().forEach(listedCase -> listedCase.getDefendants().removeIf(defendant -> defendant.getOffences().isEmpty()));
            currentHearingEventState.getListedCases().removeIf(pc -> pc.getDefendants().isEmpty());

        }
    }


    private List<uk.gov.justice.listing.events.NonDefaultDay> convertNonDefaultDaysToEvents(final List<uk.gov.moj.cpp.listing.domain.NonDefaultDay> nonDefaultDays) {
        return nonDefaultDays.stream()
                .map(ndd -> uk.gov.justice.listing.events.NonDefaultDay.nonDefaultDay()
                        .withStartTime(ndd.getStartTime())
                        .withDuration(ndd.getDuration().orElse(null))
                        .withSession(ndd.getSession().orElse(null))
                        .withOucode(ndd.getOucode().orElse(null))
                        .withCourtScheduleId(ndd.getCourtScheduleId().orElse(null))
                        .withCourtRoomId(ndd.getCourtRoomId().orElse(null))
                        .withRoomId(ndd.getRoomId().orElse(null))
                        .withCourtCentreId(ndd.getCourtCentreId().orElse(null))
                        .build())
                .collect(toList());
    }


    private List<NonDefaultDay> convertNonDefaultDaysToDomain(final List<uk.gov.justice.listing.events.NonDefaultDay> nonDefaultDays) {
        return nonDefaultDays.stream()
                .map(ndd -> NonDefaultDay.nonDefaultDay()
                        .withStartTime(ndd.getStartTime())
                        .withDuration(ofNullable(ndd.getDuration()))
                        .withSession(ofNullable(ndd.getSession()))
                        .withOucode(ofNullable(ndd.getOucode()))
                        .withCourtScheduleId(ofNullable(ndd.getCourtScheduleId()))
                        .withCourtRoomId(ofNullable(ndd.getCourtRoomId()))
                        .withRoomId(ofNullable(ndd.getRoomId()))
                        .withCourtCentreId(ofNullable(ndd.getCourtCentreId()))
                        .build())
                .collect(toList());
    }

    private List<HearingDay> convertHearingDaysToDomain(final List<uk.gov.justice.listing.events.HearingDay> hearingDays) {
        if (isEmpty(hearingDays)) {
            return emptyList();
        }
        return hearingDays.stream()
                .map(cd -> HearingDay.hearingDay()
                        .withCourtScheduleId(cd.getCourtScheduleId())
                        .withDurationMinutes(cd.getDurationMinutes())
                        .withEndTime(cd.getEndTime())
                        .withSequence(cd.getSequence())
                        .withStartTime(cd.getStartTime())
                        .withHearingDate(cd.getHearingDate())
                        .withIsCancelled(cd.getIsCancelled())
                        .withCourtCentreId(cd.getCourtCentreId())
                        .withCourtRoomId(cd.getCourtRoomId())
                        .withIsDraft(cd.getIsDraft())
                        .build())
                .collect(toList());
    }

    /**
     * Convert an aggregate-held {@link HearingDay} to the domain {@link uk.gov.moj.cpp.listing.domain.HearingDay}
     * consumed by assignHearingDaysV2, copying EVERY field verbatim so an unchanged day survives the merge
     * byte-for-byte. Mirrors the field set of convertHearingDaysToDomain / convertDomainToHearingDayEvent
     * (durationMinutes, endTime, hearingDate, sequence, startTime, courtScheduleId, isCancelled, courtCentreId,
     * courtRoomId, isDraft). A silently dropped field here would corrupt an unchanged day.
     */
    private static uk.gov.moj.cpp.listing.domain.HearingDay toDomainHearingDay(final HearingDay existing) {
        return uk.gov.moj.cpp.listing.domain.HearingDay.hearingDay()
                .withDurationMinutes(existing.getDurationMinutes())
                .withEndTime(existing.getEndTime())
                .withHearingDate(existing.getHearingDate())
                .withSequence(existing.getSequence())
                .withStartTime(existing.getStartTime())
                .withCourtScheduleId(Optional.ofNullable(existing.getCourtScheduleId()))
                .withIsCancelled(Optional.ofNullable(existing.isCancelled()))
                .withCourtCentreId(Optional.ofNullable(existing.getCourtCentreId()))
                .withCourtRoomId(Optional.ofNullable(existing.getCourtRoomId()))
                .withIsDraft(Optional.ofNullable(existing.isDraft()))
                .build();
    }

    private List<uk.gov.justice.listing.events.HearingDay> convertDomainToHearingDays(final List<HearingDay> hearingDays) {
        if (isEmpty(hearingDays)) {
            return emptyList();
        }
        return hearingDays.stream()
                .map(cd -> convertDomainToHearingDayEvent(cd))
                .collect(toList());
    }

    private static uk.gov.justice.listing.events.HearingDay convertDomainToHearingDayEvent(final HearingDay cd) {
        return uk.gov.justice.listing.events.HearingDay.hearingDay()
                .withCourtScheduleId(cd.getCourtScheduleId())
                .withDurationMinutes(cd.getDurationMinutes())
                .withEndTime(cd.getEndTime())
                .withSequence(cd.getSequence())
                .withStartTime(cd.getStartTime())
                .withHearingDate(cd.getHearingDate())
                .withIsCancelled(cd.isCancelled())
                .withCourtCentreId(cd.getCourtCentreId())
                .withCourtRoomId(cd.getCourtRoomId())
                .withIsDraft(cd.isDraft())
                .build();
    }

    private List<uk.gov.justice.listing.events.HearingDay> convertHearingDaysToEvent(final List<HearingDay> hearingDays) {
        return hearingDays.stream()
                .map(cd -> uk.gov.justice.listing.events.HearingDay.hearingDay()
                        .withCourtScheduleId(cd.getCourtScheduleId())
                        .withDurationMinutes(getAdjustedDuration(cd.getDurationMinutes()))
                        .withEndTime(cd.getEndTime())
                        .withSequence(cd.getSequence())
                        .withStartTime(cd.getStartTime())
                        .withHearingDate(cd.getHearingDate())
                        .withIsCancelled(cd.isCancelled())
                        .withCourtCentreId(cd.getCourtCentreId())
                        .withCourtRoomId(cd.getCourtRoomId())
                        .withIsDraft(cd.isDraft())
                        .build())
                .collect(toList());
    }

    private List<uk.gov.justice.listing.events.JudicialRole> convertToEvents(final List<uk.gov.moj.cpp.listing.domain.JudicialRole> judicialRoles) {
        return judicialRoles.stream()
                .map(this::buildJudicialRole)
                .collect(toList());
    }

    private List<JudicialRole> convertToDomain(final List<uk.gov.justice.listing.events.JudicialRole> judicialRoles) {
        return judicialRoles.stream()
                .map(jr -> JudicialRole.judicialRole()
                        .withJudicialRoleType(uk.gov.moj.cpp.listing.domain.JudicialRoleType.judicialRoleType()
                                .withJudiciaryType(jr.getJudicialRoleType().getJudiciaryType())
                                .withJudicialRoleTypeId(jr.getJudicialRoleType().getJudicialRoleTypeId())
                                .build())
                        .withJudicialId(jr.getJudicialId())
                        .withIsDeputy(ofNullable(jr.getIsDeputy()))
                        .withIsBenchChairman(ofNullable(jr.getIsBenchChairman()))
                        .withUserId(jr.getUserId())
                        .build())
                .collect(toList());
    }

    private uk.gov.justice.listing.events.JudicialRole buildJudicialRole(final JudicialRole jr) {
        return uk.gov.justice.listing.events.JudicialRole.judicialRole()
                .withIsBenchChairman(jr.getIsBenchChairman().orElse(null))
                .withIsDeputy(jr.getIsDeputy().orElse(null))
                .withJudicialId(jr.getJudicialId())
                .withJudicialRoleType(JudicialRoleType.judicialRoleType()
                        .withJudiciaryType(jr.getJudicialRoleType().getJudiciaryType())
                        .withJudicialRoleTypeId(jr.getJudicialRoleType().getJudicialRoleTypeId().orElse(null))
                        .build())
                .withUserId(jr.getUserId())
                .build();
    }

    private uk.gov.justice.listing.events.DefendantOffenceIds buildEventDefendantOffenceIds(final uk.gov.moj.cpp.listing.domain.DefendantOffenceIds d) {
        return uk.gov.justice.listing.events.DefendantOffenceIds.defendantOffenceIds()
                .withId(d.getId())
                .withOffenceIds(d.getOffences().stream().map(uk.gov.moj.cpp.listing.domain.OffenceIds::getId).collect(toList()))
                .build();
    }

    /**
     * Update hearing for listing command's payload does not have seedingHearing information in the
     * offence level. Offences SeedingHearing map  pulls out from prosecutionCaseDefendantOffenceIds
     * which is stored on HearingListed.
     */
    private uk.gov.justice.listing.events.DefendantOffenceIdsV2 buildEventDefendantOffenceIdsV2(final uk.gov.moj.cpp.listing.domain.DefendantOffenceIds d) {
        final Map<UUID, SeedingHearing> seedingHearingMap = getOffencesSeedingHearingMap();
        return uk.gov.justice.listing.events.DefendantOffenceIdsV2.defendantOffenceIdsV2()
                .withId(d.getId())
                .withOffenceIds(d.getOffences().stream().map(offence -> uk.gov.justice.listing.events.OffenceIds.offenceIds()
                        .withId(offence.getId())
                        .withSeedingHearing(seedingHearingMap.containsKey(offence.getId()) ? NewDomainToEventConverter.buildSeedingHearing(seedingHearingMap.get(offence.getId())).get() : null)
                        .build()).collect(toList()))
                .build();
    }


    private uk.gov.moj.cpp.listing.domain.DefendantOffenceIds buildDomainDefendantOffenceIds(final uk.gov.justice.listing.events.Defendant d) {
        return uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                .withId(d.getId())
                .withOffences(d.getOffences().stream()
                        .map(EventToDomainConverter::buildOffenceIds)
                        .collect(toList()))
                .build();
    }

    private List<HearingLanguageNeeds> getHearingLanguageNeedsForAllApplicants(final List<CourtApplicationPartyListingNeeds> courtApplicationPartyListingNeeds) {
        return courtApplicationPartyListingNeeds.stream().filter(
                v -> v.getHearingLanguageNeeds().isPresent()).map(v -> v.getHearingLanguageNeeds().get()).collect(toList());
    }

    private void onCaseEjected(final CaseEjected caseEjected) {
        if (nonNull(this.currentHearingEventState) && nonNull(this.currentHearingEventState.getListedCases())) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withListedCases(currentHearingEventState.getListedCases().stream()
                            .map(listedCase -> listedCase.getId().equals(caseEjected.getProsecutionCaseId()) ? uk.gov.justice.listing.events.ListedCase.listedCase().withValuesFrom(listedCase)
                                    .withIsEjected(true).build() : listedCase)
                            .collect(toList()))
                    .build();
        }
    }

    private void onApplicationEjected(final ApplicationEjected applicationEjected) {
        if (nonNull(this.currentHearingEventState) && nonNull(this.currentHearingEventState.getCourtApplications())) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withCourtApplications(currentHearingEventState.getCourtApplications().stream()
                            .map(ap -> ap.getId().equals(applicationEjected.getApplicationId()) ? uk.gov.justice.listing.events.CourtApplication.courtApplication().withValuesFrom(ap)
                                    .withIsEjected(true).build() : ap)
                            .collect(toList()))
                    .build();
        }
    }

    private void onHearingDaysWithoutCourtCentreCorrected(final HearingDaysWithoutCourtCentreCorrected hearingDaysWithoutCourtCentreCorrected) {
        final List<uk.gov.justice.listing.events.HearingDay> correctedHearingDays = hearingDaysWithoutCourtCentreCorrected.getHearingDays();

        if (isEmpty(correctedHearingDays) || isEmpty(this.hearingDays)) {
            return;
        }

        final UUID centreId = correctedHearingDays.get(0).getCourtCentreId();
        final UUID roomId = correctedHearingDays.get(0).getCourtRoomId();

        correctHearingDaysWithoutCourtCentre(ofNullable(centreId), ofNullable(roomId));

        if (isNotEmpty(this.nonDefaultDays)) {
            correctNonDefaultDaysWithoutCourtCentre(ofNullable(centreId), ofNullable(roomId));
        }

    }

    private void onHearingDayCourtScheduleUpdated(final HearingDayCourtScheduleUpdated hearingDayCourtScheduleUpdated) {
        mergeCourtScheduleIdsByHearingDate(hearingDayCourtScheduleUpdated.getHearingDayCourtSchedules());
    }

    private void onCrownHearingMigratedToCourtSchedule(final CrownHearingMigratedToCourtschedule crownHearingMigratedToCourtschedule) {
        mergeCourtScheduleIdsByHearingDate(crownHearingMigratedToCourtschedule.getHearingDayCourtSchedules());
    }

    private void mergeCourtScheduleIdsByHearingDate(final List<HearingDayCourtSchedule> hearingDayCourtSchedules) {
        if (isEmpty(hearingDayCourtSchedules) || isEmpty(hearingDays)) {
            return;
        }

        final Map<LocalDate, UUID> scheduledHearingDateMap = new HashMap<>();
        hearingDayCourtSchedules.forEach(
                hd -> scheduledHearingDateMap.put(hd.getHearingDate(), hd.getCourtScheduleId()));

        if (isNotEmpty(hearingDays)) {
            hearingDays.replaceAll(hd -> {
                final UUID scheduleIdFromCourtScheduler = scheduledHearingDateMap.get(hd.getHearingDate());
                if (scheduleIdFromCourtScheduler != null && !scheduleIdFromCourtScheduler.equals(hd.getCourtScheduleId())) {
                    return HearingDay.hearingDay()
                            .withValuesFrom(hd)
                            .withCourtScheduleId(scheduleIdFromCourtScheduler)
                            .build();
                }
                return hd;
            });

            updateCurrentHearingEventStateWithHearingDays();

        }

        if (isNotEmpty(nonDefaultDays)) {
            nonDefaultDays.replaceAll(nd -> {
                final UUID scheduleIdFromCourtScheduler = scheduledHearingDateMap.get(nd.getStartTime().toLocalDate());
                if (scheduleIdFromCourtScheduler != null
                        && !scheduleIdFromCourtScheduler.toString().equals(nd.getCourtScheduleId().orElse(null))) {
                    return NonDefaultDay.nonDefaultDay()
                            .withValuesFrom(nd)
                            .withCourtScheduleId(Optional.of(scheduleIdFromCourtScheduler.toString()))
                            .build();
                }
                return nd;
            });
            updateCurrentHearingEventStateWithNonDefaultDays();

        }

    }

    private void correctHearingDaysWithoutCourtCentre(final Optional<UUID> centreId, final Optional<UUID> roomId) {
        this.hearingDays.replaceAll(hearingDay -> HearingDay.hearingDay()
                .withCourtCentreId(hearingDay.getCourtCentreId() == null ? centreId.orElse(null) : hearingDay.getCourtCentreId())
                .withCourtRoomId(hearingDay.getCourtRoomId() == null ? roomId.orElse(null) : hearingDay.getCourtRoomId())
                .withCourtScheduleId(hearingDay.getCourtScheduleId())
                .withDurationMinutes(hearingDay.getDurationMinutes())
                .withEndTime(hearingDay.getEndTime())
                .withHearingDate(hearingDay.getHearingDate())
                .withSequence(hearingDay.getSequence())
                .withStartTime(hearingDay.getStartTime())
                .withIsCancelled(hearingDay.isCancelled())
                .build());
        updateCurrentHearingEventStateWithHearingDays();
    }

    private void correctNonDefaultDaysWithoutCourtCentre(final Optional<UUID> centreId, final Optional<UUID> roomId) {
        this.nonDefaultDays.replaceAll(nonDefaultDay -> NonDefaultDay.nonDefaultDay()
                .withCourtScheduleId(nonDefaultDay.getCourtScheduleId())
                .withSession(nonDefaultDay.getSession())
                .withDuration(nonDefaultDay.getDuration())
                .withStartTime(nonDefaultDay.getStartTime())
                .withCourtRoomId(nonDefaultDay.getCourtRoomId())
                .withOucode(nonDefaultDay.getOucode())
                .withRoomId(nonDefaultDay.getRoomId().map(Optional::of).orElse(roomId.map(UUID::toString)))
                .withCourtCentreId(nonDefaultDay.getCourtCentreId().map(Optional::of).orElse(centreId.map(UUID::toString))).build());
    }

    @SuppressWarnings({"squid:S1172"})
    private void onCaseUpdateDefendantProceedingsUpdated(final CaseUpdateDefendantProceedingsUpdated caseUpdateDefendantProceedingsUpdated) {
        this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                .withListedCases(ofNullable(currentHearingEventState.getListedCases()).map(Collection::stream).orElseGet(Stream::empty)
                        .map(listedCase -> listedCase.getId().equals(caseUpdateDefendantProceedingsUpdated.getProsecutionCase().getId()) ?
                                buildListedCase(caseUpdateDefendantProceedingsUpdated.getProsecutionCase(), emptyList()) : listedCase)
                        .collect(toList()))
                .build();
    }

    private void onHearingMarkedAsDuplicate(final HearingMarkedAsDuplicate hearingMarkedAsDuplicate) {
        duplicate = true;
    }

    private void onAllocatedHearingDeleted(final AllocatedHearingDeleted allocatedHearingDeleted) {
        duplicate = true;
    }

    private void onUnallocatedHearingDeleted(final UnallocatedHearingDeleted allocatedHearingDeleted) {
        duplicate = true;
    }

    private void onHearingDeleted(final HearingDeleted hearingDeleted) {
        if (isDeletingMergedUnAllocatedHearing(hearingDeleted)) {
            deleted = true;
            this.currentHearingEventState = null;
        }
    }

    private void onHearingResultStatusUpdated(final HearingResultStatusUpdated event) {
        this.resulted = true;
    }

    private void onHearingListedCaseUpdated(final HearingListedCaseUpdated event) {
        LOGGER.info("onHearingListedCaseUpdated() event:{}", event);
        final uk.gov.justice.listing.events.Hearing hearing = event.getHearing();

        this.hearingId = hearing.getId();
        this.type = Type.type()
                .withId(hearing.getType().getId())
                .withDescription(hearing.getType().getDescription())
                .withWelshDescription(hearing.getType().getDescription())
                .build();
        this.startDate = hearing.getStartDate();
        this.endDate = hearing.getEndDate();
        this.estimatedMinutes = hearing.getEstimatedMinutes();
        this.nonSittingDays = hearing.getNonSittingDays();

        if (hearing.getJudiciary() != null) {
            this.judiciary = hearing.getJudiciary().stream().map(jr -> JudicialRole.judicialRole()
                            .withJudicialRoleType(uk.gov.moj.cpp.listing.domain.JudicialRoleType.judicialRoleType()
                                    .withJudiciaryType(jr.getJudicialRoleType().getJudiciaryType())
                                    .withJudicialRoleTypeId(jr.getJudicialRoleType().getJudicialRoleTypeId())
                                    .build())
                            .withJudicialId(jr.getJudicialId())
                            .withIsDeputy(ofNullable(jr.getIsDeputy()))
                            .withIsBenchChairman(ofNullable(jr.getIsBenchChairman()))
                            .build())
                    .filter(Objects::nonNull)
                    .collect(toList());
        }

        this.hearingLanguage = HearingLanguage.valueFor(hearing.getHearingLanguage().toString())
                .orElseThrow(IllegalArgumentException::new);
        this.courtRoomId = hearing.getCourtRoomId();
        this.courtCentreId = hearing.getCourtCentreId();
        if (hearing.getNonDefaultDays() != null) {
            this.nonDefaultDays = hearing.getNonDefaultDays().stream()
                    .map(ndd -> NonDefaultDay.nonDefaultDay()
                            .withStartTime(ndd.getStartTime())
                            .withDuration(ofNullable(ndd.getDuration()))
                            .build())
                    .collect(toList());
        }
        this.reportingRestrictionReason = hearing.getReportingRestrictionReason();
        this.jurisdictionType = JurisdictionType.valueFor(hearing.getJurisdictionType().name()).orElse(null);
        // Standalone CourtApplication will not have any associated case

        if (nonNull(hearing.getListedCases())) {
            this.prosecutionCaseDefendantOffenceIds = ofNullable(this.prosecutionCaseDefendantOffenceIds).orElseGet(ArrayList::new);
            event.getUnAllocatedListedCases().stream()
                    .map(lc -> ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                            .withId(lc.getId())
                            .withDefendants(lc.getDefendants().stream()
                                    .filter(defendant -> !defendant.getOffences().isEmpty())
                                    .map(this::buildDomainDefendantOffenceIds)
                                    .collect(toList()))
                            .build()
                    ).filter(pcd -> !pcd.getDefendants().isEmpty())
                    .forEach(this.prosecutionCaseDefendantOffenceIds::add);
        }
        this.hearingDays = convertHearingDaysToDomain(hearing.getHearingDays());

        if (hearing.getCourtApplications() != null) {
            this.confirmedCourtApplicationIds = hearing.getCourtApplications().stream()
                    .map(uk.gov.justice.listing.events.CourtApplication::getId).collect(toList());
        }
        if (!event.getUnAllocatedListedCases().isEmpty()) {
            unAllocatedListedCases.addAll(event.getUnAllocatedListedCases().stream().map(EventAggregateConverter::buildAggregateListedCase).collect(toList()));
        }
        if (nonNull(hearing.getNumberOfGroupCases())) {
            this.numberOfGroupCases = hearing.getNumberOfGroupCases();
        }
        initialiseCurrentHearingState(hearing);
    }

    private AllocatedHearingExtendedForListingV2 allocatedHearingExtendedForListingEvent(final uk.gov.justice.listing.events.Hearing unallocatedHearing, final boolean fullExtension, final Boolean sendNotificationToParties) {

        return allocatedHearingExtendedForListingV2()
                .withHearingId(this.hearingId)
                .withType(buildHearingType())
                .withEstimatedMinutes(this.estimatedMinutes)
                .withCourtCentreId(this.courtCentreId)
                .withJudiciary(this.judiciary.stream()
                        .map(this::buildJudicialRole)
                        .collect(toList()))
                .withHearingLanguage(uk.gov.justice.core.courts.HearingLanguage.valueFor(this.hearingLanguage.toString())
                        .orElseThrow(IllegalArgumentException::new))
                .withJurisdictionType(valueFor(this.jurisdictionType.toString())
                        .orElseThrow(IllegalArgumentException::new))
                .withReportingRestrictionReason(this.reportingRestrictionReason)
                .withCourtRoomId(this.courtRoomId)
                .withHearingDays(convertHearingDaysToEvent(this.hearingDays))
                .withProsecutionCaseDefendantsOffenceIds(isEmpty(this.prosecutionCaseDefendantOffenceIds) ? null : this.prosecutionCaseDefendantOffenceIds.stream()
                        .map(lc -> uk.gov.justice.listing.events.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                                .withId(lc.getId())
                                .withDefendants(lc.getDefendants().stream()
                                        .filter(defendant -> !defendant.getOffences().isEmpty())
                                        .map(this::buildEventDefendantOffenceIds)
                                        .collect(toList()))
                                .build()
                        ).filter(pcd -> !pcd.getDefendants().isEmpty())
                        .collect(toList()))
                .withCourtApplicationIds(this.confirmedCourtApplicationIds.isEmpty() ? null : this.confirmedCourtApplicationIds)
                .withUnAllocatedListedCases(this.unAllocatedListedCases.isEmpty() ? null : this.unAllocatedListedCases.stream().map(EventAggregateConverter::buildEventListedCase).collect(toList()))
                .withExistingHearingId(unallocatedHearing.getId())
                .withFullExtension(fullExtension)
                .withSendNotificationToParties(sendNotificationToParties)
                .build();
    }

    public Stream<Object> addCasesForHearing(final List<ProsecutionCase> prosecutionCases, final List<UUID> shadowListedOffences) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }
        final Stream<Object> addedCasesEvents = apply(Stream.of(AddedCasesForHearing.addedCasesForHearing()
                .withUnAllocatedListedCases(prosecutionCases.stream()
                        .map(prosecutionCase -> buildListedCase(prosecutionCase, shadowListedOffences))
                        .collect(Collectors.toList()))
                .withHearingId(hearingId)
                .build()));
        return concat(addedCasesEvents, emitYouthCourtListRestrictions());
    }

    public Stream<Object> raiseHearingDaysWithoutCourtCentreCorrected(final UUID hearingId, final List<uk.gov.justice.listing.events.HearingDay> hearingDays) {
        return apply(Stream.of(HearingDaysWithoutCourtCentreCorrected.hearingDaysWithoutCourtCentreCorrected()
                .withId(hearingId)
                .withHearingDays(hearingDays)
                .build()));
    }

    public Stream<Object> raiseHearingDayCourtSchedulesUpdated(UUID hearingId,
                                                               List<HearingDayCourtSchedule> hearingDayCourtSchedules) {
        return apply(Stream.of(HearingDayCourtScheduleUpdated.hearingDayCourtScheduleUpdated()
                .withHearingId(hearingId)
                .withHearingDayCourtSchedules(hearingDayCourtSchedules)
                .build()));
    }

    public Stream<Object> raiseCrownHearingMigratedToCourtSchedule(UUID hearingId,
                                                                   List<HearingDayCourtSchedule> hearingDayCourtSchedules) {
        return apply(Stream.of(CrownHearingMigratedToCourtschedule.crownHearingMigratedToCourtschedule()
                .withHearingId(hearingId)
                .withHearingDayCourtSchedules(hearingDayCourtSchedules)
                .build()));
    }


    public Stream<Object> changeNextHearingDate(final UUID hearingId) {
        Stream<Object> events = Stream.empty();
        if (nonNull(hearingDays)) {
            final Set<UUID> seedingHearingIds = prosecutionCaseDefendantOffenceIds.stream()
                    .flatMap(pc -> pc.getDefendants().stream())
                    .flatMap(defendantOffenceIds -> defendantOffenceIds.getOffences().stream())
                    .filter(offenceIds -> nonNull(offenceIds.getSeedingHearing()))
                    .map(offenceIds -> offenceIds.getSeedingHearing().getSeedingHearingId())
                    .collect(Collectors.toSet());

            for (final UUID seedingHearingId : seedingHearingIds) {
                events = concat(events, Stream.of(NextHearingDayChanged.nextHearingDayChanged()
                        .withHearingId(hearingId)
                        .withSeedingHearingId(seedingHearingId)
                        .withHearingStartDate(getEarliestHearingStartDate())
                        .build()));
            }

        }
        return events;
    }

    public Stream<Object> deleteCourtApplicationHearing(final UUID hearingId) {
        return apply(Stream.of(CourtApplicationHearingDeleted.courtApplicationHearingDeleted()
                .withHearingId(hearingId)
                .build()
        ));
    }

    public Stream<Object> setHearingResultStatus(final UUID hearingId) {
        if(nonNull(this.currentHearingEventState)) {
            return apply(Stream.of(HearingResultStatusUpdated.hearingResultStatusUpdated()
                    .withHearingId(hearingId)
                    .build()
            ));
        }
        return Stream.empty();
    }

    private ZonedDateTime getEarliestHearingStartDate() {
        return hearingDays.stream().min(comparing(HearingDay::getStartTime)).get().getStartTime();
    }

    /**
     * remove all offences which seeded by previous hearing and unallocate to hearing
     *
     * @param seedingHearingId
     * @param hearingId
     * @return caseIdsSeededByOnlySeedingHearingId : List for cases which all offences  seeded by
     * only seedingHearing Id
     */
    private Stream<Object> getOffencesRemovedFromHearingStream(final UUID seedingHearingId, final UUID hearingId) {

        final List<UUID> caseIdsSeededByOnlyOtherHearings = prosecutionCaseDefendantOffenceIds.stream()
                .filter(pc -> pc.getDefendants().stream()
                        .flatMap(d -> d.getOffences().stream())
                        .filter(offence -> nonNull(offence.getSeedingHearing()))
                        .anyMatch(offence -> isNotSeededOffenceBySeedId(seedingHearingId, offence)))
                .map(ProsecutionCaseDefendantOffenceIds::getId)
                .collect(toList());

        final List<UUID> caseIdsExtendedByOtherHearings = prosecutionCaseDefendantOffenceIds.stream()
                .filter(pc -> pc.getDefendants().stream()
                        .flatMap(d -> d.getOffences().stream())
                        .anyMatch(offence -> !ofNullable(offence.getIsNewOffence()).orElse(false) && isNull(offence.getSeedingHearing())))
                .map(ProsecutionCaseDefendantOffenceIds::getId)
                .collect(toList());

        final List<UUID> caseIdsSeededBySeedingHearingId = prosecutionCaseDefendantOffenceIds.stream()
                .filter(pc -> !caseIdsSeededByOnlyOtherHearings.contains(pc.getId()) && !caseIdsExtendedByOtherHearings.contains(pc.getId()))
                .map(ProsecutionCaseDefendantOffenceIds::getId)
                .collect(toList());

        final Set<UUID> offencesSeededBySeedingHearing = getOffencesFromSeededHearingAndNew(seedingHearingId);

        final Stream.Builder<Object> eventStreamBuilder = Stream.builder();

        if(isNotEmpty(offencesSeededBySeedingHearing)) {
            eventStreamBuilder.add(OffencesRemovedFromHearing.offencesRemovedFromHearing()
                    .withHearingId(hearingId)
                    .withSeedingHearingId(seedingHearingId)
                    .withCaseIdsSeededByOnlySeedingHearingId(caseIdsSeededBySeedingHearingId)
                    .withUnallocated(!isAllocated())
                    .withSeededOffences(offencesSeededBySeedingHearing.stream().toList())
                    .build());
        }

        if (isAllocated() && (MAGISTRATES == jurisdictionType || JurisdictionType.CROWN == jurisdictionType)) {
            eventStreamBuilder.add(availableSlotsForHearingFreed()
                    .withHearingId(hearingId).build());
        }

        return apply(eventStreamBuilder.build());
    }

    // If a new offence has been added to hearing we need to remove them with seeded offences.
    private Set<UUID> getOffencesFromSeededHearingAndNew(final UUID seedingHearingId) {
        final List<UUID> caseIdsSeededBySeededHearing = prosecutionCaseDefendantOffenceIds.stream()
                .filter(pc -> pc.getDefendants().stream()
                        .flatMap(d -> d.getOffences().stream())
                        .filter(offence -> nonNull(offence.getSeedingHearing()))
                        .anyMatch(offence -> isSeededOffenceBySeedId(seedingHearingId, offence)))
                .map(ProsecutionCaseDefendantOffenceIds::getId)
                .collect(toList());

        final Set<UUID> offencesSeededBySeedingHearing = prosecutionCaseDefendantOffenceIds.stream()
                .filter(pc -> caseIdsSeededBySeededHearing.contains(pc.getId()))
                .flatMap(pc -> pc.getDefendants().stream())
                .flatMap(defendantOffenceIds -> defendantOffenceIds.getOffences().stream())
                .filter(offenceIds -> isSeededOffenceBySeedId(seedingHearingId, offenceIds)) // We need to remove the offence resulted by the seeded hearing.
                .map(OffenceIds::getId)
                .collect(Collectors.toSet());

        prosecutionCaseDefendantOffenceIds.stream()
                .filter(pc -> caseIdsSeededBySeededHearing.contains(pc.getId()))
                .flatMap(pc -> pc.getDefendants().stream())
                .filter(def -> isThereOffenceToDelete(def, offencesSeededBySeedingHearing))
                .forEach(def -> def.getOffences().forEach(offenceIds -> offencesSeededBySeedingHearing.add(offenceIds.getId()))); // remove new offence if there is no other offence under defendant


        return offencesSeededBySeedingHearing;
    }

    private static boolean isThereOffenceToDelete(final DefendantOffenceIds def, final Set<UUID> offencesSeededBySeedingHearing) {

        List<OffenceIds> offences = def.getOffences().stream().filter(offenceIds -> !offencesSeededBySeedingHearing.contains(offenceIds.getId())).toList();
        if(offences.isEmpty()){
            return false;
        }
        return offences.stream().allMatch(offenceIds -> ofNullable(offenceIds.getIsNewOffence()).orElse(false));
    }

    private boolean isNotSeededOffenceBySeedId(final UUID seedingHearingId, final uk.gov.moj.cpp.listing.domain.OffenceIds offence) {
        return isNull(offence.getSeedingHearing()) || !offence.getSeedingHearing().getSeedingHearingId().equals(seedingHearingId);
    }

    private boolean isSeededOffenceBySeedId(final UUID seedingHearingId, final uk.gov.moj.cpp.listing.domain.OffenceIds offence) {
        return !isNotSeededOffenceBySeedId(seedingHearingId, offence);
    }

    private Stream<Object> freeCancelledHearingDaySlots(final UUID hearingId, final List<HearingDay> hearingDaysFromAggregate) {
        if (MAGISTRATES != jurisdictionType) {
            return Stream.empty();
        }
        //TODO:This needs to be address because in mags we won't have any nondefault days.
        // noncancelled Hearingdays should be retained and slots should be payed back for cancelled ones.
        final List<NonDefaultDay> nonDefaultDaysToRetain = hearingDaysFromAggregate.stream()
                .filter(hearingDay -> !hearingDay.isCancelled())
                .flatMap(hearingDayNotCancelled -> this.nonDefaultDays.stream().filter(matchingNonDefaultDay(hearingDayNotCancelled)))
                .collect(toList());

        if (nonDefaultDaysToRetain.isEmpty()) {
            LOGGER.info("Could not find any non default days to be retained for hearing {}", hearingId);
            return Stream.empty();
        }

        return Stream.of(nonDefaultDaysChangedForHearing()
                .withHearingId(hearingId)
                .withNonDefaultDays(convertNonDefaultDaysToEvents(nonDefaultDaysToRetain))
                .withIsPublicEvent(true)
                .build());
    }

    private List<HearingDay> getAggregateHearingDaysAsCancelledFromCommand(final List<uk.gov.justice.listing.events.HearingDay> hearingDaysFromCommand) {
        final List<HearingDay> updatedHearingDaysWithAggregateState = newArrayList();

        this.hearingDays.forEach(hearingDayFromAggregate -> {
            final Optional<uk.gov.justice.listing.events.HearingDay> matchedOptionalHearingDayInCommand = hearingDaysFromCommand.stream().filter(matchingHearingDay(hearingDayFromAggregate)).findFirst();
            final boolean cancelled = matchedOptionalHearingDayInCommand
                    .map(uk.gov.justice.listing.events.HearingDay::getIsCancelled)
                    .orElseGet(hearingDayFromAggregate::isCancelled);
            updatedHearingDaysWithAggregateState.add(buildHearingDayWithCancelledStatus(hearingDayFromAggregate, cancelled));
        });
        return updatedHearingDaysWithAggregateState;
    }

    private Predicate<NonDefaultDay> matchingNonDefaultDay(final HearingDay hearingDayFromAggregate) {
        return nonDefaultDay -> nonDefaultDay.getStartTime().toLocalDate().equals(hearingDayFromAggregate.getHearingDate());
    }

    private Predicate<uk.gov.justice.listing.events.HearingDay> matchingHearingDay(final HearingDay hearingDayFromAggregate) {
        return hearingDayInCommand -> hearingDayInCommand.getHearingDate().equals(hearingDayFromAggregate.getHearingDate());
    }

    private HearingDay buildHearingDayWithCancelledStatus(final HearingDay hearingDayInAggregate, final boolean cancelled) {
        return HearingDay.hearingDay()
                .withValuesFrom(hearingDayInAggregate)
                .withIsCancelled(cancelled)
                .build();
    }

    private ZonedDateTime getEarliestStartDate() {
        if (CollectionUtils.isEmpty(hearingDays)) {
            return null;
        }
        return hearingDays.stream()
                .map(HearingDay::getStartTime)
                .sorted()
                .findFirst().orElse(null);
    }

    private List<UUID> getAllOffenceIds() {
        final List<UUID> allOffenceIds = new ArrayList<>();
        applicationOffenceIds.forEach((uuid, uuids) -> allOffenceIds.addAll(uuids));
        return allOffenceIds;
    }

    /**
     * HearingDeleted event is moved with DD-14484 To block the event replay from marking the
     * historic hearings as deleted, we need to make sure the hearingId provided is matching with
     * the hearingId in the aggregate which will verify the unallocated hearing is being deleted.
     *
     * @param hearingDeleted Contains id of the unallocated and merged hearing to be marked as
     *                       deleted.
     * @return boolean
     */
    private boolean isDeletingMergedUnAllocatedHearing(final HearingDeleted hearingDeleted) {
        return hearingId.equals(hearingDeleted.getHearingIdToBeDeleted());
    }

    private void updateCourtRoomId(final UUID courtRoomId) {
        this.courtRoomId = courtRoomId;
        if (nonNull(this.currentHearingEventState)) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withCourtRoomId(courtRoomId).build();
        }
    }

    private void updateCurrentHearingEventStateWithOffence(UUID caseId, UUID defendantId, UUID oldOffenceId, Offence newOffence) {
        if (nonNull(this.currentHearingEventState)) {
            this.currentHearingEventState.getListedCases().stream()
                    .filter(listedCase -> listedCase.getId().equals(caseId))
                    .flatMap(listedCase -> listedCase.getDefendants().stream())
                    .filter(defendant -> defendant.getId().equals(defendantId))
                    .findFirst()
                    .ifPresent(defendant -> {
                        if (nonNull(oldOffenceId) && nonNull(newOffence)) {
                            defendant.getOffences().stream().filter(offence -> offence.getId().equals(oldOffenceId)).findFirst()
                                    .ifPresent(offence -> {
                                        final int index = defendant.getOffences().indexOf(offence);
                                        defendant.getOffences().set(index, newOffence);
                                    });
                        } else if (nonNull(oldOffenceId)) {
                            defendant.getOffences().removeIf(offence -> offence.getId().equals(oldOffenceId));
                        } else if (nonNull(newOffence)) {
                            defendant.getOffences().add(newOffence);
                        }
                    });
            currentHearingEventState.getListedCases().forEach(listedCase -> listedCase.getDefendants().removeIf(defendant -> defendant.getOffences().isEmpty()));
            currentHearingEventState.getListedCases().removeIf(pc -> pc.getDefendants().isEmpty());
        }
    }

    private void updateHearingDays(final List<uk.gov.justice.listing.events.HearingDay> hearingDays) {
        this.hearingDays = convertHearingDaysToDomain(hearingDays);
        recalculateEstimatedMinutesFromHearingDays();
        updateCurrentHearingEventStateWithHearingDays();
    }

    // Preserve pre-initialised / duration-less state so HearingListed's estimatedMinutes isn't clobbered to 0.
    private void recalculateEstimatedMinutesFromHearingDays() {
        if (isEmpty(this.hearingDays)) {
            return;
        }
        int total = this.hearingDays.stream()
                .map(HearingDay::getDurationMinutes)
                .filter(d -> nonNull(d))
                .mapToInt(Integer::intValue)
                .sum();
        if (total > 0) {
            this.estimatedMinutes = total;
        }
    }

    // Invariant: estimatedMinutes must be a real duration. 0 and 1 are treated as sentinel-invalid
    // throughout the enrichment layer (see HearingDurationEnrichmentService.hasInvalidEstimatedMinutes),
    // so coerce them here too for any path that bypasses enrichment (unscheduled, split).
    private static Integer coerceToValidDuration(final Integer estimatedMinutes) {
        if (estimatedMinutes == null || estimatedMinutes == 0 || estimatedMinutes == 1) {
            return DEFAULT_MIN_MINUTES;
        }
        return estimatedMinutes;
    }

    private static final int DEFAULT_MIN_MINUTES = 20;

    private void updateCurrentHearingEventStateWithHearingDays() {
        if (nonNull(this.currentHearingEventState)) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withHearingDays(convertDomainToHearingDays(this.hearingDays))
                    .withEstimatedMinutes(this.estimatedMinutes)
                    .build();
        }
    }

    private void updateCurrentHearingEventStateWithNonDefaultDays() {
        if (nonNull(this.currentHearingEventState)) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withNonDefaultDays(convertNonDefaultDaysToEvents(this.nonDefaultDays)).build();
        }
    }

    private void withJudiary(final List<uk.gov.justice.listing.events.JudicialRole> judiciary) {
        this.judiciary = convertToDomain(judiciary);
        if (nonNull(this.currentHearingEventState)) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withJudiciary(convertToEvents(this.judiciary)).build();
        }
    }

    private void updateWeekCommencings(final LocalDate weekCommencingStartDate, final LocalDate weekCommencingEndDate, final Integer weekCommencingDurationInWeeks) {
        this.weekCommencingStartDate = weekCommencingStartDate;
        this.weekCommencingEndDate = weekCommencingEndDate;
        this.weekCommencingDurationInWeeks = weekCommencingDurationInWeeks;

        if (nonNull(this.currentHearingEventState)) {
            this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing().withValuesFrom(currentHearingEventState)
                    .withWeekCommencingStartDate(this.weekCommencingStartDate)
                    .withWeekCommencingEndDate(this.weekCommencingEndDate)
                    .withWeekCommencingDurationInWeeks(this.weekCommencingDurationInWeeks)
                    .build();
        }
    }

    private void removeOffences(final List<UUID> offenceIds2) {
        removeOffencesFromProsecutionCaseDefendantOffenceIds(offenceIds2);

        if (nonNull(this.currentHearingEventState) && nonNull(this.currentHearingEventState.getListedCases())) {
            removeOffencesFromCurrentHearingEventState(offenceIds2);
        }
    }

    private void removeOffencesFromProsecutionCaseDefendantOffenceIds(final List<UUID> offenceIds2) {
        prosecutionCaseDefendantOffenceIds.stream()
                .flatMap(obj -> obj.getDefendants().stream())
                .forEach(def -> def.getOffences().removeIf(offenceIds -> offenceIds2.stream().anyMatch(uuid -> uuid.equals(offenceIds.getId()))));
        prosecutionCaseDefendantOffenceIds.forEach(listedCase -> listedCase.getDefendants().removeIf(defendant -> defendant.getOffences().isEmpty()));
        prosecutionCaseDefendantOffenceIds.removeIf(pc -> pc.getDefendants().isEmpty());

        prosecutionCaseDefendantOffenceIds
                .forEach(obj -> obj.getDefendants().removeIf(defendant -> defendant.getOffences().isEmpty()));
        prosecutionCaseDefendantOffenceIds.removeIf(lc -> lc.getDefendants().isEmpty());
    }

    private void removeOffencesFromCurrentHearingEventState(final List<UUID> offenceIds2) {
        currentHearingEventState.getListedCases().stream()
                .flatMap(listedCase -> listedCase.getDefendants().stream())
                .forEach(defendant -> defendant.getOffences().removeIf(offence -> offenceIds2.contains(offence.getId())));

        currentHearingEventState.getListedCases().forEach(listedCase -> listedCase.getDefendants().removeIf(defendant -> defendant.getOffences().isEmpty()));
        currentHearingEventState.getListedCases().removeIf(pc -> pc.getDefendants().isEmpty());
    }


    /**
     * This method is responsible for merging cases, defendants and offences between
     * HearingListingNeeds which is passed in payload and hearing in aggregate. Since the case can
     * be splitted at case, defendant and offence levels when we are merging here we need to compare
     * at every level and merge it back.
     *
     * @param listedCases Listed cases from event payload
     */
    @SuppressWarnings("squid:S1188")
    private void updateCurrentHearingEventStateOnCaseAdded(final List<uk.gov.justice.listing.events.ListedCase> listedCases) {
        if (nonNull(this.currentHearingEventState.getListedCases()) && nonNull(listedCases)) {

            listedCases.forEach(prosecutionCase -> {

                final Optional<uk.gov.justice.listing.events.ListedCase> matchingCaseOptional = this.currentHearingEventState.getListedCases().stream().filter(hearingCase -> hearingCase.getId().equals(prosecutionCase.getId())).findFirst();
                if (matchingCaseOptional.isPresent()) {

                    prosecutionCase.getDefendants().forEach(defendant -> {

                        final Optional<uk.gov.justice.listing.events.Defendant> matchingDefendantOptional = this.currentHearingEventState.getListedCases().stream()
                                .flatMap(hearingCase -> hearingCase.getDefendants().stream())
                                .filter(hearingCaseDefendant -> hearingCaseDefendant.getId().equals(defendant.getId()))
                                .findFirst();

                        if (matchingDefendantOptional.isPresent()) {
                            final Set<Offence> offenceSet = new HashSet<>(matchingDefendantOptional.get().getOffences());
                            offenceSet.addAll(defendant.getOffences().stream().filter(offence1 -> offenceSet.stream().noneMatch(offence2 -> offence2.getId().equals(offence1.getId()))).collect(toList()));
                            matchingDefendantOptional.get().getOffences().clear();
                            matchingDefendantOptional.get().getOffences().addAll(offenceSet);

                        } else {
                            matchingCaseOptional.get().getDefendants().add(defendant);
                        }
                    });

                } else {
                    this.currentHearingEventState.getListedCases().add(prosecutionCase);
                }

            });
        }
    }

    public uk.gov.justice.listing.events.Hearing getCurrentHearingEventState() {
        return currentHearingEventState;
    }

    public boolean getIsSummonsApprovedExists() {
        return isSummonsApprovedExists;
    }

    public String getJudiciaryAssignmentSource() {
        return judiciaryAssignmentSource;
    }

    public Boolean isNotificationRelatedAllocatedFieldsUpdated(final List<uk.gov.justice.listing.commands.HearingDay> updatedHearingDays) {
        if (isNotEmpty(updatedHearingDays) && (notCurrentlyAssigned(this.hearingDays) || this.hearingDays.isEmpty())) {
            return true;
        }

        if (hasChanged(this.hearingDays, updatedHearingDays)) {
            final Optional<uk.gov.justice.listing.commands.HearingDay> updatedDays = updatedHearingDays.stream()
                    .filter(updatedDay -> hearingDays.stream()
                            .anyMatch(originalDay -> !Objects.equals(updatedDay.getCourtCentreId(), originalDay.getCourtCentreId()) ||
                                    !Objects.equals(updatedDay.getCourtRoomId(), originalDay.getCourtRoomId()) ||
                                    !Objects.equals(updatedDay.getStartTime(), originalDay.getStartTime())))
                    .findAny();
            return updatedDays.isPresent();
        }
        return false;
    }


    public Stream<Object> removeCaseFromGroupCases(final UUID hearingId, final UUID groupId,
                                                   final ListedCase removedCase,
                                                   final ListedCase newGroupMaster,
                                                   final Integer numberOfGroupCases) {
        if (this.duplicate || this.deleted) {
            return Stream.empty();
        }
        final uk.gov.justice.listing.events.ListedCase removedListedCase = NewDomainToEventConverter.buildListedCase(removedCase);
        final Stream<Object> caseRemovedEvents = apply(Stream.of(CaseRemovedFromGroupCases.caseRemovedFromGroupCases()
                .withHearingId(hearingId)
                .withGroupId(groupId)
                .withRemovedCase(removedListedCase)
                .withNewGroupMaster(nonNull(newGroupMaster) ? NewDomainToEventConverter.buildListedCase(newGroupMaster) : null)
                .withNumberOfGroupCases(numberOfGroupCases)
                .build()));
        return concat(caseRemovedEvents, emitYouthCourtListRestrictionsForRemovedCase(hearingId, removedListedCase));
    }

    // The removed case is listed on its own again, rebuilt from progression with every restriction flag false,
    // so restrict its under-18 defendants - gated like every other youth path, after which allocation does it
    private Stream<Object> emitYouthCourtListRestrictionsForRemovedCase(final UUID hearingId, final uk.gov.justice.listing.events.ListedCase removedCase) {
        // The handler runs this for every hearing of the master case, so skip ones already held
        if (isHearingInThePast() || !canRestrictYouths() || isNull(removedCase.getDefendants())) {
            return Stream.empty();
        }
        final LocalDate effectiveHearingDate = getEffectiveHearingDate();
        final List<UUID> under18DefendantIds = removedCase.getDefendants().stream()
                .filter(defendant -> isUnder18OnHearingDate(defendant.getDateOfBirth(), effectiveHearingDate))
                .map(uk.gov.justice.listing.events.Defendant::getId)
                .collect(toList());
        if (under18DefendantIds.isEmpty()) {
            return Stream.empty();
        }

        LOGGER.info("Auto-restricting {} under-18 defendant(s) of case {} removed from group cases for hearing {}",
                under18DefendantIds.size(), removedCase.getId(), hearingId);

        return apply(Stream.of(CourtListRestricted.courtListRestricted()
                .withHearingId(hearingId)
                .withRestrictCourtList(true)
                .withDefendantIds(under18DefendantIds)
                .build()));
    }

    private void onCaseRemovedFromGroupCases(final CaseRemovedFromGroupCases caseRemovedFromGroupCases) {
        // CAD-947: progression sends the remaining group size; without it the count is left unchanged
        if (nonNull(caseRemovedFromGroupCases.getNumberOfGroupCases())) {
            this.numberOfGroupCases = caseRemovedFromGroupCases.getNumberOfGroupCases();
        }
        if (isNotEmpty(this.unAllocatedListedCases)) {
            final UUID removedCaseId = caseRemovedFromGroupCases.getRemovedCase().getId();
            if (this.unAllocatedListedCases.stream()
                    .anyMatch(lc -> removedCaseId.equals(lc.getId()))) {
                updateListedCase(this.unAllocatedListedCases, removedCaseId, FALSE, FALSE);
            }

            if (nonNull(caseRemovedFromGroupCases.getNewGroupMaster())) {
                final UUID newGroupMasterId = caseRemovedFromGroupCases.getNewGroupMaster().getId();
                if (this.unAllocatedListedCases.stream()
                        .anyMatch(lc -> newGroupMasterId.equals(lc.getId()))) {
                    updateListedCase(this.unAllocatedListedCases, newGroupMasterId, TRUE, TRUE);
                }
            }
        }
    }

    private void updateListedCase(final List<uk.gov.moj.cpp.listing.domain.aggregate.ListedCase> cases,
                                  final UUID caseId, final Boolean isGroupMember, final Boolean isGroupMaster) {
        final uk.gov.moj.cpp.listing.domain.aggregate.ListedCase updatedCase =
                uk.gov.moj.cpp.listing.domain.aggregate.ListedCase.listedCase()
                        .withValuesFrom(cases.stream()
                                .filter(lc -> lc.getId().equals(caseId))
                                .findFirst().get())
                        .withIsGroupMember(isGroupMember)
                        .withIsGroupMaster(isGroupMaster)
                        .build();
        cases.removeIf(lc -> lc.getId().equals(caseId));
        cases.add(updatedCase);
    }

    private boolean isLinkedToCase(final uk.gov.justice.listing.events.CourtApplication ap, final UUID caseId) {
       final List<UUID> linkedCases = ap.getLinkedCaseIds();
       if(CollectionUtils.isEmpty(linkedCases)){
          return false;
       }
       return linkedCases.contains(caseId);
    }

    @VisibleForTesting
    public List<ProsecutionCaseDefendantOffenceIds> getProsecutionCaseDefendantOffenceIds() {
        return prosecutionCaseDefendantOffenceIds;
    }

    @VisibleForTesting
    void onCourtApplicationAddedForHearing(final uk.gov.justice.listing.events.CourtApplicationAddedForHearing courtApplicationAddedForHearing) {
        final uk.gov.justice.listing.events.CourtApplication app = courtApplicationAddedForHearing.getCourtApplication();
        if (app != null && !confirmedCourtApplicationIds.contains(app.getId())) {
            confirmedCourtApplicationIds.add(app.getId());
        }
        if (nonNull(this.currentHearingEventState) && nonNull(app)) {
            if (isNull(this.currentHearingEventState.getCourtApplications())) {
                this.currentHearingEventState = uk.gov.justice.listing.events.Hearing.hearing()
                        .withValuesFrom(currentHearingEventState)
                        .withCourtApplications(new ArrayList<>())
                        .build();
            }
            final List<uk.gov.justice.listing.events.CourtApplication> existingApps =
                    this.currentHearingEventState.getCourtApplications();
            if (existingApps.stream().noneMatch(ca -> app.getId().equals(ca.getId()))) {
                existingApps.add(app);
            }
        }
    }
}
