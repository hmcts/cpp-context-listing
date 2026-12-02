package uk.gov.moj.cpp.listing.domain.aggregate;

import static java.time.LocalDate.now;
import static java.time.ZoneOffset.UTC;
import static java.time.format.DateTimeFormatter.ofPattern;
import static java.util.Collections.emptyList;
import static java.util.Collections.singletonList;
import static java.util.Optional.empty;
import static java.util.Optional.of;
import static java.util.UUID.randomUUID;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.hasItems;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static uk.gov.justice.core.courts.JurisdictionType.CROWN;
import static uk.gov.justice.core.courts.ProsecutionCase.prosecutionCase;
import static uk.gov.justice.core.courts.ProsecutionCaseIdentifier.prosecutionCaseIdentifier;
import static uk.gov.justice.services.test.utils.core.random.RandomGenerator.STRING;
import static uk.gov.moj.cpp.listing.domain.JurisdictionType.MAGISTRATES;

import uk.gov.justice.core.courts.CourtCentre;
import uk.gov.justice.core.courts.HearingLanguage;
import uk.gov.justice.core.courts.ProsecutionCase;
import uk.gov.justice.core.courts.ProsecutionCaseIdentifier;
import uk.gov.justice.listing.events.AddedCasesForHearing;
import uk.gov.justice.listing.events.CaseRemovedFromGroupCases;
import uk.gov.justice.listing.events.AllocatedHearingDeleted;
import uk.gov.justice.listing.events.AllocatedHearingExtendedForListingV2;
import uk.gov.justice.listing.events.AllocatedHearingUpdatedForListingV2;
import uk.gov.justice.listing.events.ApplicantRespondent;
import uk.gov.justice.listing.events.ApplicationEjected;
import uk.gov.justice.listing.events.AvailableSlotsForHearingFreed;
import uk.gov.justice.listing.events.CaseEjected;
import uk.gov.justice.listing.events.CaseIdentifier;
import uk.gov.justice.listing.events.CaseIdentifierUpdated;
import uk.gov.justice.listing.events.CasesAddedToHearing;
import uk.gov.justice.listing.events.CourtApplicationAddedForHearing;
import uk.gov.justice.listing.events.CourtApplicationUpdatedForHearing;
import uk.gov.justice.listing.events.CourtListRestricted;
import uk.gov.justice.listing.events.CourtRoomRemovedFromHearing;
import uk.gov.justice.listing.events.CrownHearingMigratedToCourtschedule;
import uk.gov.justice.listing.events.HearingDayCourtSchedule;
import uk.gov.justice.listing.events.HearingDayCourtScheduleUpdated;
import uk.gov.justice.listing.events.CourtRoomRemovedFromHearing;
import uk.gov.justice.listing.events.Defendant;
import uk.gov.justice.listing.events.DefendantCourtProceedingsUpdatedV2;
import uk.gov.justice.listing.events.DefendantLegalaidStatusUpdatedForHearing;
import uk.gov.justice.listing.events.DefendantOffenceIds;
import uk.gov.justice.listing.events.DefendantOffenceIdsV2;
import uk.gov.justice.listing.events.HearingAllocatedForListing;
import uk.gov.justice.listing.events.HearingAllocatedForListingV2;
import uk.gov.justice.listing.events.HearingDay;
import uk.gov.justice.listing.events.HearingDayCourtSchedule;
import uk.gov.justice.listing.events.HearingDaysChangedForHearing;
import uk.gov.justice.listing.events.NonDefaultDaysChangedForHearing;
import uk.gov.justice.listing.events.HearingDeleted;
import uk.gov.justice.listing.events.HearingListed;
import uk.gov.justice.listing.events.HearingListedCaseUpdated;
import uk.gov.justice.listing.events.HearingMarkedAsDeleted;
import uk.gov.justice.listing.events.HearingMarkedAsDuplicate;
import uk.gov.justice.listing.events.HearingRequestedForListing;
import uk.gov.justice.listing.events.HearingResultStatusUpdated;
import uk.gov.justice.listing.events.HearingUnallocatedCourtroomRemoved;
import uk.gov.justice.listing.events.JudiciaryAssignedToHearing;
import uk.gov.justice.listing.events.JudiciaryAssignmentSource;
import uk.gov.justice.listing.events.JudiciaryChangedForHearing;
import uk.gov.justice.listing.events.JudiciaryChangedForHearingsStatus;
import uk.gov.justice.listing.events.JudiciaryRemovedFromHearing;
import uk.gov.justice.listing.events.Marker;
import uk.gov.justice.listing.events.NewDefendantAddedForCourtProceedings;
import uk.gov.justice.listing.events.NewDefendantDetailsUpdated;
import uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing;
import uk.gov.justice.listing.events.Offence;
import uk.gov.justice.listing.events.OffenceAdded;
import uk.gov.justice.listing.events.OffenceDeleted;
import uk.gov.justice.listing.events.OffenceIds;
import uk.gov.justice.listing.events.OffencesRemovedFromExistingAllocatedHearing;
import uk.gov.justice.listing.events.OffencesRemovedFromExistingUnallocatedHearing;
import uk.gov.justice.listing.events.OffencesRemovedFromHearing;
import uk.gov.justice.listing.events.ProsecutionCaseDefendantOffenceIds;
import uk.gov.justice.listing.events.ProsecutionCaseDefendantOffenceIdsV2;
import uk.gov.justice.listing.events.SeedingHearing;
import uk.gov.justice.listing.events.SequencesResetOnHearingDays;
import uk.gov.justice.listing.events.StartDateChangedForHearing;
import uk.gov.justice.listing.events.StatementOfOffence;
import uk.gov.justice.listing.events.UnallocatedHearingDeleted;
import uk.gov.justice.listing.events.WeekCommencingDateChangedForHearing;
import uk.gov.justice.services.common.converter.JsonObjectToObjectConverter;
import uk.gov.moj.cpp.listing.domain.CourtApplication;
import uk.gov.moj.cpp.listing.domain.CourtApplicationPartyListingNeeds;
import uk.gov.moj.cpp.listing.domain.CourtCentreDefaults;
import uk.gov.moj.cpp.listing.domain.JudicialRole;
import uk.gov.moj.cpp.listing.domain.JudicialRoleType;
import uk.gov.moj.cpp.listing.domain.JurisdictionType;
import uk.gov.moj.cpp.listing.domain.ListedCase;
import uk.gov.moj.cpp.listing.domain.NonDefaultDay;
import uk.gov.moj.cpp.listing.domain.Type;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.hamcrest.CoreMatchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;


@ExtendWith(MockitoExtension.class)
class HearingAggregateTest {

    @InjectMocks
    private Hearing hearing;

    private final Integer defaultDuration = 30;
    private final LocalTime defaultStartTime = LocalTime.parse("10:00");

    private final UUID hearingId = randomUUID();
    private final Type type = Type.type().withDescription("First Hearing").withId(randomUUID()).build();
    private final int estimateMinutes = 30;
    private final String estimatedDuration = "1 week";
    private final List<ListedCase> listedCases = emptyList();
    private final UUID courtCentreId = randomUUID();
    private final List<JudicialRole> judiciary = emptyList();
    private final UUID courtRoomId = randomUUID();
    private final String listingDirections = null;
    private final JurisdictionType jurisdictionType = MAGISTRATES;
    private final String prosecutorDatesToAvoid = null;
    private final String reportingRestrictionReason = null;
    private LocalDate endDate = null;
    private final CourtCentreDefaults courtCentreDefaults = CourtCentreDefaults.courtCentreDefaults().withCourtCentreId(courtCentreId).withDefaultDuration(defaultDuration).withDefaultStartTime(defaultStartTime).build();
    private final List<CourtApplication> courtApplications = emptyList();
    private final List<CourtApplicationPartyListingNeeds> courtApplicationPartyListingNeeds = emptyList();
    private final Optional<String> adjournedFromDate = of(now().format(ofPattern("yyyy-MM-dd")));
    private final Optional<LocalDate> weekCommencingStartDate = empty();
    private final Optional<LocalDate> weekCommencingEndDate = empty();
    private final Optional<Integer> weekCommencingDurationInWeeks = empty();
    private final Boolean isSlotsBooked = false;

    private ZonedDateTime startDate;
    private List<NonDefaultDay> nonDefaultDays;
    private List<LocalDate> nonSittingDays;
    private List<uk.gov.moj.cpp.listing.domain.HearingDay> hearingDays;

    private final LocalTime preferredStartTime = LocalTime.parse("12:00");
    private final Integer preferredDuration = 45;

    private JsonObjectToObjectConverter jsonObjectConverter = new JsonObjectToObjectConverter();

    private static final Logger LOGGER = Logger.getLogger(HearingAggregateTest.class.getName());

    @Test
    void shouldRaiseCrownHearingMigratedToCourtScheduleEvent() {
        final UUID courtScheduleId = randomUUID();
        final LocalDate hearingDate = now();
        final List<HearingDayCourtSchedule> schedules =
                singletonList(new HearingDayCourtSchedule(courtScheduleId, hearingDate));

        final List<Object> events = hearing.raiseCrownHearingMigratedToCourtSchedule(hearingId, schedules)
                .toList();

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(CrownHearingMigratedToCourtschedule.class));
        final CrownHearingMigratedToCourtschedule event = (CrownHearingMigratedToCourtschedule) events.get(0);
        assertThat(event.getHearingId(), is(hearingId));
        assertThat(event.getHearingDayCourtSchedules(), hasSize(1));
        assertThat(event.getHearingDayCourtSchedules().get(0).getCourtScheduleId(), is(courtScheduleId));
        assertThat(event.getHearingDayCourtSchedules().get(0).getHearingDate(), is(hearingDate));
    }
    @Test
    public void shouldOnlySetCourtScheduleIdOnMatchingDayLeavingAllOtherHearingDayAndNonDefaultDayFieldsUnchanged() {
        final LocalDate migratedDate = LocalDate.of(2027, 8, 17);
        final LocalDate untouchedDate = LocalDate.of(2027, 8, 18);
        final ZonedDateTime migratedStart = ZonedDateTime.of(migratedDate, LocalTime.of(10, 0), UTC);
        final ZonedDateTime untouchedStart = ZonedDateTime.of(untouchedDate, LocalTime.of(10, 0), UTC);

        final UUID oldScheduleId1 = randomUUID();
        final UUID oldScheduleId2 = randomUUID();
        final UUID newScheduleId = randomUUID();
        final UUID roomId1 = randomUUID();
        final UUID roomId2 = randomUUID();
        final UUID centreId1 = randomUUID();
        final UUID centreId2 = randomUUID();

        // Seed hearingDays (+ currentHearingEventState) with two CROWN days, each already carrying a courtScheduleId.
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().withDescription("First Hearing").build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(List.of(
                                HearingDay.hearingDay().withHearingDate(migratedDate).withStartTime(migratedStart)
                                        .withDurationMinutes(60).withCourtScheduleId(oldScheduleId1)
                                        .withCourtRoomId(roomId1).withCourtCentreId(centreId1).build(),
                                HearingDay.hearingDay().withHearingDate(untouchedDate).withStartTime(untouchedStart)
                                        .withDurationMinutes(90).withCourtScheduleId(oldScheduleId2)
                                        .withCourtRoomId(roomId2).withCourtCentreId(centreId2).build()))
                        .build())
                .build());

        // Seed full-fidelity nonDefaultDays (session/oucode/duration/courtScheduleId) matching the same two days.
        hearing.apply(NonDefaultDaysAssignedToHearing.nonDefaultDaysAssignedToHearing()
                .withHearingId(hearingId)
                .withIsPublicEvent(false)
                .withNonDefaultDays(List.of(
                        uk.gov.justice.listing.events.NonDefaultDay.nonDefaultDay()
                                .withStartTime(migratedStart).withDuration(60).withSession("AM").withOucode("OU1")
                                .withCourtScheduleId(oldScheduleId1.toString()).build(),
                        uk.gov.justice.listing.events.NonDefaultDay.nonDefaultDay()
                                .withStartTime(untouchedStart).withDuration(90).withSession("PM").withOucode("OU2")
                                .withCourtScheduleId(oldScheduleId2.toString()).build()))
                .build());

        // Migrate: supply a new courtScheduleId only for the first day.
        hearing.raiseCrownHearingMigratedToCourtSchedule(hearingId,
                        singletonList(new HearingDayCourtSchedule(newScheduleId, migratedDate)))
                .collect(Collectors.toList());

        final uk.gov.justice.listing.events.Hearing state = hearing.getCurrentHearingEventState();

        // --- hearingDays: only the matching day's courtScheduleId changes; everything else is preserved ---
        final HearingDay migratedDay = state.getHearingDays().stream()
                .filter(hd -> migratedDate.equals(hd.getHearingDate())).findFirst().get();
        final HearingDay untouchedDay = state.getHearingDays().stream()
                .filter(hd -> untouchedDate.equals(hd.getHearingDate())).findFirst().get();

        assertThat(migratedDay.getCourtScheduleId(), is(newScheduleId));
        assertThat(migratedDay.getCourtRoomId(), is(roomId1));
        assertThat(migratedDay.getCourtCentreId(), is(centreId1));
        assertThat(migratedDay.getDurationMinutes(), is(60));
        assertThat(untouchedDay.getCourtScheduleId(), is(oldScheduleId2));
        assertThat(untouchedDay.getCourtRoomId(), is(roomId2));
        assertThat(untouchedDay.getCourtCentreId(), is(centreId2));

        // --- nonDefaultDays: same guarantee, including the non-courtScheduleId fields (session/oucode/duration) ---
        final uk.gov.justice.listing.events.NonDefaultDay migratedNonDefaultDay = state.getNonDefaultDays().stream()
                .filter(nd -> migratedDate.equals(nd.getStartTime().toLocalDate())).findFirst().get();
        final uk.gov.justice.listing.events.NonDefaultDay untouchedNonDefaultDay = state.getNonDefaultDays().stream()
                .filter(nd -> untouchedDate.equals(nd.getStartTime().toLocalDate())).findFirst().get();

        assertThat(migratedNonDefaultDay.getCourtScheduleId(), is(newScheduleId.toString()));
        assertThat(migratedNonDefaultDay.getSession(), is("AM"));
        assertThat(migratedNonDefaultDay.getOucode(), is("OU1"));
        assertThat(migratedNonDefaultDay.getDuration(), is(60));
        assertThat(untouchedNonDefaultDay.getCourtScheduleId(), is(oldScheduleId2.toString()));
        assertThat(untouchedNonDefaultDay.getSession(), is("PM"));
        assertThat(untouchedNonDefaultDay.getOucode(), is("OU2"));
    }




    @Test
    public void shouldCalculateHearingDaysWithStartDateAndMultipleNonDefaultDays() {
        startDate = ZonedDateTime.of(now(), defaultStartTime, UTC).plusDays(2);
        nonDefaultDays = Stream.of(
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(2)).withDuration(of(preferredDuration)).build(),
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(4)).withDuration(of(defaultDuration)).build(),
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), defaultStartTime, UTC).plusDays(6)).withDuration(of(preferredDuration)).build())
                .collect(Collectors.toList());

        hearingDays = nonDefaultDays.stream()
                .map(nd -> uk.gov.moj.cpp.listing.domain.HearingDay.hearingDay()
                        .withStartTime(nd.getStartTime())
                        .withDurationMinutes(nd.getDuration().orElse(defaultDuration))
                        .build())
                .collect(Collectors.toList());

        endDate = now().plusDays(6);

        nonSittingDays = Stream.of(LocalDate.now().plusDays(3), LocalDate.now().plusDays(5)).collect(Collectors.toList());
        final Stream<Object> listedHearing = hearing.list(hearingId, type, estimateMinutes, estimatedDuration, listedCases, courtCentreId, judiciary, courtRoomId, listingDirections, jurisdictionType, prosecutorDatesToAvoid,
                reportingRestrictionReason, startDate, endDate, courtCentreDefaults, courtApplications, courtApplicationPartyListingNeeds, adjournedFromDate, weekCommencingStartDate, weekCommencingEndDate, weekCommencingDurationInWeeks, hearingDays, nonDefaultDays, nonSittingDays, isSlotsBooked,
                "", "'", null, of(Boolean.FALSE),of(false),empty(), null);

        final HearingListed hearingListed = (HearingListed) listedHearing.findFirst().get();
        final uk.gov.justice.listing.events.Hearing hearing = hearingListed.getHearing();

        assertThat(hearing.getEndDate(), is(now().plusDays(6)));
        assertThat(hearing.getHearingDays().size(), is(3));

        assertThat(hearing.getHearingDays().get(0).getStartTime(), is(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(2)));
        assertThat(hearing.getHearingDays().get(0).getDurationMinutes(), is(preferredDuration));

        assertThat(hearing.getHearingDays().get(1).getStartTime(), is(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(4)));
        assertThat(hearing.getHearingDays().get(1).getDurationMinutes(), is(defaultDuration));

        assertThat(hearing.getHearingDays().get(2).getStartTime(), is(ZonedDateTime.of(now(), defaultStartTime, UTC).plusDays(6)));
        assertThat(hearing.getHearingDays().get(2).getDurationMinutes(), is(preferredDuration));

        assertThat(hearing.getNonSittingDays().size(), is(2));

        assertThat(hearing.getNonSittingDays(), hasItems(now().plusDays(3), now().plusDays(5)));
    }

    @Test
    public void shouldNotCalculateHearingDaysWithStartDateNull() {
        startDate = null;
        nonDefaultDays = Stream.of(
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(2)).withDuration(of(preferredDuration)).build(),
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(4)).withDuration(of(defaultDuration)).build(),
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), defaultStartTime, UTC).plusDays(6)).withDuration(of(preferredDuration)).build())
                .collect(Collectors.toList());

        final Stream<Object> listedHearing = hearing.list(hearingId, type, estimateMinutes, estimatedDuration, listedCases, courtCentreId, judiciary, courtRoomId, listingDirections, jurisdictionType, prosecutorDatesToAvoid,
                reportingRestrictionReason, startDate, endDate, courtCentreDefaults, courtApplications, courtApplicationPartyListingNeeds, adjournedFromDate, weekCommencingStartDate, weekCommencingEndDate, weekCommencingDurationInWeeks, hearingDays, nonDefaultDays, nonSittingDays, isSlotsBooked,
                "", "'", null, of(Boolean.FALSE), of(false), empty(), null);

        final HearingListed hearingListed = (HearingListed) listedHearing.findFirst().get();
        final uk.gov.justice.listing.events.Hearing hearing = hearingListed.getHearing();

        assertThat(hearing.getEndDate(), is(nullValue()));
        assertThat(hearing.getStartDate(), is(nullValue()));
        assertThat(hearing.getHearingDays(), is(emptyList()));
        assertThat(hearing.getNonSittingDays(), is(emptyList()));
        assertThat(hearing.getNonDefaultDays(), is(emptyList()));
    }

    @Test
    public void shouldSetPossibleDisqualificationOnTheEventWhenTrue() {
        nonDefaultDays = Stream.of(
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(2)).withDuration(of(preferredDuration)).build(),
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(4)).withDuration(of(defaultDuration)).build(),
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), defaultStartTime, UTC).plusDays(6)).withDuration(of(preferredDuration)).build())
                .collect(Collectors.toList());

        final Stream<Object> listedHearing = hearing.list(hearingId, type, estimateMinutes, estimatedDuration, listedCases, courtCentreId, judiciary, courtRoomId, listingDirections, jurisdictionType, prosecutorDatesToAvoid,
                reportingRestrictionReason, startDate, endDate, courtCentreDefaults, courtApplications, courtApplicationPartyListingNeeds, adjournedFromDate, weekCommencingStartDate, weekCommencingEndDate, weekCommencingDurationInWeeks, hearingDays, nonDefaultDays, nonSittingDays, isSlotsBooked,
                "", "'", null, of(Boolean.TRUE), of(false), empty(), null);

        final HearingListed hearingListed = (HearingListed) listedHearing.findFirst().get();
        final uk.gov.justice.listing.events.Hearing hearing = hearingListed.getHearing();

        assertThat(hearing.getId(), is(hearingId));
        assertThat(hearing.getIsPossibleDisqualification(), is(Boolean.TRUE));
    }

    @Test
    public void shouldNotSetPossibleDisqualificationOnTheEventWhenFalse() {
        nonDefaultDays = Stream.of(
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(2)).withDuration(of(preferredDuration)).build(),
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(4)).withDuration(of(defaultDuration)).build(),
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), defaultStartTime, UTC).plusDays(6)).withDuration(of(preferredDuration)).build())
                .collect(Collectors.toList());

        final Stream<Object> listedHearing = hearing.list(hearingId, type, estimateMinutes, estimatedDuration, listedCases, courtCentreId, judiciary, courtRoomId, listingDirections, jurisdictionType, prosecutorDatesToAvoid,
                reportingRestrictionReason, startDate, endDate, courtCentreDefaults, courtApplications, courtApplicationPartyListingNeeds, adjournedFromDate, weekCommencingStartDate, weekCommencingEndDate, weekCommencingDurationInWeeks, hearingDays, nonDefaultDays, nonSittingDays, isSlotsBooked, "", "'", null, Optional.empty(), of(false), empty(), null);

        final HearingListed hearingListed = (HearingListed) listedHearing.findFirst().get();
        final uk.gov.justice.listing.events.Hearing hearing = hearingListed.getHearing();

        assertThat(hearing.getId(), is(hearingId));
        assertThat(hearing.getIsPossibleDisqualification(), is(nullValue()));
    }

    @Test
    public void shouldCalculateHearingDaysWithStartDateAndSingleNonDefaultDay() {
        startDate = ZonedDateTime.of(now(), defaultStartTime, UTC).plusDays(2);
        nonDefaultDays = Stream.of(
                NonDefaultDay.nonDefaultDay().withStartTime(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(2)).withDuration(of(preferredDuration)).build())
                .collect(Collectors.toList());

        hearingDays = nonDefaultDays.stream()
                .map(nd -> uk.gov.moj.cpp.listing.domain.HearingDay.hearingDay()
                        .withStartTime(nd.getStartTime())
                        .withDurationMinutes(nd.getDuration().orElse(defaultDuration))
                        .build())
                .collect(Collectors.toList());

        nonSittingDays = new ArrayList<>();

        endDate = now().plusDays(2);

        final Stream<Object> listedHearing = hearing.list(hearingId, type, estimateMinutes, estimatedDuration, listedCases, courtCentreId, judiciary, courtRoomId, listingDirections, jurisdictionType, prosecutorDatesToAvoid,
                reportingRestrictionReason, startDate, endDate, courtCentreDefaults, courtApplications, courtApplicationPartyListingNeeds, adjournedFromDate, weekCommencingStartDate, weekCommencingEndDate, weekCommencingDurationInWeeks, hearingDays, nonDefaultDays, nonSittingDays, isSlotsBooked, "", "", null, of(Boolean.FALSE), of(false), empty(), null);

        final HearingListed hearingListed = (HearingListed) listedHearing.findFirst().get();
        final uk.gov.justice.listing.events.Hearing hearing = hearingListed.getHearing();

        assertThat(hearing.getEndDate(), is(now().plusDays(2)));
        assertThat(hearing.getHearingDays().size(), is(1));

        assertThat(hearing.getHearingDays().get(0).getStartTime(), is(ZonedDateTime.of(now(), preferredStartTime, UTC).plusDays(2)));
        assertThat(hearing.getHearingDays().get(0).getDurationMinutes(), is(preferredDuration));

        assertThat(hearing.getNonSittingDays(), is(emptyList()));
    }

    @Test
    public void shouldUpdateDefendantLegalAidStatusForHearingWhenCaseAndDefendantsExistsInProsecutionCaseDefendants() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final String legalAidStatus = "legalAidStatus";

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence().withId(offence1Id).build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence().withId(offence2Id).build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListing.hearingAllocatedForListing()
                .withHearingId(hearingId)
                .withProsecutionCaseDefendantsOffenceIds(asList(ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(case1Id)
                        .withDefendants(asList(DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendant1Id)
                                .withOffenceIds(asList(offence1Id))
                                .build()))
                        .build()))
                .build());

        final Stream<Object> listedHearing = hearing.updateDefendantLegalAidStatusForHearing(hearingId, case1Id, defendant1Id, legalAidStatus);

        final DefendantLegalaidStatusUpdatedForHearing defendantLegalaidStatusUpdatedForHearing = (DefendantLegalaidStatusUpdatedForHearing) listedHearing.findFirst().get();

        assertThat(defendantLegalaidStatusUpdatedForHearing.getCaseId(), is(case1Id));
        assertThat(defendantLegalaidStatusUpdatedForHearing.getDefendantId(), is(defendant1Id));
        assertThat(defendantLegalaidStatusUpdatedForHearing.getHearingId(), is(hearingId));
        assertThat(defendantLegalaidStatusUpdatedForHearing.getLegalAidStatus(), is(legalAidStatus));
    }

    @Test
    public void shouldNotUpdateDefendantLegalAidStatusForHearingWhenCaseAndDefendantsNotExistsInProsecutionCaseDefendants() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final String legalAidStatus = "legalAidStatus";

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence().withId(offence1Id).build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence().withId(offence2Id).build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListing.hearingAllocatedForListing()
                .withHearingId(hearingId)
                .withProsecutionCaseDefendantsOffenceIds(asList(ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(case1Id)
                        .withDefendants(asList(DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendant1Id)
                                .withOffenceIds(asList(offence1Id))
                                .build()))
                        .build()))
                .build());

        final Stream<Object> listedHearing = hearing.updateDefendantLegalAidStatusForHearing(hearingId, case2Id, defendant2Id, legalAidStatus);

        assertThat(listedHearing.findFirst().isPresent(), is(false));
    }


    @Test
    public void shouldNotRaiseNotSittingDaysEventWhenCurrentAndPreviousNonSittingDaysEmptyOrNull() {

        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence().withId(offence1Id).build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence().withId(offence2Id).build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        final Stream<Object> nonSittingDays = hearing.assignNonSittingDays(null, hearingId);

        assertThat(nonSittingDays.collect(Collectors.toList()), is(emptyList()));
    }

    @Test
    public void shouldCreateUnallocatedHearingDeletedButNotFreeBookingSlotsAsNotAllocated() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        final Stream<Object> events = hearing.deleteHearing(seedingHearingId, hearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(1));

        final UnallocatedHearingDeleted unallocatedHearingDeleted = (UnallocatedHearingDeleted) eventsList.get(0);

        assertThat(unallocatedHearingDeleted.getHearingId(), is(hearingId));
        assertThat(unallocatedHearingDeleted.getCaseIds().size(), is(2));
        assertThat(unallocatedHearingDeleted.getCaseIds(), hasItems(case1Id, case2Id));
    }

    @Test
    public void shouldMarkHearingAsDeleted() {
        final UUID hearingId = randomUUID();

        hearing.apply(HearingMarkedAsDeleted.hearingMarkedAsDeleted().withHearingIdToDelete(hearingId).build());

        final Stream<Object> events = hearing.markHearingAsDeleted(hearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());

        assertThat(eventsList.size(), is(1));

        final HearingMarkedAsDeleted hearingMarkedAsDeleted = (HearingMarkedAsDeleted) eventsList.get(0);

        assertThat(hearingMarkedAsDeleted.getHearingIdToDelete(), is(hearingId));
    }

    @Test
    public void shouldCreateAllocatedHearingDeletedAndFreeBookingSlots() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListing.hearingAllocatedForListing()
                .withHearingId(hearingId)
                .build());

        final Stream<Object> events = hearing.deleteHearing(seedingHearingId, hearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(2));

        final AllocatedHearingDeleted unallocatedHearingDeleted = (AllocatedHearingDeleted) eventsList.get(0);

        assertThat(unallocatedHearingDeleted.getHearingId(), is(hearingId));
        assertThat(unallocatedHearingDeleted.getCaseIds().size(), is(2));
        assertThat(unallocatedHearingDeleted.getCaseIds(), hasItems(case1Id, case2Id));

        final AvailableSlotsForHearingFreed availableSlotsForHearingFreed = (AvailableSlotsForHearingFreed) eventsList.get(1);
        assertThat(availableSlotsForHearingFreed.getHearingId(), is(hearingId));
    }

    @Test
    public void shouldNotRaiseAnyEventsAsHearingIsDelted() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        hearing.apply(HearingDeleted.hearingDeleted().withHearingIdToBeDeleted(hearingId)
                .build());

        final Stream<Object> events = hearing.deleteHearing(seedingHearingId, hearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(0));

    }

    @Test
    public void shouldNotRaiseAnyEventsAsHearingIsMarkedAsDuplicated() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        hearing.apply(HearingMarkedAsDuplicate.hearingMarkedAsDuplicate().withHearingId(hearingId)
                .build());

        final Stream<Object> events = hearing.deleteHearing(seedingHearingId, hearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(0));

    }


    @Test
    public void shouldNotRaiseAnyEventsAsHearingIsResulted() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        hearing.apply(HearingResultStatusUpdated.hearingResultStatusUpdated().withHearingId(hearingId)
                .build());

        final Stream<Object> events = hearing.deleteHearing(seedingHearingId, hearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(0));

    }

    @Test
    void shouldCreateAllocatedHearingDeletedAndFreeSlotsForCrownJurisdiction() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListing.hearingAllocatedForListing()
                .withHearingId(hearingId)
                .build());

        final Stream<Object> events = hearing.deleteHearing(seedingHearingId, hearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(2));

        final AllocatedHearingDeleted unallocatedHearingDeleted = (AllocatedHearingDeleted) eventsList.get(0);

        assertThat(unallocatedHearingDeleted.getHearingId(), is(hearingId));
        assertThat(unallocatedHearingDeleted.getCaseIds().size(), is(2));
        assertThat(unallocatedHearingDeleted.getCaseIds(), hasItems(case1Id, case2Id));
        assertTrue(eventsList.get(1) instanceof AvailableSlotsForHearingFreed);
    }

    @Test
    public void shouldNotUnallocateHearingAndRemoveSeededOffenceIdsWhenAllocatedHearingContainsOffencesFromOtherSeedHearingAndFreeSlots() {
        final UUID seedingHearingId = randomUUID();
        final UUID seedingHearingId2 = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        final UUID offence3Id = randomUUID();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withEndDate(now().plusDays(1))
                        .withStartDate(now())
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(
                                                        Offence.offence()
                                                                .withId(offence2Id)
                                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                        .withSeedingHearingId(seedingHearingId2)
                                                                        .build())
                                                                .build())))

                                                .build())))
                                        .build())))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListingV2.hearingAllocatedForListingV2()
                .withHearingId(hearingId)
                .withCourtRoomId(randomUUID())
                .withProsecutionCaseDefendantsOffenceIds(new ArrayList<>(asList(
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case1Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(OffenceIds.offenceIds()
                                                .withId(offence1Id)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .build())
                                                .build())))
                                        .build())))
                                .build(),
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case2Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(defendant2Id)
                                        .withOffenceIds(new ArrayList<>(asList(
                                                OffenceIds.offenceIds().withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId2)
                                                                .build()).build(),
                                                OffenceIds.offenceIds().withId(offence3Id).build())))
                                        .build())))
                                .build())))
                .build());

        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final OffencesRemovedFromHearing offencesRemovedFromHearing = (OffencesRemovedFromHearing) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getCaseIdsSeededByOnlySeedingHearingId(), is(asList(case1Id)));
        assertThat(offencesRemovedFromHearing.getSeededOffences().size(), is(1));
        assertThat(offencesRemovedFromHearing.getSeededOffences(), hasItems(offence1Id));
        assertThat(offencesRemovedFromHearing.getUnallocated(), is(false));

        final AvailableSlotsForHearingFreed availableSlotsForHearingFreed = (AvailableSlotsForHearingFreed) deleteHearingEventsList.get(1);
        assertThat(availableSlotsForHearingFreed.getHearingId(), is(hearingId));

        hearing.apply(offencesRemovedFromHearing);

        final Stream<Object> allocationStream = hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(), empty(), null);

        final AllocatedHearingUpdatedForListingV2 hearingAllocatedForListing = (AllocatedHearingUpdatedForListingV2) allocationStream.collect(Collectors.toList()).get(0);

        assertThat(hearingAllocatedForListing.getProsecutionCaseDefendantsOffenceIds().size(), is(1));
        assertThat(hearingAllocatedForListing.getProsecutionCaseDefendantsOffenceIds().get(0).getId(), is(case2Id));

        final DefendantOffenceIdsV2 defendantOffenceIdsV2 = hearingAllocatedForListing.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0);
        assertThat(defendantOffenceIdsV2.getId(), is(defendant2Id));
        assertThat(defendantOffenceIdsV2.getOffenceIds().size(), is(2));
        assertThat(defendantOffenceIdsV2.getOffenceIds().stream().map(OffenceIds::getId).toList(), hasItems(offence2Id, offence3Id));

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(1));

    }

    @Test
    public void shouldRemoveUnAllocatedNextHearingWhenSeedingHearingAmendedAndNextHearingHasNotAnotherSeedingOffences() {
        final UUID seedingHearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                        .withHearing(prepareHearing(hearingId, false,
                                Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId)),Map.of(offence2Id, Optional.of(seedingHearingId)) ))))) )
                .build());

        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(1));

        final UnallocatedHearingDeleted unallocatedHearingDeleted = (UnallocatedHearingDeleted) deleteHearingEventsList.get(0);

        assertThat(unallocatedHearingDeleted.getHearingId(), is(hearingId));
        assertThat(unallocatedHearingDeleted.getCaseIds().size(), is(1));
        assertThat(unallocatedHearingDeleted.getCaseIds(), hasItems(case1Id));
    }

    @Test
    public void shouldRemoveAllocatedNextHearingWhenSeedingHearingAmendedAndNextHearingHasNotAnotherSeedingOffences() {
        final UUID seedingHearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId)),Map.of(offence2Id, Optional.of(seedingHearingId)) ))))) )
                .build());


        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final AllocatedHearingDeleted allocatedHearingDeleted = (AllocatedHearingDeleted) deleteHearingEventsList.get(0);

        assertThat(allocatedHearingDeleted.getHearingId(), is(hearingId));
        assertThat(allocatedHearingDeleted.getCaseIds().size(), is(1));
        assertThat(allocatedHearingDeleted.getCaseIds(), hasItems(case1Id));
    }

    @Test
    public void shouldRemoveOffencesFromNextHearingWhenSeedingHearingAmendedAndNextHearingHasMultipleSeedingOffencesWithTheSameCase() {
        final UUID seedingHearingId = randomUUID();
        final UUID seedingHearingId2 = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId)), Map.of(offence2Id, Optional.of(seedingHearingId2))))))))
                .build());


        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final OffencesRemovedFromHearing offencesRemovedFromHearing = (OffencesRemovedFromHearing) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getSeededOffences().size(), is(1));
        assertThat(offencesRemovedFromHearing.getSeededOffences().get(0), is(offence1Id));
        assertThat(offencesRemovedFromHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().get(0).getDefendants().get(0).getOffences().size(), is(1));
        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().get(0).getDefendants().get(0).getOffences().get(0).getId(), is(offence2Id));
    }

    @Test
    public void shouldNotRemoveAllocatedNextHearingWhenSeedingHearingAmendedAndNextHearingHasMultipleSeedingOffencesAndNotSeededOffences() {
        final UUID seedingHearingId = randomUUID();
        final UUID seedingHearingId2 = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID offence3Id = randomUUID();
        final UUID offence4Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId)), Map.of(offence2Id, Optional.empty())))),
                        case2Id, asList(Map.of(defendant2Id, asList(Map.of(offence3Id, Optional.of(seedingHearingId2)), Map.of(offence4Id, Optional.empty())))))))
                .build());


        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final OffencesRemovedFromHearing offencesRemovedFromHearing = (OffencesRemovedFromHearing) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getCaseIdsSeededByOnlySeedingHearingId().isEmpty(), is(true));
        assertThat(offencesRemovedFromHearing.getSeededOffences().size(), is(1));
        assertThat(offencesRemovedFromHearing.getSeededOffences(), hasItems(offence1Id));
        assertThat(offencesRemovedFromHearing.getUnallocated(), is(false));
    }

    @Test
    public void shouldCreateOffencesFromExistingAllocatedHearingDeletedEventWhenHearingIsAllocated() {

        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build())))
                                                .build())))
                                        .build()))
                        .build())
                .build());
        ProsecutionCaseDefendantOffenceIdsV2 prosecutionCaseDefendantOffenceIdsV2 = ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                .withId(case1Id)
                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                        .withId(defendant1Id)
                        .withOffenceIds(new ArrayList(asList(OffenceIds.offenceIds()
                                .withId(offence1Id)
                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                        .withSeedingHearingId(randomUUID())
                                        .build())
                                .build())))
                        .build())))
                .build();

        List<ProsecutionCaseDefendantOffenceIdsV2> ids = new ArrayList<>();
        ids.add(prosecutionCaseDefendantOffenceIdsV2);

        hearing.apply(HearingAllocatedForListingV2.hearingAllocatedForListingV2()
                .withHearingId(hearingId)
                .withProsecutionCaseDefendantsOffenceIds(ids).build());

        final Stream<Object> events = hearing.removeOffencesFromExistingHearing(seedingHearingId, hearingId);

        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(1));

        final OffencesRemovedFromExistingAllocatedHearing offencesRemovedFromExistingAllocatedHearing = (OffencesRemovedFromExistingAllocatedHearing) eventsList.get(0);
        assertThat(offencesRemovedFromExistingAllocatedHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromExistingAllocatedHearing.getOffenceIds(), hasItems(offence1Id));
        assertThat(offencesRemovedFromExistingAllocatedHearing.getIsResultFlow(), is(true));

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(0).getOffences().get(0).getId(), is(offence2Id));
    }

    @Test
    public void shouldRemoveNewOffenceWhenNextHearingIsExistingAllocatedHearing() {

        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();
        final UUID newOffenceId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build())))
                                                .build())))
                                        .build()))
                        .build())
                .build());

        List<ProsecutionCaseDefendantOffenceIdsV2> ids = new ArrayList<>();
        ids.add(ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                .withId(case1Id)
                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                        .withId(defendant1Id)
                        .withOffenceIds(new ArrayList(asList(OffenceIds.offenceIds()
                                .withId(offence1Id)
                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                        .withSeedingHearingId(randomUUID())
                                        .build())
                                .build())))
                        .build())))
                .build());
        ids.add(ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                .withId(case2Id)
                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                        .withId(defendant2Id)
                        .withOffenceIds(new ArrayList(asList(OffenceIds.offenceIds()
                                .withId(offence2Id)
                                .build())))
                        .build())))
                .build());

        hearing.apply(HearingAllocatedForListingV2.hearingAllocatedForListingV2()
                .withHearingId(hearingId)
                .withProsecutionCaseDefendantsOffenceIds(ids).build());

        hearing.apply(OffenceAdded.offenceAdded().withHearingId(hearingId)
                .withCaseId(case2Id).withDefendantId(defendant2Id).withOffence(Offence.offence()
                        .withId(newOffenceId)
                        .build()).build());

        final Stream<Object> events = hearing.removeOffencesFromExistingHearing(seedingHearingId, hearingId);

        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(1));

        final OffencesRemovedFromExistingAllocatedHearing offencesRemovedFromExistingAllocatedHearing = (OffencesRemovedFromExistingAllocatedHearing) eventsList.get(0);
        assertThat(offencesRemovedFromExistingAllocatedHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromExistingAllocatedHearing.getOffenceIds(), hasItems(offence2Id, newOffenceId));
        assertThat(offencesRemovedFromExistingAllocatedHearing.getIsResultFlow(), is(true));

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(0).getOffences().get(0).getId(), is(offence1Id));
    }

    @Test
    public void shouldCreateOffencesFromExistingUnallocatedHearingDeletedEventWhenHearingIsUnallocated() {

        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        final Stream<Object> events = hearing.removeOffencesFromExistingHearing(seedingHearingId, hearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(1));

        final OffencesRemovedFromExistingUnallocatedHearing offencesRemovedFromExistingUnallocatedHearing = (OffencesRemovedFromExistingUnallocatedHearing) eventsList.get(0);
        assertThat(offencesRemovedFromExistingUnallocatedHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromExistingUnallocatedHearing.getOffenceIds(), hasItems(offence1Id, offence2Id));

        assertThat(hearing.getCurrentHearingEventState().getListedCases().isEmpty(), is(true));

    }

    @Test
    public void shouldRemoveNewOffenceWhenNextHearingIsUnallocated() {

        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();
        final UUID newOffenceId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        hearing.apply(OffenceAdded.offenceAdded().withHearingId(hearingId)
                .withCaseId(case2Id).withDefendantId(defendant2Id).withOffence(Offence.offence()
                        .withId(newOffenceId)
                        .build()).build());

        final Stream<Object> events = hearing.removeOffencesFromExistingHearing(seedingHearingId, hearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(1));

        final OffencesRemovedFromExistingUnallocatedHearing offencesRemovedFromExistingUnallocatedHearing = (OffencesRemovedFromExistingUnallocatedHearing) eventsList.get(0);
        assertThat(offencesRemovedFromExistingUnallocatedHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromExistingUnallocatedHearing.getOffenceIds(), hasItems(newOffenceId, offence2Id));
        assertThat(offencesRemovedFromExistingUnallocatedHearing.getIsResultFlow(), is(true));

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getId(), is(case1Id));
    }


    @Test
    public void shouldReturnNothingWhenDefendantListIsEmptyForUpdateDefendantCourtProceedingForHearing2() {
        final UUID case1Id = randomUUID();
        final ProsecutionCase prosecutionCase = prosecutionCase().
                withId(case1Id).
                withDefendants(emptyList()).
                build();

        final Stream<Object> listedHearing = hearing.updateDefendantCourtProceedingForHearing(hearingId, prosecutionCase);

        assertThat(listedHearing.count(), is(0L));
    }


    @Test
    public void shouldReturnNothingWhenHearingisDeletedForUpdateDefendantCourtProceedingForHearing2() {

        final UUID case1Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID seedingHearingId = randomUUID();


        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(seedingHearingId)
                .build();

        final ProsecutionCase prosecutionCase = prosecutionCase().
                withId(case1Id).
                withDefendants(asList(uk.gov.justice.core.courts.Defendant.defendant()
                        .withId(case1Defendant1Id)
                        .withOffences(asList(uk.gov.justice.core.courts.Offence.offence()
                                .withId(case1Defendant1Offence1Id)
                                .withSeedingHearing(uk.gov.justice.core.courts.SeedingHearing.seedingHearing()
                                        .withSeedingHearingId(seedingHearingId).build())
                                .build()))
                        .build()))
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withDefendants(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build()))
                                        .build()))
                                .build())))
                        .build())
                .build());

        hearing.apply(HearingDeleted.hearingDeleted().withHearingIdToBeDeleted(hearingId).build());
        final Stream<Object> listedHearing = hearing.updateDefendantCourtProceedingForHearing(hearingId, prosecutionCase);

        assertThat(listedHearing.count(), is(0L));


    }

    @Test
    public void shouldBeAbleToMarkHearingAsDeletedIfNotDeleted() {

        final UUID case1Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID seedingHearingId = randomUUID();


        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(seedingHearingId)
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withDefendants(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build()))
                                        .build()))
                                .build())))
                        .build())
                .build());

        final Stream<Object> listedHearing = hearing.markHearingAsDeleted(hearingId);

        assertThat(listedHearing.count(), is(1L));


    }


    @Test
    public void shouldNotBeAbleToEjectApplicationIfHearingIsNotCreated() {

        final UUID applicationId = randomUUID();
        final UUID hearingId = randomUUID();
        final String removalReason = "removal reason";

        final Stream<Object> listedHearing = hearing.ejectApplication(hearingId, applicationId, removalReason);

        assertThat(listedHearing.count(), is(0L));

    }

    @Test
    public void shouldBeAbleToEjectApplicationIfHearingIsListed() {

        final UUID applicationId = randomUUID();
        final UUID hearingId = randomUUID();
        final String removalReason = "removal reason";


        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withCourtApplications(new ArrayList<>(asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(applicationId)
                                .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                .build())))
                        .build())
                .build()
        );


        var listedHearing = hearing.ejectApplication(hearingId, applicationId, removalReason).toList();

        assertThat(listedHearing, hasSize(2));
        var availableSlotsForHearingFreed = (AvailableSlotsForHearingFreed) listedHearing.get(0);
        var applicationEjected = (ApplicationEjected) listedHearing.get(1);
        assertThat(availableSlotsForHearingFreed.getHearingId(), is(hearingId));
        assertThat(applicationEjected.getHearingId(), is(hearingId));

    }

    @Test
    void shouldBeAbleToEjectApplicationAndAvailableSlotsForHearingFreed_IfHearingIsListedAndAllEjectedTrue() {

        final UUID applicationId = randomUUID();
        final UUID hearingId = randomUUID();
        final String removalReason = "removal reason";

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withCourtApplications(new ArrayList<>(asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(applicationId)
                                .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                .withIsEjected(true)
                                .build())))
                        .build())
                .build()
        );


        var listedHearing = hearing.ejectApplication(hearingId, applicationId, removalReason).toList();

        assertThat(listedHearing, hasSize(2));

        var availableSlotsForHearingFreed = (AvailableSlotsForHearingFreed)listedHearing.get(0);
        var applicationEjected = (ApplicationEjected)listedHearing.get(1);

        assertThat(availableSlotsForHearingFreed.getHearingId(), is(hearingId));
        assertThat(applicationEjected.getHearingId(), is(hearingId));
    }

    @Test
    void shouldBeAbleToEjectHearingAndAvailableSlotsForHearingFreed_IfHearingIsListedAndAllEjectedTrue() {

        final UUID caseId = randomUUID();
        final UUID hearingId = randomUUID();
        final String removalReason = "removal reason";

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withAllocated(true)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(
                                asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(caseId)
                                        .withDefendants(emptyList())
                                        .withIsEjected(true)
                                        .build()
                                )
                        ))
                        .build())
                .build()
        );


        var listedHearing = hearing.ejectCase(hearingId, caseId, removalReason).toList();

        assertThat(listedHearing, hasSize(2));

        var availableSlotsForHearingFreed = (AvailableSlotsForHearingFreed)listedHearing.get(0);
        var caseEjected = (CaseEjected)listedHearing.get(1);

        assertThat(availableSlotsForHearingFreed.getHearingId(), is(hearingId));
        assertThat(caseEjected.getHearingId(), is(hearingId));
    }

    @Test
    void shouldBeAbleToEjectApplicationAndAvailableSlotsForHearingFreedForCrown() {

        final UUID applicationId = randomUUID();
        final UUID hearingId = randomUUID();
        final String removalReason = "removal reason";

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(CROWN)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withCourtApplications(new ArrayList<>(asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(applicationId)
                                .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                .withIsEjected(true)
                                .build())))
                        .build())
                .build()
        );


        var listedHearing = hearing.ejectApplication(hearingId, applicationId, removalReason).toList();

        assertThat(listedHearing, hasSize(2));

        var availableSlotsForHearingFreed = (AvailableSlotsForHearingFreed)listedHearing.get(0);
        var applicationEjected = (ApplicationEjected)listedHearing.get(1);

        assertThat(availableSlotsForHearingFreed.getHearingId(), is(hearingId));
        assertThat(applicationEjected.getHearingId(), is(hearingId));
    }

    @Test
    void shouldBeAbleToEjectCaseAndAvailableSlotsForHearingFreedForCrown() {

        final UUID caseId = randomUUID();
        final UUID localHearingId = randomUUID();
        final String removalReason = "removal reason";

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(localHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(CROWN)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(
                                asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(caseId)
                                        .withDefendants(emptyList())
                                        .withIsEjected(true)
                                        .build()
                                )
                        ))
                        .build())
                .build()
        );

        var listedHearing = hearing.ejectCase(localHearingId, caseId, removalReason).toList();

        assertThat(listedHearing, hasSize(2));

        var availableSlotsForHearingFreed = (AvailableSlotsForHearingFreed) listedHearing.get(0);
        var caseEjected = (CaseEjected) listedHearing.get(1);

        assertThat(availableSlotsForHearingFreed.getHearingId(), is(localHearingId));
        assertThat(caseEjected.getHearingId(), is(localHearingId));
    }

    @Test
    void shouldBeAbleToEjectApplicationAndNoSlotsForHearingFreedForHearingThatHasAlreadyStarted() {

        final UUID applicationId = randomUUID();
        final UUID hearingId = randomUUID();
        final String removalReason = "removal reason";

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().minusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withCourtApplications(new ArrayList<>(asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(applicationId)
                                .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                .withIsEjected(true)
                                .build())))
                        .build())
                .build()
        );


        var listedHearing = hearing.ejectApplication(hearingId, applicationId, removalReason).toList();

        assertThat(listedHearing, hasSize(1));

        var applicationEjected = (ApplicationEjected)listedHearing.get(0);

        assertThat(applicationEjected.getHearingId(), is(hearingId));
    }

    @Test
    void shouldNotBeAbleToMarkHearingAsDeletedIfAllreadyDeleted() {

        final UUID case1Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID seedingHearingId = randomUUID();


        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(seedingHearingId)
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withDefendants(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build()))
                                        .build()))
                                .build())))
                        .build())
                .build());

        hearing.apply(HearingDeleted.hearingDeleted().withHearingIdToBeDeleted(hearingId).build());

        final Stream<Object> listedHearing = hearing.markHearingAsDeleted(hearingId);

        assertThat(listedHearing.count(), is(0L));


    }

    @Test
    void shouldNotBeAbleToMarkHearingAsDeletedIfHearingResulted() {

        final UUID case1Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID seedingHearingId = randomUUID();


        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(seedingHearingId)
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withDefendants(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build()))
                                        .build()))
                                .build())))
                        .build())
                .build());

        hearing.apply(HearingResultStatusUpdated.hearingResultStatusUpdated().withHearingId(hearingId).build());

        final Stream<Object> listedHearing = hearing.markHearingAsDeleted(hearingId);

        assertThat(listedHearing.count(), is(0L));


    }

    @Test
    void shouldBeAbleToDeleteHearingIfNotDeleted() {

        final UUID case1Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID seedingHearingId = randomUUID();


        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(seedingHearingId)
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withDefendants(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build()))
                                        .build()))
                                .build())))
                        .build())
                .build());

        final Stream<Object> listedHearing = hearing.deleteUnAllocatedHearing();

        assertThat(listedHearing.count(), is(1L));


    }

    @Test
    void shouldNotBeAbleToDeleteHearingIfAllReadyDeleted() {

        final UUID case1Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID seedingHearingId = randomUUID();


        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(seedingHearingId)
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withDefendants(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build()))
                                        .build()))
                                .build())))
                        .build())
                .build());

        hearing.apply(HearingDeleted.hearingDeleted().withHearingIdToBeDeleted(hearingId).build());

        final Stream<Object> listedHearing = hearing.deleteUnAllocatedHearing();

        assertThat(listedHearing.count(), is(0L));


    }

    @Test
    void shouldReturnNothingWhenDefendantListIsNullForUpdateDefendantCourtProceedingForHearing2() {
        final UUID case1Id = randomUUID();
        final ProsecutionCase prosecutionCase = prosecutionCase().
                withId(case1Id).
                withDefendants(null).
                build();

        final Stream<Object> listedHearing = hearing.updateDefendantCourtProceedingForHearing(hearingId, prosecutionCase);

        assertThat(listedHearing.count(), is(0L));
    }

    @Test
    void shouldPopulateSeedingHearingInAllocationWhenSeedingHearingNotExistsInPayloadsOffenceLevel() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEndDate(LocalDate.now().plusDays(2))
                        .withEstimatedMinutes(30)
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        final Stream<Object> allocationStreams = Stream.of(hearing.applyAllocationRules(asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(case1Id)
                        .withDefendants(asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendant1Id)
                                .withOffences(asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offence1Id)
                                        .build()))
                                .build()))
                        .build(),
                uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(case2Id)
                        .withDefendants(asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendant2Id)
                                .withOffences(asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offence2Id)
                                        .build()))
                                .build()))
                        .build()), true, true)).flatMap(i -> i);

        final List<Object> allocationEvents = allocationStreams.toList();
        assertThat(allocationEvents.size(), is(1));
        final HearingAllocatedForListingV2 allocatedForListingV2 = (HearingAllocatedForListingV2) allocationEvents.get(0);
        assertThat(allocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0)
                .getOffenceIds().get(0).getSeedingHearing().getSeedingHearingId(), is(seedingHearingId));

        assertThat(allocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(1).getDefendants().get(0)
                .getOffenceIds().get(0).getSeedingHearing().getSeedingHearingId(), is(seedingHearingId));

        final Stream<Object> updateAllocationStreams = hearing.applyAllocationRules(asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(case1Id)
                        .withDefendants(asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendant1Id)
                                .withOffences(asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offence1Id)
                                        .build()))
                                .build()))
                        .build(),
                uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(case2Id)
                        .withDefendants(asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendant2Id)
                                .withOffences(asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offence2Id)
                                        .build()))
                                .build()))
                        .build()), false, false);

        final List<Object> updateAllocationEvents = updateAllocationStreams.collect(Collectors.toList());
        assertThat(updateAllocationEvents.size(), is(1));
        final AllocatedHearingUpdatedForListingV2 allocatedUpdatedForListingV2 = (AllocatedHearingUpdatedForListingV2) updateAllocationEvents.get(0);
        assertThat(allocatedUpdatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0)
                .getOffenceIds().get(0).getSeedingHearing().getSeedingHearingId(), is(seedingHearingId));

        assertThat(allocatedUpdatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(1).getDefendants().get(0)
                .getOffenceIds().get(0).getSeedingHearing().getSeedingHearingId(), is(seedingHearingId));

    }

    @Test
    void shouldUpdateProsecutionCaseDefendantsOffenceIdsWhenCasesAddedToHearing() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant2Id = randomUUID();
        final UUID case2Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID case1Defendant1Offence2Id = randomUUID();
        final UUID case1Defendant2OffenceId = randomUUID();
        final UUID case2Defendant1OffenceId = randomUUID();
        final UUID seedingHearingId = randomUUID();
        final UUID relatedSeedingHearingId = randomUUID();
        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(seedingHearingId)
                .build();
        final SeedingHearing relatedSeedingHearing = SeedingHearing.seedingHearing()
                .withSeedingHearingId(relatedSeedingHearingId)
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .build();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEndDate(LocalDate.now().plusDays(2))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withDefendants(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build()))
                                        .build()))
                                .build())))
                        .build())
                .build());


        hearing.apply(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withDefendants(asList(Defendant.defendant()
                                                .withId(case1Defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(case1Defendant1Offence2Id)
                                                        .withSeedingHearing(relatedSeedingHearing)
                                                        .build()))
                                                .build(),
                                        Defendant.defendant()
                                                .withId(case1Defendant2Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(case1Defendant2OffenceId)
                                                        .withSeedingHearing(relatedSeedingHearing)
                                                        .build()))
                                                .build()))
                                .build(),
                        uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case2Id)
                                .withDefendants(asList(Defendant.defendant()
                                        .withId(case2Defendant1Id)
                                        .withOffences(asList(Offence.offence()
                                                .withId(case2Defendant1OffenceId)
                                                .withSeedingHearing(relatedSeedingHearing)
                                                .build()))
                                        .build()))
                                .build()))
                .build());


        final Stream<Object> streams = Stream.of(hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(),empty(), null)).flatMap(i -> i);
        final List<Object> events = streams.toList();
        assertThat(events.size(), is(1));

        final HearingAllocatedForListingV2 allocatedForListingV2 = (HearingAllocatedForListingV2) events.get(0);
        assertThat(allocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().size(), is(2));
        assertThat(allocatedForListingV2.getEstimatedDuration(), is("30 minutes"));

        final ProsecutionCaseDefendantOffenceIdsV2 caseDefendantOffenceIds1 = allocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0);
        assertThat(caseDefendantOffenceIds1.getId(), is(case1Id));
        assertThat(caseDefendantOffenceIds1.getDefendants().size(), is((2)));

        final DefendantOffenceIdsV2 defendant1OffenceIds = caseDefendantOffenceIds1.getDefendants().get(0);
        assertThat(defendant1OffenceIds.getId(), is((case1Defendant1Id)));

        final List<OffenceIds> offenceIds = defendant1OffenceIds.getOffenceIds();
        assertThat(offenceIds.size(), is((2)));
        assertThat(offenceIds.get(0).getId(), is((case1Defendant1Offence1Id)));
        assertThat(offenceIds.get(1).getId(), is((case1Defendant1Offence2Id)));

        assertThat(caseDefendantOffenceIds1.getDefendants().get(1).getId(), is((case1Defendant2Id)));
        assertThat(caseDefendantOffenceIds1.getDefendants().get(1).getOffenceIds().size(), is((1)));
        assertThat(caseDefendantOffenceIds1.getDefendants().get(1).getOffenceIds().get(0).getId(), is((case1Defendant2OffenceId)));

        final ProsecutionCaseDefendantOffenceIdsV2 caseDefendantOffenceIds2 = allocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(1);
        assertThat(caseDefendantOffenceIds2.getId(), is(case2Id));
        assertThat(caseDefendantOffenceIds2.getDefendants().size(), is((1)));

        final DefendantOffenceIdsV2 defendantCase2OffenceIds = caseDefendantOffenceIds2.getDefendants().get(0);
        assertThat(defendantCase2OffenceIds.getId(), is((case2Defendant1Id)));
        assertThat(defendantCase2OffenceIds.getOffenceIds().size(), is((1)));
        assertThat(defendantCase2OffenceIds.getOffenceIds().get(0).getId(), is((case2Defendant1OffenceId)));

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(2));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().size(), is(2));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(1).getDefendants().size(), is(1));
    }

    @Test
    void shouldRecordCasesAddedToHearingWhenHearingListedWithoutListedCases() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEndDate(LocalDate.now().plusDays(2))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .build())
                .build());

        assertThat(hearing.getProsecutionCaseDefendantOffenceIds(), nullValue());

        hearing.apply(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(caseId)
                        .withDefendants(asList(Defendant.defendant()
                                .withId(defendantId)
                                .withOffences(asList(Offence.offence()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build()))
                .build());

        final List<uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds> caseDefendantOffenceIds = hearing.getProsecutionCaseDefendantOffenceIds();
        assertThat(caseDefendantOffenceIds, notNullValue());
        assertThat(caseDefendantOffenceIds.size(), is(1));
        assertThat(caseDefendantOffenceIds.get(0).getId(), is(caseId));
        assertThat(caseDefendantOffenceIds.get(0).getDefendants().size(), is(1));
        assertThat(caseDefendantOffenceIds.get(0).getDefendants().get(0).getId(), is(defendantId));
        assertThat(caseDefendantOffenceIds.get(0).getDefendants().get(0).getOffences().size(), is(1));
        assertThat(caseDefendantOffenceIds.get(0).getDefendants().get(0).getOffences().get(0).getId(), is(offenceId));
    }

    @Test
    void shouldNotIncludeDefendantWhoseOffencesReRemovedFromHearing() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant2Id = randomUUID();
        final UUID case2Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID case1Defendant1Offence2Id = randomUUID();
        final UUID case1Defendant2OffenceId = randomUUID();
        final UUID case2Defendant1OffenceId = randomUUID();
        final UUID seedingHearingId = randomUUID();
        final UUID relatedSeedingHearingId = randomUUID();
        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(seedingHearingId)
                .build();
        final SeedingHearing relatedSeedingHearing = SeedingHearing.seedingHearing()
                .withSeedingHearingId(relatedSeedingHearingId)
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEndDate(LocalDate.now().plusDays(2))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withAllocated(true)
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withDefendants(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build()))
                                        .build()))
                                .build())))
                        .build())
                .build());


        hearing.apply(HearingAllocatedForListingV2.hearingAllocatedForListingV2()
                .withHearingId(hearingId)
                .withCourtRoomId(randomUUID())
                .withProsecutionCaseDefendantsOffenceIds(new ArrayList<>(asList(
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case1Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case1Defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(OffenceIds.offenceIds()
                                                .withId(case1Defendant1Offence1Id)
                                                .build(), OffenceIds.offenceIds().withId(case1Defendant1Offence2Id).build())))
                                        .build())))
                                .build(),
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case2Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case2Defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(
                                                OffenceIds.offenceIds().withId(case2Defendant1OffenceId).build())
                                        ))
                                        .build())))
                                .build())))
                .build());


        hearing.apply(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withDefendants(asList(Defendant.defendant()
                                                .withId(case1Defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(case1Defendant1Offence2Id)
                                                        .withSeedingHearing(relatedSeedingHearing)
                                                        .build()))
                                                .build(),
                                        Defendant.defendant()
                                                .withId(case1Defendant2Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(case1Defendant2OffenceId)
                                                        .withSeedingHearing(relatedSeedingHearing)
                                                        .build()))
                                                .build()))
                                .build(),
                        uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case2Id)
                                .withDefendants(asList(Defendant.defendant()
                                        .withId(case2Defendant1Id)
                                        .withOffences(asList(Offence.offence()
                                                .withId(case2Defendant1OffenceId)
                                                .withSeedingHearing(relatedSeedingHearing)
                                                .build()))
                                        .build()))
                                .build()))
                .build());

        hearing.apply(OffencesRemovedFromExistingAllocatedHearing.offencesRemovedFromExistingAllocatedHearing()
                .withHearingId(hearingId)
                .withOffenceIds(asList(case2Defendant1OffenceId))
                .build());

        final Stream<Object> streams = Stream.of(hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(),empty(), null)).flatMap(i -> i);
        final List<Object> events = streams.toList();
        assertThat(events.size(), is(1));

        final AllocatedHearingUpdatedForListingV2 allocatedHearingUpdatedForListingV2 = (AllocatedHearingUpdatedForListingV2) events.get(0);
        assertThat(allocatedHearingUpdatedForListingV2.getProsecutionCaseDefendantsOffenceIds().size(), is(1));
        assertThat(allocatedHearingUpdatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getId(), is(case1Id));
        assertThat(allocatedHearingUpdatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0).getId(), is(case1Defendant1Id));
        assertThat(allocatedHearingUpdatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0).getOffenceIds().get(0).getId(), is(case1Defendant1Offence1Id));
        assertThat(allocatedHearingUpdatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0).getOffenceIds().get(1).getId(), is(case1Defendant1Offence2Id));
        assertThat(allocatedHearingUpdatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(1).getId(), is(case1Defendant2Id));
        assertThat(allocatedHearingUpdatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(1).getOffenceIds().get(0).getId(), is(case1Defendant2OffenceId));


    }

    @Test
    void shouldUpdateProsecutionCaseDefendantsOffenceIdsWhenOffenceAddedOrDeleted() {
        final UUID case1Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID case1Defendant1Offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();
        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(seedingHearingId)
                .build();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEndDate(LocalDate.now().plusDays(2))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withDefendants(new ArrayList(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build())))
                                .build()))
                        .build())
                .build());

        hearing.apply(OffenceAdded.offenceAdded()
                .withHearingId(hearingId)
                .withCaseId(case1Id)
                .withDefendantId(case1Defendant1Id)
                .withOffence(Offence.offence()
                        .withId(case1Defendant1Offence2Id)
                        .withSeedingHearing(seedingHearing)
                        .build())
                .build());

        hearing.apply(OffenceDeleted.offenceDeleted()
                .withHearingId(hearingId)
                .withCaseId(case1Id)
                .withDefendantId(case1Defendant1Id)
                .withOffenceId(case1Defendant1Offence1Id)
                .build());

        final Stream<Object> streams = Stream.of(hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(),empty(), null)).flatMap(i -> i);
        final List<Object> events = streams.toList();
        assertThat(events.size(), is(1));

        final HearingAllocatedForListingV2 allocatedForListingV2 = (HearingAllocatedForListingV2) events.get(0);
        final ProsecutionCaseDefendantOffenceIdsV2 prosecutionCaseDefendantOffenceIdsV2 = allocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0);
        assertThat(prosecutionCaseDefendantOffenceIdsV2.getId(), is(case1Id));

        final DefendantOffenceIdsV2 defendantOffenceIdsV2 = prosecutionCaseDefendantOffenceIdsV2.getDefendants().get(0);
        assertThat(defendantOffenceIdsV2.getId(), is(case1Defendant1Id));

        assertThat(defendantOffenceIdsV2.getOffenceIds().size(), is(1));
        assertThat(defendantOffenceIdsV2.getOffenceIds().get(0).getId(), is(case1Defendant1Offence2Id));

        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(0).getOffences().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(0).getOffences().get(0).getId(), is(case1Defendant1Offence2Id));
    }

    @Test
    void shouldUpdateProsecutionCaseDefendantsWhenCasesAddedForHearing() {

        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID case3Id = randomUUID();
        final UUID defendant3Id = randomUUID();
        final UUID offence3Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence().withId(offence1Id).build()))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(asList(Offence.offence().withId(offence2Id).build()))
                                                .build()))
                                        .build())))
                        .build())
                .build());
        final Stream<Object> addedCasesForHearing = hearing.addCasesForHearing(asList(ProsecutionCase.prosecutionCase()
                .withId(case3Id)
                .withDefendants(asList(uk.gov.justice.core.courts.Defendant.defendant()
                        .withId(defendant3Id)
                        .withOffences(asList(uk.gov.justice.core.courts.Offence.offence().withId(offence3Id).build()))
                        .build()))
                .withProsecutionCaseIdentifier(prosecutionCaseIdentifier()
                        .withProsecutionAuthorityCode(STRING.next())
                        .withProsecutionAuthorityId(randomUUID())
                        .withProsecutionAuthorityReference(STRING.next())
                        .build())
                .build()
        ), asList(offence3Id));

        final AddedCasesForHearing addedCasesForHearing1 = (AddedCasesForHearing) addedCasesForHearing.findFirst().get();

        assertThat(addedCasesForHearing1.getUnAllocatedListedCases().get(0).getId(), is(case3Id));
        assertThat(addedCasesForHearing1.getUnAllocatedListedCases().get(0).getDefendants().get(0).getId(), is(defendant3Id));
        assertThat(addedCasesForHearing1.getUnAllocatedListedCases().get(0).getDefendants().get(0).getOffences().get(0).getId(), is(offence3Id));

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(3));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(2).getId(), is(case3Id));
    }

    @Test
    void shouldRaiseOffenceRemovedEventWhenOffenceIsInAllocatedHearing() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList(asList(Offence.offence().withId(offence1Id).build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence().withId(offence2Id).build())))
                                                .build())))
                                        .build()))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListing.hearingAllocatedForListing()
                .withHearingId(hearingId)
                .withProsecutionCaseDefendantsOffenceIds(asList(ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(case1Id)
                        .withDefendants(asList(DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendant1Id)
                                .withOffenceIds(asList(offence1Id))
                                .build()))
                        .build()))
                .build());


        final List<OffencesRemovedFromExistingAllocatedHearing> events = hearing.removeSelectedOffencesFromExistingHearing(hearingId, asList(offence1Id, offence2Id), Hearing.SOURCE_LISTING, false)
                .map(OffencesRemovedFromExistingAllocatedHearing.class::cast)
                .collect(Collectors.toList());

        assertThat(events.get(0).getHearingId(), is(hearingId));
        assertThat(events.get(0).getIsResultFlow(), is(false));
        assertThat(events.get(0).getOffenceIds().get(0), is(offence1Id));
        assertThat(events.get(0).getOffenceIds().get(1), is(offence2Id));
        final UUID hearingId = randomUUID();
        final UUID seedingHearingId = randomUUID();
        final UUID caseId = randomUUID();
        final UUID offenceId = randomUUID();
        final Hearing hearingAggregate = new Hearing();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final ZonedDateTime startDateTime = ZonedDateTime.now();
        hearingAggregate.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type()
                                .withId(randomUUID())
                                .withDescription("type")
                                .build())
                        .withHearingDays(Arrays.asList(uk.gov.justice.listing.events.HearingDay.hearingDay()
                                        .withStartTime(startDateTime.plusDays(5))
                                        .withDurationMinutes(30)
                                        .withCourtRoomId(courtRoomId)
                                        .withCourtCentreId(courtCentreId)
                                        .withSequence(1)
                                        .build(),
                                uk.gov.justice.listing.events.HearingDay.hearingDay()
                                        .withStartTime(startDateTime.plusDays(5))
                                        .withDurationMinutes(30)
                                        .withCourtRoomId(courtRoomId)
                                        .withCourtCentreId(courtCentreId)
                                        .withSequence(1)
                                        .build()))
                        .withJurisdictionType(CROWN)
                        .withHearingLanguage(uk.gov.justice.core.courts.HearingLanguage.ENGLISH)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(uk.gov.justice.listing.events.Defendant.defendant()
                                        .withId(randomUUID())
                                        .withOffences(Arrays.asList(uk.gov.justice.listing.events.Offence.offence()
                                                .withId(offenceId)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .withJurisdictionType(CROWN)
                                                        .build())
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final Stream<Object> eventStream = hearingAggregate.assignHearingDays(LocalDate.now(), LocalDate.now().plusDays(1), emptyList(), emptyList(), LocalTime.now(), 10, hearingId, new CourtCentre.Builder().build());
        final Object event = eventStream.findFirst().get();
        assertThat(event, notNullValue());
        HearingDaysChangedForHearing hearingDaysChangedForHearing = (HearingDaysChangedForHearing) event;
        assertThat(hearingDaysChangedForHearing.getHearingId(), is(hearingId));
        final List<Object> events2 = hearing.removeSelectedOffencesFromExistingHearing(hearingId, asList(offence1Id, offence2Id), Hearing.SOURCE_LISTING, false)
                .collect(Collectors.toList());

        assertThat(events2.isEmpty(), is(true));

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(0));

    }

    @Test
    void shouldRaiseOffenceRemovedEventWhenOffenceIsInAllocatedHearingWhenSourceIsListing() {
        shouldRaiseOffenceRemovedEventWhenOffenceIsInAllocatedHearing(Hearing.SOURCE_LISTING);
    }

    @Test
    void shouldRaiseOffenceRemovedEventWhenOffenceIsInAllocatedHearingWhenSourceIsHearing() {
        shouldRaiseOffenceRemovedEventWhenOffenceIsInAllocatedHearing(Hearing.SOURCE_HEARING);
    }


    @Test
    void shouldRaiseOffenceRemovedEventWhenOffenceIsInUnAllocatedHearing() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList(asList(Offence.offence().withId(offence1Id).build())))
                                                .build()))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList(asList(Offence.offence().withId(offence2Id).build())))
                                                .build()))
                                        .build()))
                        .build())
                .build());


        final List<OffencesRemovedFromExistingUnallocatedHearing> events = hearing.removeSelectedOffencesFromExistingHearing(hearingId, asList(offence1Id, offence2Id), Hearing.SOURCE_LISTING, false)
                .map(OffencesRemovedFromExistingUnallocatedHearing.class::cast)
                .collect(Collectors.toList());

        assertThat(events.get(0).getHearingId(), is(hearingId));
        assertThat(events.get(0).getOffenceIds().get(0), is(offence1Id));
        assertThat(events.get(0).getOffenceIds().get(1), is(offence2Id));

        final List<Object> events2 = hearing.removeSelectedOffencesFromExistingHearing(hearingId, asList(offence1Id, offence2Id), Hearing.SOURCE_LISTING, false)
                .collect(Collectors.toList());

        assertThat(events2.isEmpty(), is(true));

        assertThat(hearing.getCurrentHearingEventState().getListedCases().isEmpty(), is(true));
    }

    @Test
    void shouldAddNewCaseWhenDefendantCourtProceedingsUpdatedV2() {
        final UUID seedingHearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withEndDate(now().plusDays(1))
                        .withStartDate(now())
                        .withEstimatedMinutes(30)
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(
                                                        Offence.offence()
                                                                .withId(offence2Id)
                                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                        .withSeedingHearingId(seedingHearingId)
                                                                        .build())
                                                                .build())))

                                                .build())))
                                        .build())))
                        .build())
                .build());
        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(2));
        uk.gov.justice.core.courts.Offence offence = uk.gov.justice.core.courts.Offence.offence().build();
        List<uk.gov.justice.core.courts.Offence> offences = new ArrayList<>();
        offences.add(offence);
        List<uk.gov.justice.core.courts.Defendant> defendants = new ArrayList<>();
        uk.gov.justice.core.courts.Defendant defendant = uk.gov.justice.core.courts.Defendant.defendant().withOffences(offences).build();
        defendants.add(defendant);
        ProsecutionCaseIdentifier prosecutionCaseIdentifier = prosecutionCaseIdentifier().build();
        ProsecutionCase prosecutionCase = prosecutionCase().withProsecutionCaseIdentifier(prosecutionCaseIdentifier).withDefendants(defendants).build();
        hearing.apply(DefendantCourtProceedingsUpdatedV2.defendantCourtProceedingsUpdatedV2().withHearingId(randomUUID()).withProsecutionCase(prosecutionCase).build());
        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(3));
    }

    @Test
    void shouldAddNewDefendantWhenDefendantCourtProceedingsUpdatedV2WithSameCaseWithDifferentDefendant() {
        final UUID seedingHearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID defendant3Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID offence3Id = randomUUID();


        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withEndDate(now().plusDays(1))
                        .withStartDate(now())
                        .withEstimatedMinutes(30)
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(
                                                        Offence.offence()
                                                                .withId(offence2Id)
                                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                        .withSeedingHearingId(seedingHearingId)
                                                                        .build())
                                                                .build())))

                                                .build())))
                                        .build())))
                        .build())
                .build());
        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(2));
        uk.gov.justice.core.courts.Offence offence = uk.gov.justice.core.courts.Offence.offence().withId(offence3Id).build();
        List<uk.gov.justice.core.courts.Offence> offences = new ArrayList<>();
        offences.add(offence);
        List<uk.gov.justice.core.courts.Defendant> defendants = new ArrayList<>();
        uk.gov.justice.core.courts.Defendant defendant = uk.gov.justice.core.courts.Defendant.defendant().withId(defendant3Id).withOffences(offences).build();
        defendants.add(defendant);
        ProsecutionCaseIdentifier prosecutionCaseIdentifier = prosecutionCaseIdentifier().build();
        ProsecutionCase prosecutionCase = prosecutionCase().withId(case1Id).withProsecutionCaseIdentifier(prosecutionCaseIdentifier).withDefendants(defendants).build();
        hearing.apply(DefendantCourtProceedingsUpdatedV2.defendantCourtProceedingsUpdatedV2().withHearingId(randomUUID()).withProsecutionCase(prosecutionCase).build());
        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(2));
        uk.gov.justice.listing.events.ListedCase listedCase1 = hearing.getCurrentHearingEventState().getListedCases().stream().filter(lc -> lc.getId().equals(case1Id)).findFirst().get();
        assertThat(listedCase1.getDefendants().size(), is(2));
        uk.gov.justice.listing.events.Defendant defendant3 = listedCase1.getDefendants().stream().filter(def -> def.getId().equals(defendant3Id)).findFirst().get();
        assertThat(defendant3.getOffences().size(), is(1));
        assertThat(defendant3.getOffences().get(0).getId(), is(offence3Id));
    }

    @Test
    void shouldAddNewOffenceWhenDefendantCourtProceedingsUpdatedV2WithSameCaseWithSameDefendantButDifferentOffence() {
        final UUID seedingHearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID offence3Id = randomUUID();


        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withEndDate(now().plusDays(1))
                        .withStartDate(now())
                        .withEstimatedMinutes(30)
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(
                                                        Offence.offence()
                                                                .withId(offence2Id)
                                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                        .withSeedingHearingId(seedingHearingId)
                                                                        .build())
                                                                .build())))

                                                .build())))
                                        .build())))
                        .build())
                .build());
        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(2));
        uk.gov.justice.core.courts.Offence offence = uk.gov.justice.core.courts.Offence.offence().withId(offence3Id).build();
        List<uk.gov.justice.core.courts.Offence> offences = new ArrayList<>();
        offences.add(offence);
        List<uk.gov.justice.core.courts.Defendant> defendants = new ArrayList<>();
        uk.gov.justice.core.courts.Defendant defendant = uk.gov.justice.core.courts.Defendant.defendant().withId(defendant1Id).withOffences(offences).build();
        defendants.add(defendant);
        ProsecutionCaseIdentifier prosecutionCaseIdentifier = prosecutionCaseIdentifier().build();
        ProsecutionCase prosecutionCase = prosecutionCase().withId(case1Id).withProsecutionCaseIdentifier(prosecutionCaseIdentifier).withDefendants(defendants).build();
        hearing.apply(DefendantCourtProceedingsUpdatedV2.defendantCourtProceedingsUpdatedV2().withHearingId(randomUUID()).withProsecutionCase(prosecutionCase).build());
        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(2));
        uk.gov.justice.listing.events.ListedCase listedCase1 = hearing.getCurrentHearingEventState().getListedCases().stream().filter(lc -> lc.getId().equals(case1Id)).findFirst().get();
        assertThat(listedCase1.getDefendants().size(), is(1));
        uk.gov.justice.listing.events.Defendant defendant1 = listedCase1.getDefendants().stream().filter(def -> def.getId().equals(defendant1Id)).findFirst().get();
        assertThat(defendant1.getOffences().size(), is(2));
        assertTrue(defendant1.getOffences().stream().anyMatch(o -> o.getId().equals(offence1Id)));
        assertTrue(defendant1.getOffences().stream().anyMatch(o -> o.getId().equals(offence3Id)));
    }

    @Test
    void shouldAddNothingWhenDefendantCourtProceedingsUpdatedV2WithSameCaseWithSameDefendantAmndSameOffence() {
        final UUID seedingHearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();


        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withEndDate(now().plusDays(1))
                        .withStartDate(now())
                        .withEstimatedMinutes(30)
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(
                                                        Offence.offence()
                                                                .withId(offence2Id)
                                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                        .withSeedingHearingId(seedingHearingId)
                                                                        .build())
                                                                .build())))

                                                .build())))
                                        .build())))
                        .build())
                .build());
        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(2));
        uk.gov.justice.core.courts.Offence offence = uk.gov.justice.core.courts.Offence.offence().withId(offence1Id).build();
        List<uk.gov.justice.core.courts.Offence> offences = new ArrayList<>();
        offences.add(offence);
        List<uk.gov.justice.core.courts.Defendant> defendants = new ArrayList<>();
        uk.gov.justice.core.courts.Defendant defendant = uk.gov.justice.core.courts.Defendant.defendant().withId(defendant1Id).withOffences(offences).build();
        defendants.add(defendant);
        ProsecutionCaseIdentifier prosecutionCaseIdentifier = prosecutionCaseIdentifier().build();
        ProsecutionCase prosecutionCase = prosecutionCase().withId(case1Id).withProsecutionCaseIdentifier(prosecutionCaseIdentifier).withDefendants(defendants).build();
        hearing.apply(DefendantCourtProceedingsUpdatedV2.defendantCourtProceedingsUpdatedV2().withHearingId(randomUUID()).withProsecutionCase(prosecutionCase).build());
        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(2));
        uk.gov.justice.listing.events.ListedCase listedCase1 = hearing.getCurrentHearingEventState().getListedCases().stream().filter(lc -> lc.getId().equals(case1Id)).findFirst().get();
        assertThat(listedCase1.getDefendants().size(), is(1));
        uk.gov.justice.listing.events.Defendant defendant1 = listedCase1.getDefendants().stream().filter(def -> def.getId().equals(defendant1Id)).findFirst().get();
        assertThat(defendant1.getOffences().size(), is(1));
        assertTrue(defendant1.getOffences().stream().anyMatch(o -> o.getId().equals(offence1Id)));
    }

    @Test
    void shouldUpdateCaseIdentifier() {
        final UUID prosecutionAuthorityId = randomUUID();
        final String prosecutionAuthorityCode = "code";

        final UUID case1Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID seedingHearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(defendant1Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(offence1Id)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(CROWN)
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .build())
                                                .build())))
                                        .build())))
                                .build()))
                        .build())
                .build());

        Stream<Object> events = hearing.updateCaseIdentifier(prosecutionAuthorityId, prosecutionAuthorityCode, case1Id);
        CaseIdentifierUpdated caseIdentifierUpdated = (CaseIdentifierUpdated) events.toList().get(0);
        assertThat(caseIdentifierUpdated.getProsecutionCaseId(), is(case1Id));
        assertThat(caseIdentifierUpdated.getProsecutionAuthorityId(), is(prosecutionAuthorityId));
        assertThat(caseIdentifierUpdated.getProsecutionAuthorityCode(), is(prosecutionAuthorityCode));

    }


    @Test
    void shouldTestCurrentHearingEventStateWithAddedMultipleDefendantsInSameCaseWhenCaseSplitAtDefendantLevelAndMergedBack() {

        final UUID defendantId = randomUUID();
        final UUID defendantId2 = randomUUID();
        final UUID prosecutionCaseId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID offenceId2 = randomUUID();
        final UUID seedingHearingId = randomUUID();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(prosecutionCaseId)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(offenceId)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(CROWN)
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .build())
                                                .build())))
                                        .build())))
                                .build()))
                        .build())
                .build());

        hearing.apply(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(prosecutionCaseId)
                        .withDefendants(asList(Defendant.defendant()
                                .withId(defendantId2)
                                .withOffences(asList(Offence.offence()
                                        .withId(offenceId2)
                                        .withSeedingHearing(SeedingHearing.seedingHearing().withSeedingHearingId(seedingHearingId).withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN).build())
                                        .build()))
                                .build()))
                        .build()))
                .build());

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getId(), is(prosecutionCaseId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().size(), is(2));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().stream().filter(d -> d.getId().equals(defendantId)).findFirst().get().getId(), is(defendantId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().stream().filter(d -> d.getId().equals(defendantId2)).findFirst().get().getId(), is(defendantId2));

    }

    @Test
    void shouldTestCurrentHearingEventStateWithAddedMultipleOffencesInSameDefendantWhenCaseSplitAtOffenceLevelLevelAndMergedBack() {

        final UUID defendantId = randomUUID();
        final UUID prosecutionCaseId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID offenceId2 = randomUUID();
        final UUID seedingHearingId = randomUUID();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(prosecutionCaseId)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(offenceId)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(CROWN)
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .build())
                                                .build())))
                                        .build())))
                                .build()))
                        .build())
                .build());

        hearing.apply(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(prosecutionCaseId)
                        .withDefendants(asList(Defendant.defendant()
                                .withId(defendantId)
                                .withOffences(asList(Offence.offence()
                                        .withId(offenceId2)
                                        .withSeedingHearing(SeedingHearing.seedingHearing().withSeedingHearingId(seedingHearingId).withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN).build())
                                        .build()))
                                .build()))
                        .build()))
                .build());

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getId(), is(prosecutionCaseId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().stream().filter(d -> d.getId().equals(defendantId)).findFirst().get().getId(), is(defendantId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(0).getOffences().size(), is(2));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(0).getOffences().stream().filter(o -> o.getId().equals(offenceId)).findFirst().get().getId(), is(offenceId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(0).getOffences().stream().filter(o -> o.getId().equals(offenceId2)).findFirst().get().getId(), is(offenceId2));
    }

    @Test
    void shouldTestCurrentHearingEventStateWithAddedMultipleOffencesInSameDefendantWhenCaseSplitAtOffenceLevelLevelAndMergedBackAndSameOffenceisBeingAdded() {

        final UUID defendantId = randomUUID();
        final UUID prosecutionCaseId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID offenceId2 = randomUUID();
        final UUID seedingHearingId = randomUUID();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(prosecutionCaseId)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference")
                                        .build())
                                .withDefendants((asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withOffences((asList(Offence.offence()
                                                .withId(offenceId)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(CROWN)
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .build())
                                                .build(), Offence.offence()
                                                .withId(offenceId2)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(CROWN)
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .build())
                                                .build())))
                                        .build())))
                                .build()))
                        .build())
                .build());

        hearing.apply(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(prosecutionCaseId)
                        .withDefendants(asList(Defendant.defendant()
                                .withId(defendantId)
                                .withOffences(asList(Offence.offence()
                                        .withId(offenceId2)
                                        .withSeedingHearing(SeedingHearing.seedingHearing().withSeedingHearingId(seedingHearingId).withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN).build())
                                        .build()))
                                .build()))
                        .build()))
                .build());

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getId(), is(prosecutionCaseId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().stream().filter(d -> d.getId().equals(defendantId)).findFirst().get().getId(), is(defendantId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(0).getOffences().size(), is(2));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(0).getOffences().stream().filter(o -> o.getId().equals(offenceId)).findFirst().get().getId(), is(offenceId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(0).getOffences().stream().filter(o -> o.getId().equals(offenceId2)).findFirst().get().getId(), is(offenceId2));
    }

    @Test
    void shouldTestCurrentHearingEventStateWithAddedMultipleCasesWhenNewCaseIsBeingAdded() {

        final UUID defendantId = randomUUID();
        final UUID prosecutionCaseId = randomUUID();
        final UUID prosecutionCaseId1 = randomUUID();
        final UUID defendantId2 = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID offenceId2 = randomUUID();
        final UUID offenceId3 = randomUUID();
        final UUID seedingHearingId = randomUUID();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(prosecutionCaseId)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference")
                                        .build())
                                .withDefendants((asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withOffences((asList(Offence.offence()
                                                .withId(offenceId)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(CROWN)
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .build())
                                                .build(), Offence.offence()
                                                .withId(offenceId2)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(CROWN)
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .build())
                                                .build())))
                                        .build())))
                                .build()))
                        .build())
                .build());

        hearing.apply(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(prosecutionCaseId1)
                        .withDefendants(asList(Defendant.defendant()
                                .withId(defendantId2)
                                .withOffences(asList(Offence.offence()
                                        .withId(offenceId3)
                                        .withSeedingHearing(SeedingHearing.seedingHearing().withSeedingHearingId(seedingHearingId).withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN).build())
                                        .build()))
                                .build()))
                        .build()))
                .build());

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(2));
        final uk.gov.justice.listing.events.ListedCase listedCase1 = hearing.getCurrentHearingEventState().getListedCases().stream().filter(pc -> pc.getId().equals(prosecutionCaseId)).findFirst().get();
        assertThat(listedCase1.getDefendants().size(), is(1));
        assertThat(listedCase1.getDefendants().stream().filter(d -> d.getId().equals(defendantId)).findFirst().get().getId(), is(defendantId));
        assertThat(listedCase1.getDefendants().get(0).getOffences().size(), is(2));
        assertThat(listedCase1.getDefendants().get(0).getOffences().stream().filter(o -> o.getId().equals(offenceId)).findFirst().get().getId(), is(offenceId));
        assertThat(listedCase1.getDefendants().get(0).getOffences().stream().filter(o -> o.getId().equals(offenceId2)).findFirst().get().getId(), is(offenceId2));
        final uk.gov.justice.listing.events.ListedCase listedCase2 = hearing.getCurrentHearingEventState().getListedCases().stream().filter(pc -> pc.getId().equals(prosecutionCaseId1)).findFirst().get();
        assertThat(listedCase2.getDefendants().size(), is(1));
        assertThat(listedCase2.getDefendants().stream().filter(d -> d.getId().equals(defendantId2)).findFirst().get().getId(), is(defendantId2));
        assertThat(listedCase2.getDefendants().get(0).getOffences().size(), is(1));
        assertThat(listedCase2.getDefendants().get(0).getOffences().stream().filter(o -> o.getId().equals(offenceId3)).findFirst().get().getId(), is(offenceId3));

    }

    @Test
    void shouldKeepAllOffencesIntoProsecutionCaseDefendantOffenceIdsWhenHearingExtendedWithNewCase() {

        final UUID defendantId = randomUUID();
        final UUID prosecutionCaseId = randomUUID();
        final UUID prosecutionCaseId1 = randomUUID();
        final UUID defendantId2 = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID offenceId2 = randomUUID();
        final UUID offenceId3 = randomUUID();
        final UUID seedingHearingId = randomUUID();

        uk.gov.justice.listing.events.Hearing firstHearing = uk.gov.justice.listing.events.Hearing.hearing()
                .withId(hearingId)
                .withType(uk.gov.justice.listing.events.Type.type().build())
                .withHearingLanguage(HearingLanguage.ENGLISH)
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                .withHearingDays(asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                .withStartDate(LocalDate.now())
                .withEndDate(LocalDate.now())
                .withCourtRoomId(randomUUID())
                .withAllocated(Boolean.TRUE)
                .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(prosecutionCaseId)
                        .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                .withCaseReference("caseReference")
                                .build())
                        .withDefendants((asList(Defendant.defendant()
                                .withId(defendantId)
                                .withOffences((asList(Offence.offence()
                                        .withId(offenceId)
                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                .withJurisdictionType(CROWN)
                                                .withSeedingHearingId(seedingHearingId)
                                                .build())
                                        .build(), Offence.offence()
                                        .withId(offenceId2)
                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                .withJurisdictionType(CROWN)
                                                .withSeedingHearingId(seedingHearingId)
                                                .build())
                                        .build())))
                                .build())))
                        .build()))
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(firstHearing)
                .build());

        uk.gov.justice.listing.events.ListedCase newCase = uk.gov.justice.listing.events.ListedCase.listedCase()
                .withId(prosecutionCaseId1)
                .withMarkers(singletonList(Marker.marker().build()))
                .withDefendants(asList(Defendant.defendant()
                        .withId(defendantId2)
                        .withOffences(asList(Offence.offence()
                                .withId(offenceId3)
                                .withSeedingHearing(SeedingHearing.seedingHearing().withSeedingHearingId(seedingHearingId).withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN).build())
                                .build()))
                        .build()))
                .build();

        uk.gov.justice.listing.events.Hearing extendedHearing = uk.gov.justice.listing.events.Hearing.hearing()
                .withValuesFrom(firstHearing)
                .withListedCases(asList(firstHearing.getListedCases().get(0), newCase))
                .build();

        hearing.apply(HearingListedCaseUpdated.hearingListedCaseUpdated()
                .withHearing(extendedHearing)
                .withUnAllocatedListedCases(asList(newCase))
                .build());

        AllocatedHearingExtendedForListingV2 allocatedHearingExtendedForListingV2s = hearing.applyAllocationRulesForExtendedHearing(extendedHearing, false, false).findFirst().map(AllocatedHearingExtendedForListingV2.class::cast).orElse(null);

        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().size(), is(2));
        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().get(0).getId(), is(prosecutionCaseId));
        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().size(), is(1));
        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0).getId(), is(defendantId));
        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0).getOffenceIds().size(), is(2));
        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0).getOffenceIds().get(0), is(offenceId));
        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0).getOffenceIds().get(1), is(offenceId2));

        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().get(1).getId(), is(prosecutionCaseId1));
        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().get(1).getDefendants().size(), is(1));
        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().get(1).getDefendants().get(0).getId(), is(defendantId2));
        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().get(1).getDefendants().get(0).getOffenceIds().size(), is(1));
        assertThat(allocatedHearingExtendedForListingV2s.getProsecutionCaseDefendantsOffenceIds().get(1).getDefendants().get(0).getOffenceIds().get(0), is(offenceId3));


    }

    @Test
    void shouldRaiseHearingAllocationEventWhenHearingIsAllocatedAfterAddingCaseIntoAnUnallocatedHearingFromAnotherUnAllocatedHearing() {

        final UUID defendantId = randomUUID();
        final UUID prosecutionCaseId = randomUUID();
        final UUID prosecutionCaseId1 = randomUUID();
        final UUID defendantId2 = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID offenceId2 = randomUUID();
        final UUID offenceId3 = randomUUID();
        final UUID seedingHearingId = randomUUID();

        uk.gov.justice.listing.events.Hearing firstHearing = uk.gov.justice.listing.events.Hearing.hearing()
                .withId(hearingId)
                .withType(uk.gov.justice.listing.events.Type.type().build())
                .withHearingLanguage(HearingLanguage.ENGLISH)
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                .withHearingDays(singletonList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                .withStartDate(LocalDate.now())
                .withEndDate(LocalDate.now())
                .withCourtCentreId(randomUUID())
                .withAllocated(Boolean.FALSE)
                .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(prosecutionCaseId)
                        .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                .withCaseReference("caseReference")
                                .build())
                        .withDefendants((asList(Defendant.defendant()
                                .withId(defendantId)
                                .withOffences((asList(Offence.offence()
                                        .withId(offenceId)
                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                .withJurisdictionType(CROWN)
                                                .withSeedingHearingId(seedingHearingId)
                                                .build())
                                        .build(), Offence.offence()
                                        .withId(offenceId2)
                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                .withJurisdictionType(CROWN)
                                                .withSeedingHearingId(seedingHearingId)
                                                .build())
                                        .build())))
                                .build())))
                        .build()))
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(firstHearing)
                .build());

        uk.gov.justice.listing.events.ListedCase newCase = uk.gov.justice.listing.events.ListedCase.listedCase()
                .withId(prosecutionCaseId1)
                .withMarkers(singletonList(Marker.marker().build()))
                .withDefendants(asList(Defendant.defendant()
                        .withId(defendantId2)
                        .withOffences(asList(Offence.offence()
                                .withId(offenceId3)
                                .withSeedingHearing(SeedingHearing.seedingHearing().withSeedingHearingId(seedingHearingId).withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN).build())
                                .build()))
                        .build()))
                .build();

        uk.gov.justice.listing.events.Hearing extendedHearing = uk.gov.justice.listing.events.Hearing.hearing()
                .withValuesFrom(firstHearing)
                .withListedCases(asList(firstHearing.getListedCases().get(0), newCase))
                .build();

        hearing.apply(HearingListedCaseUpdated.hearingListedCaseUpdated()
                .withHearing(extendedHearing)
                .withUnAllocatedListedCases(asList(newCase))
                .build());
        hearing.assignCourtRoom(randomUUID(), hearingId, Optional.empty());

        final Stream<Object> listingAllocationStreams = hearing.applyAllocationRules(asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(prosecutionCaseId)
                        .withDefendants(asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendantId)
                                .withOffences(asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build(),
                uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(prosecutionCaseId1)
                        .withDefendants(asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendantId2)
                                .withOffences(asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId2)
                                        .build(), uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId3)
                                        .build()))
                                .build()))
                        .build()), true, true);

        List<Object> listingAllocationEvents = listingAllocationStreams.toList();

        assertThat(listingAllocationEvents.size(), is(1));
        final HearingAllocatedForListingV2 hearingAllocatedForListingV2 = (HearingAllocatedForListingV2) listingAllocationEvents.get(0);
        assertThat(hearingAllocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0)
                .getOffenceIds().get(0).getSeedingHearing().getSeedingHearingId(), is(seedingHearingId));

        assertThat(hearingAllocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0)
                .getOffenceIds().get(0).getId(), is(offenceId));

        assertThat(hearingAllocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(1).getDefendants().get(0)
                .getOffenceIds().get(0).getSeedingHearing().getSeedingHearingId(), is(seedingHearingId));
    }

    @Test
    void testOffencesRemovedFromExistingOffencesFromUnAllocatedHearingAfterCasesAddedToHearing() {

        final UUID defendantId = randomUUID();
        final UUID defendantId2 = randomUUID();
        final UUID prosecutionCaseId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID offenceId2 = randomUUID();
        final UUID seedingHearingId = randomUUID();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(prosecutionCaseId)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(offenceId)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(CROWN)
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .build())
                                                .build())))
                                        .build())))
                                .build()))
                        .build())
                .build());

        hearing.apply(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(prosecutionCaseId)
                        .withDefendants(asList(Defendant.defendant()
                                .withId(defendantId2)
                                .withOffences(asList(Offence.offence()
                                        .withId(offenceId2)
                                        .withSeedingHearing(SeedingHearing.seedingHearing().withSeedingHearingId(seedingHearingId).withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN).build())
                                        .build()))
                                .build()))
                        .build()))
                .build());

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getId(), is(prosecutionCaseId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().size(), is(2));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().stream().filter(d -> d.getId().equals(defendantId)).findFirst().get().getId(), is(defendantId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().stream().filter(d -> d.getId().equals(defendantId2)).findFirst().get().getId(), is(defendantId2));

        hearing.apply(OffencesRemovedFromExistingUnallocatedHearing.offencesRemovedFromExistingUnallocatedHearing().withHearingId(hearingId).withOffenceIds(asList(offenceId2)).build());

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getId(), is(prosecutionCaseId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().stream().filter(d -> d.getId().equals(defendantId)).findFirst().get().getId(), is(defendantId));


    }


    @Test
    void shouldRaiseHearingAllocationEventWhenHearingIsAllocatedAfterAddingCaseIntoAnUnallocatedHearingFromAnotherUnAllocatedHearingRepeatedly() {

        final UUID defendantId = randomUUID();
        final UUID prosecutionCaseId = randomUUID();
        final UUID prosecutionCaseId1 = randomUUID();
        final UUID prosecutionCaseId2 = randomUUID();
        final UUID defendantId2 = randomUUID();
        final UUID defendantId3 = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID offenceId2 = randomUUID();
        final UUID offenceId3 = randomUUID();
        final UUID offenceId4 = randomUUID();
        final UUID seedingHearingId = randomUUID();

        uk.gov.justice.listing.events.Hearing firstHearing = uk.gov.justice.listing.events.Hearing.hearing()
                .withId(hearingId)
                .withType(uk.gov.justice.listing.events.Type.type().build())
                .withHearingLanguage(HearingLanguage.ENGLISH)
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                .withHearingDays(singletonList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                .withStartDate(LocalDate.now())
                .withEndDate(LocalDate.now())
                .withCourtRoomId(randomUUID())
                .withAllocated(Boolean.FALSE)
                .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(prosecutionCaseId)
                        .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                .withCaseReference("caseReference")
                                .build())
                        .withDefendants((asList(Defendant.defendant()
                                .withId(defendantId)
                                .withOffences((asList(Offence.offence()
                                        .withId(offenceId)
                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                .withJurisdictionType(CROWN)
                                                .withSeedingHearingId(seedingHearingId)
                                                .build())
                                        .build(), Offence.offence()
                                        .withId(offenceId2)
                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                .withJurisdictionType(CROWN)
                                                .withSeedingHearingId(seedingHearingId)
                                                .build())
                                        .build())))
                                .build())))
                        .build()))
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(firstHearing)
                .build());

        uk.gov.justice.listing.events.ListedCase newCase1 = uk.gov.justice.listing.events.ListedCase.listedCase()
                .withId(prosecutionCaseId1)
                .withMarkers(singletonList(Marker.marker().build()))
                .withDefendants(asList(Defendant.defendant()
                        .withId(defendantId2)
                        .withOffences(asList(Offence.offence()
                                .withId(offenceId3)
                                .withSeedingHearing(SeedingHearing.seedingHearing().withSeedingHearingId(seedingHearingId).withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN).build())
                                .build()))
                        .build()))
                .build();

        uk.gov.justice.listing.events.Hearing extendedHearing1 = uk.gov.justice.listing.events.Hearing.hearing()
                .withValuesFrom(firstHearing)
                .withListedCases(asList(firstHearing.getListedCases().get(0), newCase1))
                .build();

        hearing.apply(HearingListedCaseUpdated.hearingListedCaseUpdated()
                .withHearing(extendedHearing1)
                .withUnAllocatedListedCases(asList(newCase1))
                .build());

        uk.gov.justice.listing.events.ListedCase newCase2 = uk.gov.justice.listing.events.ListedCase.listedCase()
                .withId(prosecutionCaseId2)
                .withMarkers(singletonList(Marker.marker().build()))
                .withDefendants(asList(Defendant.defendant()
                        .withId(defendantId3)
                        .withOffences(asList(Offence.offence()
                                .withId(offenceId4)
                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                        .withSeedingHearingId(seedingHearingId).withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN).build())
                                .build()))
                        .build()))
                .build();
        uk.gov.justice.listing.events.Hearing extendedHearing2 = uk.gov.justice.listing.events.Hearing.hearing()
                .withValuesFrom(firstHearing)
                .withListedCases(asList(firstHearing.getListedCases().get(0), newCase1, newCase2))
                .build();

        hearing.apply(HearingListedCaseUpdated.hearingListedCaseUpdated()
                .withHearing(extendedHearing2)
                .withUnAllocatedListedCases(asList(newCase2))
                .build());

        final Stream<Object> listingAllocationStreams = hearing
                .applyAllocationRules(asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(prosecutionCaseId)
                        .withDefendants(asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendantId)
                                .withOffences(asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build(),
                uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(prosecutionCaseId1)
                        .withDefendants(asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendantId2)
                                .withOffences(asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId2)
                                        .build(), uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId3)
                                        .build()))
                                .build()))
                        .build(),
                uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(prosecutionCaseId2)
                        .withDefendants(asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendantId2)
                                .withOffences(asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId4)
                                        .build()))
                                .build()))
                        .build()), true, true);

        List<Object> listingAllocationEvents = listingAllocationStreams.toList();

        assertThat(listingAllocationEvents.size(), is(1));
        final HearingAllocatedForListingV2 hearingAllocatedForListingV2 = (HearingAllocatedForListingV2) listingAllocationEvents.get(0);
        assertThat(hearingAllocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0)
                .getOffenceIds().get(0).getSeedingHearing().getSeedingHearingId(), is(seedingHearingId));

        assertThat(hearingAllocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(0).getDefendants().get(0)
                .getOffenceIds().get(0).getId(), is(offenceId));

        assertThat(hearingAllocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(1).getDefendants().get(0)
                .getOffenceIds().get(0).getSeedingHearing().getSeedingHearingId(), is(seedingHearingId));

        assertThat(hearingAllocatedForListingV2.getProsecutionCaseDefendantsOffenceIds().get(2).getDefendants().get(0)
                .getOffenceIds().get(0).getSeedingHearing().getSeedingHearingId(), is(seedingHearingId));

    }

    @Test
    void testOffencesRemovedFromExistingOffencesFromAllocatedHearingAfterCasesAddedToHearing() {

        final UUID defendantId = randomUUID();
        final UUID defendantId2 = randomUUID();
        final UUID prosecutionCaseId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID offenceId2 = randomUUID();
        final UUID seedingHearingId = randomUUID();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(prosecutionCaseId)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(offenceId)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(CROWN)
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .build())
                                                .build())))
                                        .build())))
                                .build()))
                        .build())
                .build());

        hearing.apply(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(prosecutionCaseId)
                        .withDefendants(asList(Defendant.defendant()
                                .withId(defendantId2)
                                .withOffences(asList(Offence.offence()
                                        .withId(offenceId2)
                                        .withSeedingHearing(SeedingHearing.seedingHearing().withSeedingHearingId(seedingHearingId).withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN).build())
                                        .build()))
                                .build()))
                        .build()))
                .build());

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getId(), is(prosecutionCaseId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().size(), is(2));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().stream().filter(d -> d.getId().equals(defendantId)).findFirst().get().getId(), is(defendantId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().stream().filter(d -> d.getId().equals(defendantId2)).findFirst().get().getId(), is(defendantId2));

        hearing.apply(OffencesRemovedFromExistingAllocatedHearing.offencesRemovedFromExistingAllocatedHearing().withHearingId(hearingId).withOffenceIds(asList(offenceId)).build());

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getId(), is(prosecutionCaseId));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().size(), is(1));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().stream().filter(d -> d.getId().equals(defendantId2)).findFirst().get().getId(), is(defendantId2));


    }

    @Test
    void shouldNotRaiseHearingVacatedEventAsBoxWorkHearingDoesNotExistInListingContext() {

        final UUID vacatingTrialReasonId = randomUUID();
        final Stream<Object> events = hearing.hearingVacateTrial(Optional.of(vacatingTrialReasonId));
        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(0));

    }

    @Test
    void shouldRaiseUnallocatedDeleteHearingEvent() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();


        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build()))
                                                .build()))
                                        .build()))
                        .build())
                .build());

        hearing.apply(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(case2Id)
                        .withDefendants(asList(Defendant.defendant()
                                .withId(defendant2Id)
                                .withOffences(asList(Offence.offence()
                                        .withId(offence2Id)
                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                                                .withSeedingHearingId(seedingHearingId)
                                                .build())
                                        .build()))
                                .build()))
                        .build()))
                .build());

        final Stream<Object> events = hearing.deleteHearing(seedingHearingId, hearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());
        assertThat(eventsList.size(), is(1));

        final UnallocatedHearingDeleted unallocatedHearingDeleted = (UnallocatedHearingDeleted) eventsList.get(0);

        assertThat(unallocatedHearingDeleted.getHearingId(), is(hearingId));
    }

    @Test
    void shouldNotAddOffenceWhenAllOffencesOfDefendantRemoved()  {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID case3Id = randomUUID();
        final UUID case4Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant2Id = randomUUID();
        final UUID case1Defendant3Id = randomUUID();
        final UUID case2Defendant1Id = randomUUID();
        final UUID case3Defendant1Id = randomUUID();
        final UUID case4Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID case1Defendant2Offence1Id = randomUUID();
        final UUID case1Defendant3Offence1Id = randomUUID();
        final UUID case2Defendant1Offence1Id = randomUUID();
        final UUID case2Defendant1Offence2Id = randomUUID();
        final UUID case3Defendant1Offence1Id = randomUUID();
        final UUID case3Defendant1Offence2Id = randomUUID();
        final UUID case4Defendant1Offence1Id = randomUUID();
        final UUID case4Defendant1Offence2Id = randomUUID();
        final UUID case1Defendant2Offence2Id = randomUUID();
        final UUID case1Defendant3Offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();
        final UUID case1Defendant2Offence3Id = randomUUID();

        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(seedingHearingId)
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference1")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build(),Defendant.defendant()
                                        .withId(case1Defendant2Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case1Defendant2Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build(),Defendant.defendant()
                                        .withId(case1Defendant3Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case1Defendant3Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build())))
                                .build(),uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case2Id)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference2")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(case2Defendant1Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case2Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build(),Offence.offence()
                                                .withId(case2Defendant1Offence2Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build())))
                                .build(),uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case3Id)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference3")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(case2Defendant1Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case3Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build(),Offence.offence()
                                                .withId(case3Defendant1Offence2Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build())))
                                .build(),uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case4Id)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference4")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(case2Defendant1Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case4Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build(),Offence.offence()
                                                .withId(case4Defendant1Offence2Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build())))
                                .build()))
                        .build())
                .build());


        hearing.apply(HearingAllocatedForListingV2.hearingAllocatedForListingV2()
                .withHearingId(hearingId)
                .withCourtRoomId(randomUUID())
                .withProsecutionCaseDefendantsOffenceIds(new ArrayList<>(asList(
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case1Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case1Defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(OffenceIds.offenceIds()
                                                .withId(case1Defendant1Offence1Id)
                                                .build())))
                                        .build(),DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case1Defendant2Id)
                                        .withOffenceIds(new ArrayList<>(asList(OffenceIds.offenceIds()
                                                .withId(case1Defendant2Offence1Id)
                                                .build())))
                                        .build(),DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case1Defendant3Id)
                                        .withOffenceIds(new ArrayList<>(asList(OffenceIds.offenceIds()
                                                .withId(case1Defendant3Offence1Id)
                                                .build())))
                                        .build())))
                                .build(),
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case2Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case2Defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(
                                                OffenceIds.offenceIds().withId(case2Defendant1Offence1Id).build(),
                                                OffenceIds.offenceIds().withId(case2Defendant1Offence2Id).build())))
                                        .build())))
                                .build(),
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case3Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case3Defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(
                                                OffenceIds.offenceIds().withId(case3Defendant1Offence1Id).build(),
                                                OffenceIds.offenceIds().withId(case3Defendant1Offence2Id).build())))
                                        .build())))
                                .build(),
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case4Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case4Defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(
                                                OffenceIds.offenceIds().withId(case4Defendant1Offence1Id).build(),
                                                OffenceIds.offenceIds().withId(case4Defendant1Offence2Id).build())))
                                        .build())))
                                .build())))
                .build());
        hearing.apply(OffenceAdded.offenceAdded()
                .withHearingId(hearingId)
                .withCaseId(case1Id)
                .withDefendantId(case1Defendant2Id)
                .withOffence(Offence.offence()
                        .withId(case1Defendant2Offence2Id)
                        .withSeedingHearing(seedingHearing)
                        .build())
                .build());

        hearing.apply(OffenceAdded.offenceAdded()
                .withHearingId(hearingId)
                .withCaseId(case1Id)
                .withDefendantId(case1Defendant3Id)
                .withOffence(Offence.offence()
                        .withId(case1Defendant3Offence2Id)
                        .withSeedingHearing(seedingHearing)
                        .build())
                .build());

        hearing.apply(OffencesRemovedFromExistingAllocatedHearing.offencesRemovedFromExistingAllocatedHearing()
                .withHearingId(hearingId)
                .withOffenceIds(asList(case1Defendant2Offence1Id,case1Defendant2Offence2Id))
                .build());

        final Stream<Object> events = hearing.addOffences(case1Id, case1Defendant2Id, asList(uk.gov.moj.cpp.listing.domain.Offence.offence()
                .withId(case1Defendant2Offence3Id)
                .withSeedingHearing(Optional.of(uk.gov.moj.cpp.listing.domain.SeedingHearing.seedingHearing()
                        .withSeedingHearingId(seedingHearingId)
                        .build()))
                .build()));

        final List<Object> eventsList = events.collect(Collectors.toList());

        assertThat(eventsList.size(), is(0));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(4));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().size(), is(2));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(1).getOffences().size(), is(2));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().get(0).getDefendants().get(1).getOffences().get(0).getId(), is(case1Defendant3Offence1Id));

    }

    @Test
    public void shouldNotDefendantWhenAllDefendantOfCaseAreRemoved()  {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID case3Id = randomUUID();
        final UUID case4Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant2Id = randomUUID();
        final UUID case1Defendant3Id = randomUUID();
        final UUID case2Defendant1Id = randomUUID();
        final UUID case3Defendant1Id = randomUUID();
        final UUID case4Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID case1Defendant2Offence1Id = randomUUID();
        final UUID case1Defendant3Offence1Id = randomUUID();
        final UUID case2Defendant1Offence1Id = randomUUID();
        final UUID case2Defendant1Offence2Id = randomUUID();
        final UUID case3Defendant1Offence1Id = randomUUID();
        final UUID case3Defendant1Offence2Id = randomUUID();
        final UUID case4Defendant1Offence1Id = randomUUID();
        final UUID case4Defendant1Offence2Id = randomUUID();
        final UUID case1Defendant2Offence2Id = randomUUID();
        final UUID case1Defendant3Offence2Id = randomUUID();
        final UUID seedingHearingId = randomUUID();
        final UUID case1Defendant2Offence3Id = randomUUID();

        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(seedingHearingId)
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference1")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build(),Defendant.defendant()
                                        .withId(case1Defendant2Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case1Defendant2Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build(),Defendant.defendant()
                                        .withId(case1Defendant3Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case1Defendant3Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build())))
                                .build(),uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case2Id)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference2")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(case2Defendant1Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case2Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build(),Offence.offence()
                                                .withId(case2Defendant1Offence2Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build())))
                                .build(),uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case3Id)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference3")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(case2Defendant1Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case3Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build(),Offence.offence()
                                                .withId(case3Defendant1Offence2Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build())))
                                .build(),uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case4Id)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference4")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(case2Defendant1Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case4Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build(),Offence.offence()
                                                .withId(case4Defendant1Offence2Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build())))
                                .build()))
                        .build())
                .build());


        hearing.apply(HearingAllocatedForListingV2.hearingAllocatedForListingV2()
                .withHearingId(hearingId)
                .withCourtRoomId(randomUUID())
                .withProsecutionCaseDefendantsOffenceIds(new ArrayList<>(asList(
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case1Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case1Defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(OffenceIds.offenceIds()
                                                .withId(case1Defendant1Offence1Id)
                                                .build())))
                                        .build(),DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case1Defendant2Id)
                                        .withOffenceIds(new ArrayList<>(asList(OffenceIds.offenceIds()
                                                .withId(case1Defendant2Offence1Id)
                                                .build())))
                                        .build(),DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case1Defendant3Id)
                                        .withOffenceIds(new ArrayList<>(asList(OffenceIds.offenceIds()
                                                .withId(case1Defendant3Offence1Id)
                                                .build())))
                                        .build())))
                                .build(),
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case2Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case2Defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(
                                                OffenceIds.offenceIds().withId(case2Defendant1Offence1Id).build(),
                                                OffenceIds.offenceIds().withId(case2Defendant1Offence2Id).build())))
                                        .build())))
                                .build(),
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case3Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case3Defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(
                                                OffenceIds.offenceIds().withId(case3Defendant1Offence1Id).build(),
                                                OffenceIds.offenceIds().withId(case3Defendant1Offence2Id).build())))
                                        .build())))
                                .build(),
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case4Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(case4Defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(
                                                OffenceIds.offenceIds().withId(case4Defendant1Offence1Id).build(),
                                                OffenceIds.offenceIds().withId(case4Defendant1Offence2Id).build())))
                                        .build())))
                                .build())))
                .build());
        hearing.apply(OffenceAdded.offenceAdded()
                .withHearingId(hearingId)
                .withCaseId(case1Id)
                .withDefendantId(case1Defendant2Id)
                .withOffence(Offence.offence()
                        .withId(case1Defendant2Offence2Id)
                        .withSeedingHearing(seedingHearing)
                        .build())
                .build());

        hearing.apply(OffenceAdded.offenceAdded()
                .withHearingId(hearingId)
                .withCaseId(case1Id)
                .withDefendantId(case1Defendant3Id)
                .withOffence(Offence.offence()
                        .withId(case1Defendant3Offence2Id)
                        .withSeedingHearing(seedingHearing)
                        .build())
                .build());

        hearing.apply(OffencesRemovedFromExistingAllocatedHearing.offencesRemovedFromExistingAllocatedHearing()
                .withHearingId(hearingId)
                .withOffenceIds(asList(case3Defendant1Offence1Id,case3Defendant1Offence2Id))
                .build());

        final Stream<Object> events = hearing.addDefendantsForCourtProceedings(case3Id,asList(uk.gov.moj.cpp.listing.domain.Defendant.defendant()
                .withId(randomUUID())
                .withOffences(asList(uk.gov.moj.cpp.listing.domain.Offence.offence()
                        .withId(randomUUID())
                        .withSeedingHearing(Optional.of(uk.gov.moj.cpp.listing.domain.SeedingHearing.seedingHearing()
                                .withSeedingHearingId(seedingHearingId)
                                .build()))
                        .build()))
                .build()));

        final List<Object> eventsList = events.collect(Collectors.toList());

        assertThat(eventsList.size(), is(0));
        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(3));

    }




    private <T> List<T> asList(T... a) {
        return new ArrayList<>(java.util.Arrays.asList(a));
    }

    private void shouldRaiseOffenceRemovedEventWhenOffenceIsInAllocatedHearing(final String source) {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList(asList(Offence.offence().withId(offence1Id).build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence().withId(offence2Id).build())))
                                                .build())))
                                        .build()))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListing.hearingAllocatedForListing()
                .withHearingId(hearingId)
                .withProsecutionCaseDefendantsOffenceIds(asList(ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(case1Id)
                        .withDefendants(asList(DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendant1Id)
                                .withOffenceIds(asList(offence1Id))
                                .build()))
                        .build()))
                .build());


        final List<OffencesRemovedFromExistingAllocatedHearing> events = hearing.removeSelectedOffencesFromExistingHearing(hearingId, asList(offence1Id, offence2Id), source, false)
                .map(OffencesRemovedFromExistingAllocatedHearing.class::cast)
                .collect(Collectors.toList());

        assertThat(events.get(0).getHearingId(), is(hearingId));
        assertThat(events.get(0).getOffenceIds().get(0), is(offence1Id));
        assertThat(events.get(0).getOffenceIds().get(1), is(offence2Id));
        assertThat(events.get(0).getSourceContext(), is(source));
        final UUID hearingId = randomUUID();
        final UUID seedingHearingId = randomUUID();
        final UUID caseId = randomUUID();
        final UUID offenceId = randomUUID();
        final Hearing hearingAggregate = new Hearing();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final ZonedDateTime startDateTime = ZonedDateTime.now();
        hearingAggregate.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type()
                                .withId(randomUUID())
                                .withDescription("type")
                                .build())
                        .withHearingDays(Arrays.asList(uk.gov.justice.listing.events.HearingDay.hearingDay()
                                        .withStartTime(startDateTime.plusDays(5))
                                        .withDurationMinutes(30)
                                        .withCourtRoomId(courtRoomId)
                                        .withCourtCentreId(courtCentreId)
                                        .withSequence(1)
                                        .build(),
                                uk.gov.justice.listing.events.HearingDay.hearingDay()
                                        .withStartTime(startDateTime.plusDays(5))
                                        .withDurationMinutes(30)
                                        .withCourtRoomId(courtRoomId)
                                        .withCourtCentreId(courtCentreId)
                                        .withSequence(1)
                                        .build()))
                        .withJurisdictionType(CROWN)
                        .withHearingLanguage(uk.gov.justice.core.courts.HearingLanguage.ENGLISH)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(uk.gov.justice.listing.events.Defendant.defendant()
                                        .withId(randomUUID())
                                        .withOffences(Arrays.asList(uk.gov.justice.listing.events.Offence.offence()
                                                .withId(offenceId)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .withJurisdictionType(CROWN)
                                                        .build())
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final Stream<Object> eventStream = hearingAggregate.assignHearingDays(LocalDate.now(), LocalDate.now().plusDays(1), emptyList(), emptyList(), LocalTime.now(), 10, hearingId, new CourtCentre.Builder().build());
        final Object event = eventStream.findFirst().get();
        assertThat(event, notNullValue());
        HearingDaysChangedForHearing hearingDaysChangedForHearing = (HearingDaysChangedForHearing) event;
        assertThat(hearingDaysChangedForHearing.getHearingId(), is(hearingId));
        final List<Object> events2 = hearing.removeSelectedOffencesFromExistingHearing(hearingId, asList(offence1Id, offence2Id), source, false)
                .collect(Collectors.toList());

        assertThat(events2.isEmpty(), is(true));

        assertThat(hearing.getCurrentHearingEventState().getListedCases().size(), is(0));

    }

    @Test
    public void shouldNotRaiseOffenceRemovedEventWhenOffenceIsInAllocatedHearing() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList(asList(Offence.offence().withId(offence1Id).build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence().withId(offence2Id).build())))
                                                .build())))
                                        .build()))
                        .build())
                .build());

        hearing.apply(HearingDeleted.hearingDeleted().withHearingIdToBeDeleted(hearingId).build());


        final Stream<Object> events = hearing.removeSelectedOffencesFromExistingHearing(hearingId, asList(offence1Id, offence2Id), null, false);
        assertThat(events.count(), is(0L));
    }

    @Test
    public void shouldNotRaiseOffenceRemovedEventWhenHearingDeleted() {
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList(asList(Offence.offence().withId(offence1Id).build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence().withId(offence2Id).build())))
                                                .build())))
                                        .build()))
                        .build())
                .build());

        hearing.apply(HearingMarkedAsDuplicate.hearingMarkedAsDuplicate().withHearingId(hearingId).build());


        final Stream<Object> events = hearing.removeSelectedOffencesFromExistingHearing(hearingId, asList(offence1Id, offence2Id), null, null);
        assertThat(events.count(), is(0L));
    }

    @Test
    public void shouldAddDefendantsForCourtProceedings() {
        // Arrange
        final UUID hearingId = randomUUID();
        final UUID caseId = randomUUID();
        final UUID defendantId1 = randomUUID();
        final UUID defendantId2 = randomUUID();
        final UUID offenceId1 = randomUUID();
        final UUID offenceId2 = randomUUID();

        // Create offences
        uk.gov.moj.cpp.listing.domain.Offence offence1 = uk.gov.moj.cpp.listing.domain.Offence.offence().withId(offenceId1)
                .withStatementOfOffence(uk.gov.moj.cpp.listing.domain.StatementOfOffence.statementOfOffence().withLegislation(Optional.empty()).build()).build();
        uk.gov.moj.cpp.listing.domain.Offence offence2 = uk.gov.moj.cpp.listing.domain.Offence.offence().withId(offenceId2)
                .withStatementOfOffence(uk.gov.moj.cpp.listing.domain.StatementOfOffence.statementOfOffence().withLegislation(Optional.empty()).build()).build();

        // Create defendants
        uk.gov.moj.cpp.listing.domain.Defendant defendant1 = uk.gov.moj.cpp.listing.domain.Defendant.defendant().withId(defendantId1).withOffences(singletonList(offence1)).build();
        uk.gov.moj.cpp.listing.domain.Defendant defendant2 = uk.gov.moj.cpp.listing.domain.Defendant.defendant().withId(defendantId2).withOffences(singletonList(offence2)).build();


        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(defendantId1)
                                        .withOffences(new ArrayList(asList(Offence.offence().withId(offenceId1)
                                                .withStatementOfOffence(StatementOfOffence.statementOfOffence().withLegislation("").build()).build())))
                                        .build())))
                                .build()))
                        .build())
                .build());

        // Act
        List<NewDefendantAddedForCourtProceedings> events = hearing.addDefendantsForCourtProceedings(caseId, asList(defendant1, defendant2)).map(o -> (NewDefendantAddedForCourtProceedings)o).toList();

        // Assert
        assertThat(events.size(), is(1));
        assertThat(events.get(0).getHearingId(), is(hearingId));
        assertThat(events.get(0).getDefendant().getId(), is(defendantId2));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantAddedViaCourtProceedings() {
        final UUID caseId = randomUUID();
        final UUID existingDefendantId = randomUUID();
        final UUID existingOffenceId = randomUUID();
        final UUID under18DefendantId = randomUUID();
        final UUID under18MasterDefendantId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        startDate = ZonedDateTime.of(now(), defaultStartTime, UTC).plusDays(30);
        final String under18Dob = hearingStartDate.minusYears(16).toString();


        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).withStartTime(startDate).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(new ArrayList<>(Arrays.asList(Defendant.defendant()
                                        .withId(existingDefendantId)
                                        .withOffences(new ArrayList<>(Arrays.asList(Offence.offence().withId(existingOffenceId).build())))
                                        .build())))
                                .build()))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListing.hearingAllocatedForListing()
                .withHearingId(hearingId)
                .withProsecutionCaseDefendantsOffenceIds(Arrays.asList(ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(DefendantOffenceIds.defendantOffenceIds()
                                .withId(existingDefendantId)
                                .withOffenceIds(Arrays.asList(existingOffenceId))
                                .build()))
                        .build()))
                .build());

        final uk.gov.moj.cpp.listing.domain.Defendant under18Defendant = uk.gov.moj.cpp.listing.domain.Defendant.defendant()
                .withId(under18DefendantId)
                .withMasterDefendantId(Optional.of(under18MasterDefendantId))
                .withDateOfBirth(Optional.of(under18Dob))
                .withOffences(emptyList())
                .build();

        final List<Object> resultEvents = hearing.addDefendantsForCourtProceedings(caseId, asList(under18Defendant))
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(2));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(NewDefendantAddedForCourtProceedings.class));
        assertThat(resultEvents.get(1), CoreMatchers.instanceOf(CourtListRestricted.class));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) resultEvents.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantWhenCasesAddedToAllocatedHearing() {
        final UUID caseId = randomUUID();
        final UUID existingDefendantId = randomUUID();
        final UUID existingOffenceId = randomUUID();
        final UUID under18DefendantId = randomUUID();
        final UUID under18MasterDefendantId = randomUUID();
        final UUID newOffenceId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String under18Dob = hearingStartDate.minusYears(16).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(new ArrayList<>(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(new ArrayList<>(Arrays.asList(Defendant.defendant()
                                        .withId(existingDefendantId)
                                        .withOffences(new ArrayList<>(Arrays.asList(Offence.offence().withId(existingOffenceId).build())))
                                        .build())))
                                .build())))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListing.hearingAllocatedForListing()
                .withHearingId(hearingId)
                .withProsecutionCaseDefendantsOffenceIds(Arrays.asList(ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(DefendantOffenceIds.defendantOffenceIds()
                                .withId(existingDefendantId)
                                .withOffenceIds(Arrays.asList(existingOffenceId))
                                .build()))
                        .build()))
                .build());

        final UUID newCaseId = randomUUID();
        final List<Object> resultEvents = hearing.addCasesToHearing(
                Arrays.asList(ProsecutionCase.prosecutionCase()
                        .withId(newCaseId)
                        .withDefendants(Arrays.asList(uk.gov.justice.core.courts.Defendant.defendant()
                                .withId(under18DefendantId)
                                .withMasterDefendantId(under18MasterDefendantId)
                                .withPersonDefendant(uk.gov.justice.core.courts.PersonDefendant.personDefendant()
                                        .withPersonDetails(uk.gov.justice.core.courts.Person.person()
                                                .withDateOfBirth(under18Dob)
                                                .build())
                                        .build())
                                .withOffences(Arrays.asList(uk.gov.justice.core.courts.Offence.offence().withId(newOffenceId).build()))
                                .build()))
                        .withProsecutionCaseIdentifier(prosecutionCaseIdentifier()
                                .withProsecutionAuthorityCode(STRING.next())
                                .withProsecutionAuthorityId(randomUUID())
                                .withProsecutionAuthorityReference(STRING.next())
                                .build())
                        .build()),
                null, empty())
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(2));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CasesAddedToHearing.class));
        assertThat(resultEvents.get(1), CoreMatchers.instanceOf(CourtListRestricted.class));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) resultEvents.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18SubjectWhenCourtApplicationAddedToAllocatedHearing() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        final UUID under18SubjectId = randomUUID();

        final List<Object> resultEvents = hearing.addCourtApplication(hearingId, courtApplicationWith(
                        applicationParty(randomUUID(), null, hearingStartDate.minusYears(40).toString()),
                        applicationParty(under18SubjectId, randomUUID(), hearingStartDate.minusYears(16).toString()),
                        singletonList(applicationParty(randomUUID(), null, hearingStartDate.minusYears(40).toString()))))
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(2));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CourtApplicationAddedForHearing.class));
        assertThat(resultEvents.get(1), CoreMatchers.instanceOf(CourtListRestricted.class));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) resultEvents.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getCourtApplicationSubjectIds(), hasSize(1));
        assertThat(courtListRestricted.getCourtApplicationSubjectIds(), hasItem(under18SubjectId));
        assertThat(courtListRestricted.getDefendantIds(), is(nullValue()));
        assertThat(courtListRestricted.getCourtApplicationApplicantIds(), is(nullValue()));
        assertThat(courtListRestricted.getCourtApplicationRespondentIds(), is(nullValue()));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18RespondentWhenCourtApplicationAddedToAllocatedHearing() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        final UUID under18RespondentId = randomUUID();

        final List<Object> resultEvents = hearing.addCourtApplication(hearingId, courtApplicationWith(
                        applicationParty(randomUUID(), null, hearingStartDate.minusYears(40).toString()),
                        null,
                        singletonList(applicationParty(under18RespondentId, randomUUID(), hearingStartDate.minusYears(16).toString()))))
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(2));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CourtApplicationAddedForHearing.class));
        assertThat(resultEvents.get(1), CoreMatchers.instanceOf(CourtListRestricted.class));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) resultEvents.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getCourtApplicationRespondentIds(), hasSize(1));
        assertThat(courtListRestricted.getCourtApplicationRespondentIds(), hasItem(under18RespondentId));
        assertThat(courtListRestricted.getDefendantIds(), is(nullValue()));
        assertThat(courtListRestricted.getCourtApplicationSubjectIds(), is(nullValue()));
        assertThat(courtListRestricted.getCourtApplicationApplicantIds(), is(nullValue()));
    }

    @Test
    void shouldNotAutoRestrictUnder18ApplicantWhenCourtApplicationAddedToAllocatedHearing() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        final String under18Dob = hearingStartDate.minusYears(16).toString();

        final List<Object> resultEvents = hearing.addCourtApplication(hearingId, courtApplicationWith(
                        applicationParty(randomUUID(), randomUUID(), under18Dob),
                        null,
                        singletonList(applicationParty(randomUUID(), null, hearingStartDate.minusYears(40).toString()))))
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(1));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CourtApplicationAddedForHearing.class));
    }

    @Test
    void shouldNotEmitCourtListRestrictedWhenCourtApplicationAddedWithOnlyAdultOrUndatedParties() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);

        final List<Object> resultEvents = hearing.addCourtApplication(hearingId, courtApplicationWith(
                        applicationParty(randomUUID(), randomUUID(), hearingStartDate.minusYears(18).toString()),
                        applicationParty(randomUUID(), randomUUID(), null),
                        singletonList(applicationParty(randomUUID(), null, null))))
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(1));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CourtApplicationAddedForHearing.class));
    }

    @Test
    void shouldNotEmitCourtListRestrictedAgainWhenCourtApplicationWithUnder18SubjectIsUpdated() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        final UUID courtApplicationId = randomUUID();
        final uk.gov.moj.cpp.listing.domain.CourtApplicationParty under18Subject = applicationParty(randomUUID(), null, hearingStartDate.minusYears(16).toString());
        hearing.addCourtApplication(hearingId, courtApplicationWithId(courtApplicationId, under18Subject)).collect(Collectors.toList());

        final List<Object> resultEvents = hearing.updateCourtApplication(hearingId, courtApplicationWithId(courtApplicationId, under18Subject))
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(1));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CourtApplicationUpdatedForHearing.class));
    }

    @Test
    void shouldEmitCourtListRestrictedWhenCourtApplicationIsUpdatedWithNewUnder18Subject() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        final UUID courtApplicationId = randomUUID();
        hearing.addCourtApplication(hearingId, courtApplicationWithId(courtApplicationId,
                applicationParty(randomUUID(), null, hearingStartDate.minusYears(40).toString()))).collect(Collectors.toList());
        final UUID under18SubjectId = randomUUID();

        final List<Object> resultEvents = hearing.updateCourtApplication(hearingId, courtApplicationWithId(courtApplicationId,
                        applicationParty(under18SubjectId, null, hearingStartDate.minusYears(16).toString())))
                .collect(Collectors.toList());

        assertUpdatedAndSubjectRestricted(resultEvents, under18SubjectId);
    }

    @Test
    void shouldEmitCourtListRestrictedWhenCourtApplicationSubjectDateOfBirthIsUpdatedToUnder18() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        final UUID courtApplicationId = randomUUID();
        final UUID subjectId = randomUUID();
        hearing.addCourtApplication(hearingId, courtApplicationWithId(courtApplicationId,
                applicationParty(subjectId, null, hearingStartDate.minusYears(40).toString()))).collect(Collectors.toList());

        final List<Object> resultEvents = hearing.updateCourtApplication(hearingId, courtApplicationWithId(courtApplicationId,
                        applicationParty(subjectId, null, hearingStartDate.minusYears(16).toString())))
                .collect(Collectors.toList());

        assertUpdatedAndSubjectRestricted(resultEvents, subjectId);
    }

    @Test
    void shouldNotEmitCourtListRestrictedWhenCourtApplicationIsUpdatedWithAdultSubject() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        final UUID courtApplicationId = randomUUID();
        final uk.gov.moj.cpp.listing.domain.CourtApplicationParty adultSubject = applicationParty(randomUUID(), null, hearingStartDate.minusYears(40).toString());
        hearing.addCourtApplication(hearingId, courtApplicationWithId(courtApplicationId, adultSubject)).collect(Collectors.toList());

        final List<Object> resultEvents = hearing.updateCourtApplication(hearingId, courtApplicationWithId(courtApplicationId, adultSubject))
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(1));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CourtApplicationUpdatedForHearing.class));
    }

    @Test
    void shouldNotEmitCourtListRestrictedOnUpdateWithUnder18SubjectWhenHearingCannotBeAllocated() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        // no court room, so the hearing can't be allocated yet - the allocation path restricts the subject later
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .build())
                .build());
        final UUID courtApplicationId = randomUUID();
        hearing.addCourtApplication(hearingId, courtApplicationWithId(courtApplicationId,
                applicationParty(randomUUID(), null, hearingStartDate.minusYears(40).toString()))).collect(Collectors.toList());

        final List<Object> resultEvents = hearing.updateCourtApplication(hearingId, courtApplicationWithId(courtApplicationId,
                        applicationParty(randomUUID(), null, hearingStartDate.minusYears(16).toString())))
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(1));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CourtApplicationUpdatedForHearing.class));
    }

    private void assertUpdatedAndSubjectRestricted(final List<Object> resultEvents, final UUID subjectId) {
        assertThat(resultEvents, hasSize(2));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CourtApplicationUpdatedForHearing.class));
        assertThat(resultEvents.get(1), CoreMatchers.instanceOf(CourtListRestricted.class));
        final CourtListRestricted courtListRestricted = (CourtListRestricted) resultEvents.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getCourtApplicationSubjectIds(), hasSize(1));
        assertThat(courtListRestricted.getCourtApplicationSubjectIds(), hasItem(subjectId));
        assertThat(courtListRestricted.getDefendantIds(), is(nullValue()));
    }

    private CourtApplication courtApplicationWithId(final UUID courtApplicationId, final uk.gov.moj.cpp.listing.domain.CourtApplicationParty subject) {
        return CourtApplication.courtApplication()
                .withId(courtApplicationId)
                .withApplicationType(STRING.next())
                .withApplicant(applicationParty(randomUUID(), null, null))
                .withSubject(subject)
                .withRespondents(emptyList())
                .build();
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantWhenCasesAddedForHearing() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        final UUID under18DefendantId = randomUUID();

        final List<Object> resultEvents = hearing.addCasesForHearing(
                        singletonList(prosecutionCaseWithDefendant(under18DefendantId, hearingStartDate.minusYears(16).toString())), null)
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(2));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(AddedCasesForHearing.class));
        assertThat(resultEvents.get(1), CoreMatchers.instanceOf(CourtListRestricted.class));
        final CourtListRestricted courtListRestricted = (CourtListRestricted) resultEvents.get(1);
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
    }

    @Test
    void shouldNotEmitCourtListRestrictedWhenOnlyAdultCasesAddedForHearing() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);

        final List<Object> resultEvents = hearing.addCasesForHearing(
                        singletonList(prosecutionCaseWithDefendant(randomUUID(), hearingStartDate.minusYears(40).toString())), null)
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(1));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(AddedCasesForHearing.class));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantsOfCaseRemovedFromGroupCases() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        final UUID under18DefendantId = randomUUID();
        final ListedCase removedCase = domainListedCase(randomUUID(),
                domainDefendant(under18DefendantId, hearingStartDate.minusYears(16).toString()),
                domainDefendant(randomUUID(), hearingStartDate.minusYears(40).toString()));

        final List<Object> resultEvents = hearing.removeCaseFromGroupCases(hearingId, randomUUID(), removedCase, null, null)
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(2));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CaseRemovedFromGroupCases.class));
        assertThat(resultEvents.get(1), CoreMatchers.instanceOf(CourtListRestricted.class));
        final CourtListRestricted courtListRestricted = (CourtListRestricted) resultEvents.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
        assertThat(courtListRestricted.getCaseIds(), is(nullValue()));
    }

    @Test
    void shouldOnlyRestrictDefendantsOfCaseRemovedFromGroupCasesNotOtherUnder18DefendantsInHearing() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithDefendant(hearingStartDate, randomUUID(), randomUUID(), hearingStartDate.minusYears(16).toString());
        final ListedCase adultRemovedCase = domainListedCase(randomUUID(),
                domainDefendant(randomUUID(), hearingStartDate.minusYears(40).toString()));

        final List<Object> resultEvents = hearing.removeCaseFromGroupCases(hearingId, randomUUID(), adultRemovedCase, null, null)
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(1));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CaseRemovedFromGroupCases.class));
    }

    @Test
    void shouldNotEmitCourtListRestrictedForCaseRemovedFromGroupCasesWhenHearingCannotBeAllocated() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        // no court room, so the hearing can't be allocated yet - the allocation path restricts the defendant later
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .build())
                .build());
        final ListedCase removedCase = domainListedCase(randomUUID(),
                domainDefendant(randomUUID(), hearingStartDate.minusYears(16).toString()));

        final List<Object> resultEvents = hearing.removeCaseFromGroupCases(hearingId, randomUUID(), removedCase, null, null)
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(1));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CaseRemovedFromGroupCases.class));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantWhenCasesAddedForUnallocatedWeekCommencingHearing() {
        final LocalDate weekCommencingStartDate = LocalDate.now().plusDays(30);
        givenUnallocatedWeekCommencingHearing(weekCommencingStartDate);
        final UUID under18DefendantId = randomUUID();

        final List<Object> resultEvents = hearing.addCasesForHearing(
                        singletonList(prosecutionCaseWithDefendant(under18DefendantId, weekCommencingStartDate.minusYears(16).toString())), null)
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(2));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(AddedCasesForHearing.class));
        assertThat(resultEvents.get(1), CoreMatchers.instanceOf(CourtListRestricted.class));
        final CourtListRestricted courtListRestricted = (CourtListRestricted) resultEvents.get(1);
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantsOfCaseRemovedFromGroupCasesForUnallocatedWeekCommencingHearing() {
        final LocalDate weekCommencingStartDate = LocalDate.now().plusDays(30);
        givenUnallocatedWeekCommencingHearing(weekCommencingStartDate);
        final UUID under18DefendantId = randomUUID();
        final ListedCase removedCase = domainListedCase(randomUUID(),
                domainDefendant(under18DefendantId, weekCommencingStartDate.minusYears(16).toString()));

        final List<Object> resultEvents = hearing.removeCaseFromGroupCases(hearingId, randomUUID(), removedCase, null, null)
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(2));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CaseRemovedFromGroupCases.class));
        assertThat(resultEvents.get(1), CoreMatchers.instanceOf(CourtListRestricted.class));
        final CourtListRestricted courtListRestricted = (CourtListRestricted) resultEvents.get(1);
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
    }

    @Test
    void shouldNotEmitAnyEventForCaseRemovedFromGroupCasesWhenHearingIsMarkedAsDuplicate() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        hearing.apply(HearingMarkedAsDuplicate.hearingMarkedAsDuplicate().withHearingId(hearingId).build());
        final ListedCase removedCase = domainListedCase(randomUUID(),
                domainDefendant(randomUUID(), hearingStartDate.minusYears(16).toString()));

        final List<Object> resultEvents = hearing.removeCaseFromGroupCases(hearingId, randomUUID(), removedCase, null, null)
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(0));
    }

    @Test
    void shouldNotEmitAnyEventForCaseRemovedFromGroupCasesWhenHearingIsDeleted() {
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        hearing.apply(HearingDeleted.hearingDeleted().withHearingIdToBeDeleted(hearingId).build());
        final ListedCase removedCase = domainListedCase(randomUUID(),
                domainDefendant(randomUUID(), hearingStartDate.minusYears(16).toString()));

        final List<Object> resultEvents = hearing.removeCaseFromGroupCases(hearingId, randomUUID(), removedCase, null, null)
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(0));
    }

    @Test
    void shouldNotEmitCourtListRestrictedForCaseRemovedFromGroupCasesWhenHearingIsInThePast() {
        final LocalDate hearingStartDate = LocalDate.now().minusDays(10);
        givenAllocatedHearingWithAdultDefendant(hearingStartDate);
        final ListedCase removedCase = domainListedCase(randomUUID(),
                domainDefendant(randomUUID(), hearingStartDate.minusYears(16).toString()));

        final List<Object> resultEvents = hearing.removeCaseFromGroupCases(hearingId, randomUUID(), removedCase, null, null)
                .collect(Collectors.toList());

        assertThat(resultEvents, hasSize(1));
        assertThat(resultEvents.get(0), CoreMatchers.instanceOf(CaseRemovedFromGroupCases.class));
    }

    // No court room, court schedule or fixed start date, so the hearing can't be allocated yet
    private void givenUnallocatedWeekCommencingHearing(final LocalDate weekCommencingStartDate) {
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withWeekCommencingStartDate(weekCommencingStartDate)
                        .withListedCases(new ArrayList<>())
                        .build())
                .build());
    }

    private ProsecutionCase prosecutionCaseWithDefendant(final UUID defendantId, final String dateOfBirth) {
        return ProsecutionCase.prosecutionCase()
                .withId(randomUUID())
                .withDefendants(singletonList(uk.gov.justice.core.courts.Defendant.defendant()
                        .withId(defendantId)
                        .withMasterDefendantId(randomUUID())
                        .withPersonDefendant(uk.gov.justice.core.courts.PersonDefendant.personDefendant()
                                .withPersonDetails(uk.gov.justice.core.courts.Person.person()
                                        .withDateOfBirth(dateOfBirth)
                                        .build())
                                .build())
                        .withOffences(singletonList(uk.gov.justice.core.courts.Offence.offence().withId(randomUUID()).build()))
                        .build()))
                .withProsecutionCaseIdentifier(prosecutionCaseIdentifier()
                        .withProsecutionAuthorityCode(STRING.next())
                        .withProsecutionAuthorityId(randomUUID())
                        .withProsecutionAuthorityReference(STRING.next())
                        .build())
                .build();
    }

    private ListedCase domainListedCase(final UUID caseId, final uk.gov.moj.cpp.listing.domain.Defendant... defendants) {
        return ListedCase.listedCase()
                .withId(caseId)
                .withCaseIdentifier(uk.gov.moj.cpp.listing.domain.CaseIdentifier.caseIdentifier()
                        .withAuthorityCode(STRING.next())
                        .withAuthorityId(randomUUID())
                        .withCaseReference(STRING.next())
                        .build())
                .withDefendants(Arrays.asList(defendants))
                .withIsCivil(Optional.empty())
                .withGroupId(Optional.of(randomUUID()))
                .withIsGroupMember(Optional.of(false))
                .withIsGroupMaster(Optional.of(false))
                .build();
    }

    private uk.gov.moj.cpp.listing.domain.Defendant domainDefendant(final UUID defendantId, final String dateOfBirth) {
        return uk.gov.moj.cpp.listing.domain.Defendant.defendant()
                .withId(defendantId)
                .withDateOfBirth(Optional.of(dateOfBirth))
                .withOffences(emptyList())
                .build();
    }

    private void givenAllocatedHearingWithDefendant(final LocalDate hearingStartDate, final UUID caseId,
                                                    final UUID defendantId, final String dateOfBirth) {
        final UUID offenceId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(new ArrayList<>(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(new ArrayList<>(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withMasterDefendantId(randomUUID())
                                        .withDateOfBirth(dateOfBirth)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(new ArrayList<>(Arrays.asList(Offence.offence().withId(offenceId).build())))
                                        .build())))
                                .build())))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListing.hearingAllocatedForListing()
                .withHearingId(hearingId)
                .withProsecutionCaseDefendantsOffenceIds(Arrays.asList(ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendantId)
                                .withOffenceIds(Arrays.asList(offenceId))
                                .build()))
                        .build()))
                .build());
    }

    private void givenAllocatedHearingWithAdultDefendant(final LocalDate hearingStartDate) {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(new ArrayList<>(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(new ArrayList<>(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withMasterDefendantId(randomUUID())
                                        .withDateOfBirth(hearingStartDate.minusYears(40).toString())
                                        .withRestrictFromCourtList(false)
                                        .withOffences(new ArrayList<>(Arrays.asList(Offence.offence().withId(offenceId).build())))
                                        .build())))
                                .build())))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListing.hearingAllocatedForListing()
                .withHearingId(hearingId)
                .withProsecutionCaseDefendantsOffenceIds(Arrays.asList(ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendantId)
                                .withOffenceIds(Arrays.asList(offenceId))
                                .build()))
                        .build()))
                .build());
    }

    private CourtApplication courtApplicationWith(final uk.gov.moj.cpp.listing.domain.CourtApplicationParty applicant,
                                                  final uk.gov.moj.cpp.listing.domain.CourtApplicationParty subject,
                                                  final List<uk.gov.moj.cpp.listing.domain.CourtApplicationParty> respondents) {
        return CourtApplication.courtApplication()
                .withId(randomUUID())
                .withApplicationType(STRING.next())
                .withApplicant(applicant)
                .withSubject(subject)
                .withRespondents(respondents)
                .build();
    }

    private uk.gov.moj.cpp.listing.domain.CourtApplicationParty applicationParty(final UUID id, final UUID masterDefendantId, final String dateOfBirth) {
        return uk.gov.moj.cpp.listing.domain.CourtApplicationParty.courtApplicationParty()
                .withId(id)
                .withLastName(STRING.next())
                .withIsRespondent(false)
                .withCourtApplicationPartyType(uk.gov.moj.cpp.listing.domain.CourtApplicationPartyType.PERSON)
                .withMasterDefendantId(masterDefendantId)
                .withDateOfBirth(dateOfBirth)
                .build();
    }

    private uk.gov.justice.listing.events.Hearing prepareHearing(final UUID hearingId, final Boolean allocated,  final Map<UUID,List<Map<UUID, List<Map<UUID, Optional<UUID>>>>>> cases){
        return uk.gov.justice.listing.events.Hearing.hearing()
                .withId(hearingId)
                .withType(uk.gov.justice.listing.events.Type.type().build())
                .withHearingLanguage(HearingLanguage.ENGLISH)
                .withJurisdictionType(CROWN)
                .withHearingDays(emptyList())
                .withCourtRoomId(randomUUID())
                .withEndDate(now().plusDays(1))
                .withStartDate(now())
                .withEstimatedMinutes(30)
                .withEstimatedDuration("30 minutes")
                .withAllocated(allocated)
                .withListedCases(cases.entrySet().stream().map(pcase -> uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(pcase.getKey())
                        .withDefendants(pcase.getValue().stream().flatMap(v -> v.entrySet().stream())
                                .map(defendant -> Defendant.defendant()
                                .withId(defendant.getKey())
                                .withOffences(defendant.getValue().stream().flatMap(v -> v.entrySet().stream())
                                        .map(offence -> Offence.offence()
                                                .withId(offence.getKey())
                                                .withSeedingHearing(offence.getValue().isEmpty() ? null : SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                        .withSeedingHearingId(offence.getValue().get())
                                                        .build())
                                                .build())
                                        .collect(Collectors.toList()))
                                        .build()).collect(Collectors.toList()))
                        .build())
                        .collect(Collectors.toList()))
                .build();
    }

    @Test
    void shouldChangeJudiciaryStatusForHearingsStatus(){
        final List<Object> eventStreams = hearing.judiciaryChangedForHearingsStatus().toList();
        assertThat(eventStreams, hasSize(1));
        assertThat(((JudiciaryChangedForHearingsStatus)eventStreams.get(0)).getStatus(), is("Success"));
    }

    @Test
    public void shouldSetFieldWhenOffenceAddedToCase(){
        final UUID case1Id = randomUUID();
        final UUID case1Defendant1Id = randomUUID();
        final UUID case1Defendant1Offence1Id = randomUUID();
        final UUID case1Defendant1Offence2Id = randomUUID();
        final SeedingHearing seedingHearing = SeedingHearing.seedingHearing()
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withSeedingHearingId(randomUUID())
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(case1Id)
                                .withCaseIdentifier(CaseIdentifier.caseIdentifier()
                                        .withCaseReference("caseReference1")
                                        .build())
                                .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                        .withId(case1Defendant1Id)
                                        .withOffences(new ArrayList<>(asList(Offence.offence()
                                                .withId(case1Defendant1Offence1Id)
                                                .withSeedingHearing(seedingHearing)
                                                .build())))
                                        .build())))
                                .build()))
                        .build()).build());


        hearing.addOffences(case1Id, case1Defendant1Id, asList(uk.gov.moj.cpp.listing.domain.Offence.offence()
                .withId(case1Defendant1Offence2Id)
                .withStatementOfOffence(uk.gov.moj.cpp.listing.domain.StatementOfOffence.statementOfOffence().build())
                .build()));

        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().stream()
                .filter( o-> o.getId().equals(case1Id))
                .map(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds::getDefendants)
                .flatMap(Collection::stream).filter(def -> def.getId().equals(case1Defendant1Id))
                .map(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds::getOffences)
                .flatMap(Collection::stream)
                .filter(off -> Objects.nonNull(off.getIsNewOffence()))
                .anyMatch(uk.gov.moj.cpp.listing.domain.OffenceIds::getIsNewOffence), is(true));
    }

    @Test
    public void shouldNotRemoveAllocatedNextHearingWhenSeedingHearingAmendedAndNextHearingWasExtendedWithAnotherCase() {
        final UUID seedingHearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence3Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId))))))))
                .build());

        hearing.addCasesToHearing(asList(ProsecutionCase.prosecutionCase()
                .withId(case2Id)
                .withDefendants(asList(uk.gov.justice.core.courts.Defendant.defendant()
                        .withId(defendant2Id)
                        .withOffences(asList(uk.gov.justice.core.courts.Offence.offence().withId(offence3Id)
                                .build()))
                        .build()))
                .withProsecutionCaseIdentifier(prosecutionCaseIdentifier()
                        .withProsecutionAuthorityCode(STRING.next())
                        .withProsecutionAuthorityId(randomUUID())
                        .withProsecutionAuthorityReference(STRING.next())
                        .build())
                .build()
        ), null, empty());

        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final OffencesRemovedFromHearing offencesRemovedFromHearing = (OffencesRemovedFromHearing) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getCaseIdsSeededByOnlySeedingHearingId(), is(asList(case1Id)));
        assertThat(offencesRemovedFromHearing.getSeededOffences().size(), is(1));
        assertThat(offencesRemovedFromHearing.getSeededOffences(), hasItems(offence1Id));
        assertThat(offencesRemovedFromHearing.getUnallocated(), is(false));
    }

    @Test
    public void shouldNotRemoveAllocatedNextHearingWhenSeedingHearingAmendedAndNextHearingWasExtendedWithTheSameCase() {
        final UUID seedingHearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID offence3Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId)), Map.of(offence2Id, Optional.empty())))))))
                .build());

        hearing.addCasesToHearing(asList(ProsecutionCase.prosecutionCase()
                .withId(case1Id)
                .withDefendants(asList(uk.gov.justice.core.courts.Defendant.defendant()
                        .withId(defendant2Id)
                        .withOffences(asList(uk.gov.justice.core.courts.Offence.offence().withId(offence3Id)
                                .build()))
                        .build()))
                .withProsecutionCaseIdentifier(prosecutionCaseIdentifier()
                        .withProsecutionAuthorityCode(STRING.next())
                        .withProsecutionAuthorityId(randomUUID())
                        .withProsecutionAuthorityReference(STRING.next())
                        .build())
                .build()
        ), null, empty());

        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final OffencesRemovedFromHearing offencesRemovedFromHearing = (OffencesRemovedFromHearing) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getCaseIdsSeededByOnlySeedingHearingId().isEmpty(), is(true));
        assertThat(offencesRemovedFromHearing.getSeededOffences().size(), is(1));
        assertThat(offencesRemovedFromHearing.getSeededOffences(), hasItems(offence1Id));
        assertThat(offencesRemovedFromHearing.getUnallocated(), is(false));
    }

    @Test
    public void shouldRemoveOnlySeedingOffencesWhenHearingExtendedAndResultedByMultipleHearing() {
        final UUID seedingHearingId = randomUUID();
        final UUID seedingHearingId2 = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID case3Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID defendant3Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence3Id = randomUUID();
        final UUID offence5Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId))))),
                                case2Id, asList(Map.of(defendant2Id, asList(Map.of(offence3Id, Optional.of(seedingHearingId2))))))))
                .build());

        hearing.addCasesToHearing(asList(ProsecutionCase.prosecutionCase()
                .withId(case3Id)
                .withDefendants(asList(uk.gov.justice.core.courts.Defendant.defendant()
                        .withId(defendant3Id)
                        .withOffences(asList(uk.gov.justice.core.courts.Offence.offence().withId(offence5Id)
                                .build()))
                        .build()))
                .withProsecutionCaseIdentifier(prosecutionCaseIdentifier()
                        .withProsecutionAuthorityCode(STRING.next())
                        .withProsecutionAuthorityId(randomUUID())
                        .withProsecutionAuthorityReference(STRING.next())
                        .build())
                .build()
        ), null, empty());

        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final OffencesRemovedFromHearing offencesRemovedFromHearing = (OffencesRemovedFromHearing) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getCaseIdsSeededByOnlySeedingHearingId(), is(asList(case1Id)));
        assertThat(offencesRemovedFromHearing.getSeededOffences().size(), is(1));
        assertThat(offencesRemovedFromHearing.getSeededOffences(), hasItems(offence1Id));
        assertThat(offencesRemovedFromHearing.getUnallocated(), is(false));

        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().size(), is(2));
        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().stream().map(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds::getId).toList(), hasItem(case2Id));
        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().stream().map(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds::getId).toList(), hasItem(case3Id));

    }

    @Test
    public void shouldRemoveOnlySeedingOffencesWhenHearingExtendedWithTheSameCaseAndResultedByMultipleHearing() {
        final UUID seedingHearingId = randomUUID();
        final UUID seedingHearingId2 = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID offence3Id = randomUUID();
        final UUID offence4Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId)), Map.of(offence2Id, Optional.empty())))),
                                case2Id, asList(Map.of(defendant2Id, asList(Map.of(offence3Id, Optional.of(seedingHearingId2)), Map.of(offence4Id, Optional.empty())))))))
                .build());

        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final OffencesRemovedFromHearing offencesRemovedFromHearing = (OffencesRemovedFromHearing) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getCaseIdsSeededByOnlySeedingHearingId().isEmpty(), is(true));
        assertThat(offencesRemovedFromHearing.getSeededOffences().size(), is(1));
        assertThat(offencesRemovedFromHearing.getSeededOffences(), hasItems(offence1Id));
        assertThat(offencesRemovedFromHearing.getUnallocated(), is(false));
    }

    @Test
    public void shouldDeleteNextHearingWhenNextHearingHasSeedingHearingsAndNewOffenceAdded(){
        final UUID seedingHearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId))))))))
                .build());

        hearing.apply(OffenceAdded.offenceAdded().withHearingId(hearingId)
                .withCaseId(case1Id).withDefendantId(defendant1Id).withOffence(Offence.offence()
                        .withId(offence2Id)
                        .build()).build());


        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final AllocatedHearingDeleted offencesRemovedFromHearing = (AllocatedHearingDeleted) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getCaseIds().size(), is(1));
        assertThat(offencesRemovedFromHearing.getCaseIds(), hasItems(case1Id));
    }

    @Test
    public void shouldDeleteOffencesWhenNextHearingHasMultipleSeedingHearingsOneCaseAndNewOffenceAdded(){
        final UUID seedingHearingId = randomUUID();
        final UUID seedingHearingId2 = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID offenceNewId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId)), Map.of(offence2Id, Optional.of(seedingHearingId2))))))))
                .build());

        hearing.apply(OffenceAdded.offenceAdded().withHearingId(hearingId)
                .withCaseId(case1Id).withDefendantId(defendant1Id).withOffence(Offence.offence()
                        .withId(offenceNewId)
                        .build()).build());


        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final OffencesRemovedFromHearing offencesRemovedFromHearing = (OffencesRemovedFromHearing) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getSeededOffences().size(), is(1));
        assertThat(offencesRemovedFromHearing.getSeededOffences(), hasItems(offence1Id));
        assertThat(offencesRemovedFromHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().get(0).getDefendants().size(), is(1));
        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().get(0).getDefendants().get(0).getOffences().size(), is(2));
        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().get(0).getDefendants().get(0).getOffences().stream().map(uk.gov.moj.cpp.listing.domain.OffenceIds::getId).toList(), hasItems(offence2Id, offence2Id ));
    }

    @Test
    public void shouldDeleteOffencesWhenNextHearingHasMultipleSeedingHearingsOneCaseMultipleDefendantsAndNewOffenceAdded(){
        final UUID seedingHearingId = randomUUID();
        final UUID seedingHearingId2 = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID offence3Id = randomUUID();
        final UUID offence4Id = randomUUID();
        final UUID offenceNewId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId)), Map.of(offence2Id, Optional.of(seedingHearingId2))),
                                defendant2Id, asList(Map.of(offence3Id, Optional.of(seedingHearingId)), Map.of(offence4Id, Optional.of(seedingHearingId2))))))))
                .build());

        hearing.apply(OffenceAdded.offenceAdded().withHearingId(hearingId)
                .withCaseId(case1Id).withDefendantId(defendant1Id).withOffence(Offence.offence()
                        .withId(offenceNewId)
                        .build()).build());


        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final OffencesRemovedFromHearing offencesRemovedFromHearing = (OffencesRemovedFromHearing) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getSeededOffences().size(), is(2));
        assertThat(offencesRemovedFromHearing.getSeededOffences(), hasItems(offence1Id));
        assertThat(offencesRemovedFromHearing.getSeededOffences(), hasItems(offence3Id));
        assertThat(offencesRemovedFromHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().get(0).getDefendants().size(), is(2));
        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().get(0).getDefendants().stream().filter(def -> def.getId().equals(defendant1Id)).findFirst().orElseThrow().getOffences().size(), is(2));
        assertThat(hearing.getProsecutionCaseDefendantOffenceIds().get(0).getDefendants().stream().filter(def -> def.getId().equals(defendant2Id)).findFirst().orElseThrow().getOffences().size(), is(1));
    }

    @Test
    public void shouldDeleteNextHearingWhenNextHearingHasSeedingHearingsMultipleCasesAndNewOffenceAdded(){
        final UUID seedingHearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID offence3Id = randomUUID();
        final UUID offence4Id = randomUUID();
        final UUID offenceNewId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId)), Map.of(offence2Id, Optional.of(seedingHearingId))))),
                                case2Id, asList(Map.of(defendant2Id, asList(Map.of(offence3Id, Optional.of(seedingHearingId)), Map.of(offence4Id, Optional.of(seedingHearingId))))))))
                .build());

        hearing.apply(OffenceAdded.offenceAdded().withHearingId(hearingId)
                .withCaseId(case1Id).withDefendantId(defendant1Id).withOffence(Offence.offence()
                        .withId(offenceNewId)
                        .build()).build());


        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final AllocatedHearingDeleted offencesRemovedFromHearing = (AllocatedHearingDeleted) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getCaseIds().size(), is(2));
        assertThat(offencesRemovedFromHearing.getCaseIds(), hasItems(case1Id, case2Id));
    }

    @Test
    public void shouldRemoveSeedingOffencesANdNewOffenceWhenNextHearingHasMultipleSeedingHearingsCaseAndNewOffenceAdded(){
        final UUID seedingHearingId = randomUUID();
        final UUID seedingHearingId2 = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID offenceNewId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId)), Map.of(offence2Id, Optional.of(seedingHearingId))))),
                                case2Id, asList(Map.of(defendant2Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId2)), Map.of(offence2Id, Optional.of(seedingHearingId2))))))))
                .build());

        hearing.apply(OffenceAdded.offenceAdded().withHearingId(hearingId)
                .withCaseId(case1Id).withDefendantId(defendant1Id).withOffence(Offence.offence()
                        .withId(offenceNewId)
                        .build()).build());

        hearing.apply(OffenceAdded.offenceAdded().withHearingId(hearingId)
                .withCaseId(case2Id).withDefendantId(defendant2Id).withOffence(Offence.offence()
                        .withId(randomUUID())
                        .build()).build());


        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final OffencesRemovedFromHearing offencesRemovedFromHearing = (OffencesRemovedFromHearing) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getCaseIdsSeededByOnlySeedingHearingId(), hasItems(case1Id));
        assertThat(offencesRemovedFromHearing.getSeededOffences().size(), is(3));
        assertThat(offencesRemovedFromHearing.getSeededOffences(), hasItems(offence1Id, offence1Id, offenceNewId));
        assertThat(offencesRemovedFromHearing.getUnallocated(), is(false));
    }

    @Test
    public void shouldRemoveSeedingOffencesAndNewOffenceWhenNextHearingHasSeedingHearingAndExtendedByHearingAndNewOffenceAdded(){
        final UUID seedingHearingId = randomUUID();
        final UUID seedingHearingId2 = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID offenceNewId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true,
                        Map.of( case1Id, asList(Map.of(defendant1Id, asList(Map.of(offence1Id, Optional.of(seedingHearingId)), Map.of(offence2Id, Optional.of(seedingHearingId))))),
                                case2Id, asList(Map.of(defendant2Id, asList(Map.of(offence1Id, Optional.empty()), Map.of(offence2Id, Optional.empty())))))))
                .build());

        hearing.apply(OffenceAdded.offenceAdded().withHearingId(hearingId)
                .withCaseId(case1Id).withDefendantId(defendant1Id).withOffence(Offence.offence()
                        .withId(offenceNewId)
                        .build()).build());

        hearing.apply(OffenceAdded.offenceAdded().withHearingId(hearingId)
                .withCaseId(case2Id).withDefendantId(defendant2Id).withOffence(Offence.offence()
                        .withId(randomUUID())
                        .build()).build());


        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        assertThat(deleteHearingEventsList.size(), is(2));

        final OffencesRemovedFromHearing offencesRemovedFromHearing = (OffencesRemovedFromHearing) deleteHearingEventsList.get(0);

        assertThat(offencesRemovedFromHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(offencesRemovedFromHearing.getHearingId(), is(hearingId));
        assertThat(offencesRemovedFromHearing.getCaseIdsSeededByOnlySeedingHearingId(), hasItems(case1Id));
        assertThat(offencesRemovedFromHearing.getSeededOffences().size(), is(3));
        assertThat(offencesRemovedFromHearing.getSeededOffences(), hasItems(offence1Id, offence2Id, offenceNewId));
        assertThat(offencesRemovedFromHearing.getUnallocated(), is(false));
    }

    // Unit tests for magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected method

    @Test
    void shouldReturnFalse_WhenCurrentHearingEventStateIsNull() {
        final UUID ejectedItemId = randomUUID();

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(false));
    }

    @Test
    void shouldReturnTrue_WhenJurisdictionTypeIsCrownAndOtherConditionsMatch() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(CROWN)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(true));
    }

    @Test
    void shouldReturnFalse_WhenStartDateIsInThePast() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().minusDays(1)) // Past date
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(false));
    }

    @Test
    void shouldReturnFalse_WhenStartDateIsNull() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(null) // Null start date should be allowed
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(false));
    }

    @Test
    void shouldReturnTrue_WhenHearingIsNotAllocatedButOtherConditionsMet() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(false)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(true));
    }

    @Test
    void shouldReturnTrue_WhenNoCasesAndNoApplications() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(null) // No cases
                        .withCourtApplications(null) // No applications
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(true));
    }

    @Test
    void shouldReturnTrue_WhenAllCasesAreEjected() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(emptyList())
                                        .withIsEjected(true) // Ejected
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(emptyList())
                                        .withIsEjected(true) // Ejected
                                        .build()
                        )))
                        .withCourtApplications(null)
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(true));
    }

    @Test
    void shouldReturnFalse_WhenSomeCasesAreNotEjected() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(emptyList())
                                        .withIsEjected(true) // Ejected
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(emptyList())
                                        .withIsEjected(false) // Not ejected
                                        .build()
                        )))
                        .withCourtApplications(null)
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(false));
    }

    @Test
    void shouldReturnTrue_WhenAllApplicationsAreEjected() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID application1Id = randomUUID();
        final UUID application2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(null)
                        .withCourtApplications(new ArrayList<>(asList(
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application1Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(true) // Ejected
                                        .build(),
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application2Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(true) // Ejected
                                        .build()
                        )))
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(true));
    }

    @Test
    void shouldReturnTrue_WhenAllApplicationsAreEjectedAndStartDateIsToday() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID application1Id = randomUUID();
        final UUID application2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now())
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(null)
                        .withCourtApplications(new ArrayList<>(asList(
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application1Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(true) // Ejected
                                        .build(),
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application2Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(true) // Ejected
                                        .build()
                        )))
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(true));
    }

    @Test
    void shouldReturnFalse_WhenHearingResulted() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID application1Id = randomUUID();
        final UUID application2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now())
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(null)
                        .withCourtApplications(new ArrayList<>(asList(
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application1Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(true) // Ejected
                                        .build(),
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application2Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(true) // Ejected
                                        .build()
                        )))
                        .build())
                .build()
        );

        hearing.apply(HearingResultStatusUpdated.
                hearingResultStatusUpdated().
                withHearingId(hearingId).build());


        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(false));
    }

    @Test
    void shouldReturnFalse_WhenSomeApplicationsAreNotEjected() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID application1Id = randomUUID();
        final UUID application2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(null)
                        .withCourtApplications(new ArrayList<>(asList(
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application1Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(true) // Ejected
                                        .build(),
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application2Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(false) // Not ejected
                                        .build()
                        )))
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(false));
    }

    @Test
    void shouldReturnTrue_WhenEjectedItemIsExcludedFromCaseCheck() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = ejectedItemId; // This is the ejected item

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(emptyList())
                                        .withIsEjected(true) // Ejected
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(emptyList())
                                        .withIsEjected(false) // Not ejected, but this is the ejected item so should be excluded
                                        .build()
                        )))
                        .withCourtApplications(null)
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(true));
    }

    @Test
    void shouldReturnTrue_WhenEjectedItemIsExcludedFromApplicationCheck() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID application1Id = randomUUID();
        final UUID application2Id = ejectedItemId; // This is the ejected item

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(null)
                        .withCourtApplications(new ArrayList<>(asList(
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application1Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(true) // Ejected
                                        .build(),
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application2Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(false) // Not ejected, but this is the ejected item so should be excluded
                                        .build()
                        )))
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(true));
    }

    @Test
    void shouldReturnTrue_WhenLinkedApplicationIsExcludedFromCheck() {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID application1Id = randomUUID();
        final UUID application2Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(null)
                        .withCourtApplications(new ArrayList<>(asList(
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application1Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(true) // Ejected
                                        .build(),
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application2Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(false) // Not ejected, but linked to ejected case so should be excluded
                                        .withLinkedCaseIds(asList(ejectedItemId)) // Linked to the ejected item
                                        .build()
                        )))
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, is(true));
    }

    @Test
    void shouldReturnTrue_WhenAllConditionsAreMet() {
        validateMagistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(true, true, true);
    }

    @Test
    void shouldReturnFalse_WhenCasesAreEjectedButApplicationsAreNot() {
        validateMagistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(true, false, false);
    }

    @Test
    void shouldReturnFalse_WhenApplicationsAreEjectedButCasesAreNot() {
        validateMagistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(false, true, false);
    }

    private void validateMagistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(final boolean isCaseEjected, final boolean isApplicationEjected, final boolean expectedResult) {
        final UUID ejectedItemId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID application1Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(randomUUID())
                        .withAllocated(true)
                        .withStartDate(LocalDate.now().plusDays(1))
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(emptyList())
                                        .withIsEjected(isCaseEjected) // Ejected
                                        .build()
                        )))
                        .withCourtApplications(new ArrayList<>(asList(
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(application1Id)
                                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                                        .withIsEjected(isApplicationEjected) // Ejected
                                        .build()
                        )))
                        .build())
                .build()
        );

        boolean result = hearing.magistrateHearingIsInTheFutureAndAllCaseAndApplicationAreEjected(ejectedItemId);

        assertThat(result, CoreMatchers.is(expectedResult));
    }

    @Test
    void shouldRemoveCourtRoomRaiseThreeEvent_WhenAllConditionMeet() {
        final UUID courtRoomIdAssigned = randomUUID();
        final LocalDate futureStartDate = now().plusDays(5);

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withCourtRoomId(courtRoomIdAssigned)
                        .withStartDate(futureStartDate)
                        .withHearingDays(emptyList())
                        .withListedCases(emptyList())
                        .build())
                .build());

        final Stream<Object> result = hearing.removeCourtRoom(hearingId);
        final List<Object> eventsList = result.collect(Collectors.toList());

        assertThat(eventsList.size(), is(3));

        final HearingUnallocatedCourtroomRemoved eventHearingUnallocatedCourtroomRemoved = (HearingUnallocatedCourtroomRemoved) eventsList.get(0);
        final CourtRoomRemovedFromHearing eventCourtRoomRemovedFromHearing = (CourtRoomRemovedFromHearing) eventsList.get(1);
        final SequencesResetOnHearingDays eventSequencesResetOnHearingDays = (SequencesResetOnHearingDays) eventsList.get(2);

        assertThat(eventHearingUnallocatedCourtroomRemoved.getHearingId(), is(hearingId));
        assertThat(eventSequencesResetOnHearingDays.getHearingId(), is(hearingId));
        assertThat(eventCourtRoomRemovedFromHearing.getHearingId(), is(hearingId));
    }

    @Test
    void shouldNotRaiseHearingUnallocatedCourtroomRemoved_WhenHearingIsDuplicate() {
        final UUID courtRoomIdAssigned = randomUUID();
        final LocalDate futureStartDate = now().plusDays(5);

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withCourtRoomId(courtRoomIdAssigned)
                        .withStartDate(futureStartDate)
                        .withHearingDays(emptyList())
                        .withListedCases(emptyList())
                        .build())
                .build());

        hearing.apply(HearingMarkedAsDuplicate.hearingMarkedAsDuplicate().withHearingId(hearingId).build());

        final Stream<Object> result = hearing.removeCourtRoom(hearingId);
        final List<Object> eventsList = result.collect(Collectors.toList());

        assertThat(eventsList.size(), is(0));
    }

    @Test
    void shouldNotRaiseHearingUnallocatedCourtroomRemoved_WhenHearingIsDeleted() {
        final UUID courtRoomIdAssigned = randomUUID();
        final LocalDate futureStartDate = now().plusDays(5);

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withCourtRoomId(courtRoomIdAssigned)
                        .withStartDate(futureStartDate)
                        .withHearingDays(emptyList())
                        .withListedCases(emptyList())
                        .build())
                .build());

        hearing.apply(HearingDeleted.hearingDeleted().withHearingIdToBeDeleted(hearingId).build());

        final Stream<Object> result = hearing.removeCourtRoom(hearingId);
        final List<Object> eventsList = result.collect(Collectors.toList());

        assertThat(eventsList.size(), is(0));
    }

    @Test
    void shouldNotRaiseHearingUnallocatedCourtroomRemoved_WhenNoCourtRoomAssigned() {
        final LocalDate futureStartDate = now().plusDays(5);

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withStartDate(futureStartDate)
                        .withHearingDays(emptyList())
                        .withListedCases(emptyList())
                        .build())
                .build());

        final Stream<Object> result = hearing.removeCourtRoom(hearingId);
        final List<Object> eventsList = result.collect(Collectors.toList());

        assertThat(eventsList.size(), is(0));
    }

    @Test
    void shouldRemoveCourtRoomRaiseTwoEvent_WhenJurisdictionTypeIsNotCrown() {
        final UUID courtRoomIdAssigned = randomUUID();
        final LocalDate futureStartDate = now().plusDays(5);

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withCourtRoomId(courtRoomIdAssigned)
                        .withStartDate(futureStartDate)
                        .withHearingDays(emptyList())
                        .withListedCases(emptyList())
                        .build())
                .build());

        final Stream<Object> result = hearing.removeCourtRoom(hearingId);
        final List<Object> eventsList = result.collect(Collectors.toList());

        assertThat(eventsList.size(), is(2));
        final CourtRoomRemovedFromHearing eventCourtRoomRemovedFromHearing = (CourtRoomRemovedFromHearing) eventsList.get(0);
        final SequencesResetOnHearingDays eventSequencesResetOnHearingDays = (SequencesResetOnHearingDays) eventsList.get(1);
        assertThat(eventSequencesResetOnHearingDays.getHearingId(), is(hearingId));
        assertThat(eventCourtRoomRemovedFromHearing.getHearingId(), is(hearingId));
    }

    @Test
    void shouldRemoveCourtRoomRaiseTwoEvent_WhenHearingHasResulted() {
        final UUID courtRoomIdAssigned = randomUUID();
        final LocalDate futureStartDate = now().plusDays(5);

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withCourtRoomId(courtRoomIdAssigned)
                        .withStartDate(futureStartDate)
                        .withHearingDays(emptyList())
                        .withListedCases(emptyList())
                        .build())
                .build());

        hearing.apply(HearingResultStatusUpdated.hearingResultStatusUpdated().withHearingId(hearingId).build());

        final Stream<Object> result = hearing.removeCourtRoom(hearingId);
        final List<Object> eventsList = result.collect(Collectors.toList());

        assertThat(eventsList.size(), is(2));
        final CourtRoomRemovedFromHearing eventCourtRoomRemovedFromHearing = (CourtRoomRemovedFromHearing) eventsList.get(0);
        final SequencesResetOnHearingDays eventSequencesResetOnHearingDays = (SequencesResetOnHearingDays) eventsList.get(1);
        assertThat(eventSequencesResetOnHearingDays.getHearingId(), is(hearingId));
        assertThat(eventCourtRoomRemovedFromHearing.getHearingId(), is(hearingId));
    }

    @Test
    void shouldRemoveCourtRoomRaiseTwoEvent_WhenStartDateIsInThePast() {
        final UUID courtRoomIdAssigned = randomUUID();
        final LocalDate pastStartDate = now().minusDays(5);

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withCourtRoomId(courtRoomIdAssigned)
                        .withStartDate(pastStartDate)
                        .withHearingDays(emptyList())
                        .withListedCases(emptyList())
                        .build())
                .build());

        final Stream<Object> result = hearing.removeCourtRoom(hearingId);
        final List<Object> eventsList = result.collect(Collectors.toList());

        assertThat(eventsList.size(), is(2));
        final CourtRoomRemovedFromHearing eventCourtRoomRemovedFromHearing = (CourtRoomRemovedFromHearing) eventsList.get(0);
        final SequencesResetOnHearingDays eventSequencesResetOnHearingDays = (SequencesResetOnHearingDays) eventsList.get(1);
        assertThat(eventSequencesResetOnHearingDays.getHearingId(), is(hearingId));
        assertThat(eventCourtRoomRemovedFromHearing.getHearingId(), is(hearingId));

    }

    @Test
    void shouldRemoveCourtRoomRaiseThreeEvent_WhenStartDateIsToday() {
        final UUID courtRoomIdAssigned = randomUUID();
        final LocalDate todayStartDate = now();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withCourtRoomId(courtRoomIdAssigned)
                        .withStartDate(todayStartDate)
                        .withHearingDays(emptyList())
                        .withListedCases(emptyList())
                        .build())
                .build());

        final Stream<Object> result = hearing.removeCourtRoom(hearingId);
        final List<Object> eventsList = result.collect(Collectors.toList());

        assertThat(eventsList.size(), is(3));

        final HearingUnallocatedCourtroomRemoved eventHearingUnallocatedCourtroomRemoved = (HearingUnallocatedCourtroomRemoved) eventsList.get(0);
        final CourtRoomRemovedFromHearing eventCourtRoomRemovedFromHearing = (CourtRoomRemovedFromHearing) eventsList.get(1);
        final SequencesResetOnHearingDays eventSequencesResetOnHearingDays = (SequencesResetOnHearingDays) eventsList.get(2);

        assertThat(eventHearingUnallocatedCourtroomRemoved.getHearingId(), is(hearingId));
        assertThat(eventSequencesResetOnHearingDays.getHearingId(), is(hearingId));
        assertThat(eventCourtRoomRemovedFromHearing.getHearingId(), is(hearingId));
    }

    @Test
    void shouldAddCourtApplicationIdToConfirmedListWhenCourtApplicationAddedForHearing() {
        final UUID applicationId = randomUUID();
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        applyHearingListedWithMinimalCase(caseId, defendantId, offenceId);
        hearing.onCourtApplicationAddedForHearing(createCourtApplicationAddedForHearingEvent(applicationId));

        final HearingAllocatedForListingV2 allocatedEvent = getAllocatedHearingEvent();

        assertThat(allocatedEvent, is(notNullValue()));
        assertThat(allocatedEvent.getCourtApplicationIds(), is(notNullValue()));
        assertThat(allocatedEvent.getCourtApplicationIds(), hasSize(1));
        assertThat(allocatedEvent.getCourtApplicationIds(), hasItem(applicationId));
    }

    @Test
    void shouldNotAddCourtApplicationIdWhenApplicationIsNull() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        applyHearingListedWithMinimalCase(caseId, defendantId, offenceId);
        hearing.onCourtApplicationAddedForHearing(createCourtApplicationAddedForHearingEvent(null));

        final HearingAllocatedForListingV2 allocatedEvent = getAllocatedHearingEvent();

        assertThat(allocatedEvent, is(notNullValue()));
        assertThat(allocatedEvent.getCourtApplicationIds(), is(nullValue()));
    }

    @Test
    void shouldNotAddDuplicateCourtApplicationIdWhenAlreadyInConfirmedList() {
        final UUID applicationId = randomUUID();
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        applyHearingListedWithCourtApplicationsAndCase(asList(applicationId), caseId, defendantId, offenceId);
        hearing.onCourtApplicationAddedForHearing(createCourtApplicationAddedForHearingEvent(applicationId));

        final HearingAllocatedForListingV2 allocatedEvent = getAllocatedHearingEvent();

        assertThat(allocatedEvent, is(notNullValue()));
        assertThat(allocatedEvent.getCourtApplicationIds(), is(notNullValue()));
        assertThat(allocatedEvent.getCourtApplicationIds(), hasSize(1));
        assertThat(allocatedEvent.getCourtApplicationIds(), hasItem(applicationId));
    }

    @Test
    void shouldAddMultipleCourtApplicationIdsToConfirmedList() {
        final UUID applicationId1 = randomUUID();
        final UUID applicationId2 = randomUUID();
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        applyHearingListedWithMinimalCase(caseId, defendantId, offenceId);
        hearing.onCourtApplicationAddedForHearing(createCourtApplicationAddedForHearingEvent(applicationId1));
        hearing.onCourtApplicationAddedForHearing(createCourtApplicationAddedForHearingEvent(applicationId2));

        final HearingAllocatedForListingV2 allocatedEvent = getAllocatedHearingEvent();

        assertThat(allocatedEvent, is(notNullValue()));
        assertThat(allocatedEvent.getCourtApplicationIds(), is(notNullValue()));
        assertThat(allocatedEvent.getCourtApplicationIds(), hasSize(2));
        assertThat(allocatedEvent.getCourtApplicationIds(), hasItems(applicationId1, applicationId2));
    }

    @Test
    void shouldAddCourtApplicationToCurrentHearingEventStateWhenCourtApplicationsIsNull() {
        final UUID applicationId = randomUUID();
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        applyHearingListedWithMinimalCase(caseId, defendantId, offenceId);
        hearing.onCourtApplicationAddedForHearing(createCourtApplicationAddedForHearingEvent(applicationId));

        assertThat(hearing.getCurrentHearingEventState().getCourtApplications(), is(notNullValue()));
        assertThat(hearing.getCurrentHearingEventState().getCourtApplications(), hasSize(1));
        assertThat(hearing.getCurrentHearingEventState().getCourtApplications().get(0).getId(), is(applicationId));
    }

    @Test
    void shouldAddCourtApplicationToCurrentHearingEventStateWhenExistingApplicationsPresent() {
        final UUID existingApplicationId = randomUUID();
        final UUID newApplicationId = randomUUID();
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        applyHearingListedWithCourtApplicationsAndCase(asList(existingApplicationId), caseId, defendantId, offenceId);
        hearing.onCourtApplicationAddedForHearing(createCourtApplicationAddedForHearingEvent(newApplicationId));

        assertThat(hearing.getCurrentHearingEventState().getCourtApplications(), hasSize(2));
        assertThat(hearing.getCurrentHearingEventState().getCourtApplications().stream()
                .map(uk.gov.justice.listing.events.CourtApplication::getId)
                .collect(Collectors.toList()), hasItems(existingApplicationId, newApplicationId));
    }

    @Test
    void shouldNotDuplicateCourtApplicationInCurrentHearingEventStateWhenAlreadyPresent() {
        final UUID applicationId = randomUUID();
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        applyHearingListedWithCourtApplicationsAndCase(asList(applicationId), caseId, defendantId, offenceId);
        hearing.onCourtApplicationAddedForHearing(createCourtApplicationAddedForHearingEvent(applicationId));

        assertThat(hearing.getCurrentHearingEventState().getCourtApplications(), hasSize(1));
        assertThat(hearing.getCurrentHearingEventState().getCourtApplications().get(0).getId(), is(applicationId));
    }

    @Test
    void shouldNotUpdateCurrentHearingEventStateWhenCourtApplicationIsNull() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        applyHearingListedWithMinimalCase(caseId, defendantId, offenceId);
        hearing.onCourtApplicationAddedForHearing(createCourtApplicationAddedForHearingEvent(null));

        assertThat(hearing.getCurrentHearingEventState().getCourtApplications(), is(nullValue()));
    }

    private void applyBasicHearingListed() {
        hearing.apply(createBasicHearingListedEvent());
    }

    private void applyHearingListedWithMinimalCase(final UUID caseId, final UUID defendantId, final UUID offenceId) {
        hearing.apply(createHearingListedEventWithCase(caseId, defendantId, offenceId));
    }

    private void applyHearingListedWithCourtApplicationsAndCase(final List<UUID> applicationIds, final UUID caseId, final UUID defendantId, final UUID offenceId) {
        hearing.apply(createHearingListedEventWithCourtApplicationsAndCase(applicationIds, caseId, defendantId, offenceId));
    }

    private void applyHearingListedWithCourtApplications(final List<UUID> applicationIds) {
        hearing.apply(createHearingListedEventWithCourtApplications(applicationIds));
    }

    private HearingListed createBasicHearingListedEvent() {
        return HearingListed.hearingListed()
                .withHearing(createBasicHearingEvent())
                .build();
    }

    private HearingListed createHearingListedEventWithCase(final UUID caseId, final UUID defendantId, final UUID offenceId) {
        return HearingListed.hearingListed()
                .withHearing(createHearingEventWithCase(caseId, defendantId, offenceId))
                .build();
    }

    private HearingListed createHearingListedEventWithCourtApplicationsAndCase(final List<UUID> applicationIds, final UUID caseId, final UUID defendantId, final UUID offenceId) {
        return HearingListed.hearingListed()
                .withHearing(createHearingEventWithCourtApplicationsAndCase(applicationIds, caseId, defendantId, offenceId))
                .build();
    }

    private HearingListed createHearingListedEventWithCourtApplications(final List<UUID> applicationIds) {
        return HearingListed.hearingListed()
                .withHearing(createHearingEventWithCourtApplications(applicationIds))
                .build();
    }

    private uk.gov.justice.listing.events.Hearing createBasicHearingEvent() {
        return createHearingEventWithCourtApplications(emptyList());
    }

    private uk.gov.justice.listing.events.Hearing createHearingEventWithCase(final UUID caseId, final UUID defendantId, final UUID offenceId) {
        return uk.gov.justice.listing.events.Hearing.hearing()
                .withId(hearingId)
                .withType(uk.gov.justice.listing.events.Type.type().build())
                .withHearingLanguage(HearingLanguage.ENGLISH)
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                .withHearingDays(asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                .withCourtRoomId(randomUUID())
                .withStartDate(LocalDate.now().plusDays(1))
                .withEndDate(LocalDate.now().plusDays(2))
                .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(caseId)
                        .withDefendants(asList(Defendant.defendant()
                                .withId(defendantId)
                                .withOffences(asList(Offence.offence()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build())))
                .build();
    }

    private uk.gov.justice.listing.events.Hearing createHearingEventWithCourtApplicationsAndCase(final List<UUID> applicationIds, final UUID caseId, final UUID defendantId, final UUID offenceId) {
        final List<uk.gov.justice.listing.events.CourtApplication> courtApplications = new ArrayList<>(applicationIds.stream()
                .map(id -> uk.gov.justice.listing.events.CourtApplication.courtApplication()
                        .withId(id)
                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                        .build())
                .collect(Collectors.toList()));

        return uk.gov.justice.listing.events.Hearing.hearing()
                .withId(hearingId)
                .withType(uk.gov.justice.listing.events.Type.type().build())
                .withHearingLanguage(HearingLanguage.ENGLISH)
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                .withHearingDays(asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                .withCourtRoomId(randomUUID())
                .withStartDate(LocalDate.now().plusDays(1))
                .withEndDate(LocalDate.now().plusDays(2))
                .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(caseId)
                        .withDefendants(asList(Defendant.defendant()
                                .withId(defendantId)
                                .withOffences(asList(Offence.offence()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build())))
                .withCourtApplications(courtApplications)
                .build();
    }

    private uk.gov.justice.listing.events.Hearing createHearingEventWithCourtApplications(final List<UUID> applicationIds) {
        if (applicationIds.isEmpty()) {
            return uk.gov.justice.listing.events.Hearing.hearing()
                    .withId(hearingId)
                    .withType(uk.gov.justice.listing.events.Type.type().build())
                    .withHearingLanguage(HearingLanguage.ENGLISH)
                    .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                    .withHearingDays(emptyList())
                    .withListedCases(emptyList())
                    .build();
        }

        final List<uk.gov.justice.listing.events.CourtApplication> courtApplications = new ArrayList<>(applicationIds.stream()
                .map(id -> uk.gov.justice.listing.events.CourtApplication.courtApplication()
                        .withId(id)
                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                        .build())
                .collect(Collectors.toList()));

        return uk.gov.justice.listing.events.Hearing.hearing()
                .withId(hearingId)
                .withType(uk.gov.justice.listing.events.Type.type().build())
                .withHearingLanguage(HearingLanguage.ENGLISH)
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                .withHearingDays(emptyList())
                .withListedCases(emptyList())
                .withCourtApplications(courtApplications)
                .build();
    }

    private CourtApplicationAddedForHearing createCourtApplicationAddedForHearingEvent(final UUID applicationId) {
        final uk.gov.justice.listing.events.CourtApplication courtApplication = applicationId != null
                ? uk.gov.justice.listing.events.CourtApplication.courtApplication()
                        .withId(applicationId)
                        .withApplicant(ApplicantRespondent.applicantRespondent().build())
                        .build()
                : null;

        return CourtApplicationAddedForHearing.courtApplicationAddedForHearing()
                .withHearingId(hearingId)
                .withCourtApplication(courtApplication)
                .build();
    }

    private HearingAllocatedForListingV2 getAllocatedHearingEvent() {
        final Stream<Object> allocationEvents = Stream.of(hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(), empty(), null)).flatMap(i -> i);
        final List<Object> events = allocationEvents.collect(Collectors.toList());
        if (events.isEmpty()) {
            return null;
        }
        return events.stream()
                .filter(HearingAllocatedForListingV2.class::isInstance)
                .map(HearingAllocatedForListingV2.class::cast)
                .findFirst()
                .orElse(null);
    }

    // Unit tests for setHearingResultStatus method

    @Test
    void shouldReturnHearingResultStatusUpdatedEvent_WhenCurrentHearingEventStateIsNotNull() {
        // Given
        final UUID testHearingId = randomUUID();

        // Initialize hearing with HearingListed event to set currentHearingEventState
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(testHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .build())
                .build());

        // When
        final Stream<Object> events = hearing.setHearingResultStatus(testHearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());

        // Then
        assertThat(eventsList.size(), is(1));
        assertThat(eventsList.get(0), CoreMatchers.instanceOf(HearingResultStatusUpdated.class));

        final HearingResultStatusUpdated event = (HearingResultStatusUpdated) eventsList.get(0);
        assertThat(event.getHearingId(), is(testHearingId));
    }

    @Test
    void shouldReturnEmptyStream_WhenCurrentHearingEventStateIsNull() {
        // Given
        final UUID testHearingId = randomUUID();
        // Hearing aggregate is not initialized, so currentHearingEventState is null

        // When
        final Stream<Object> events = hearing.setHearingResultStatus(testHearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());

        // Then
        assertThat(eventsList.size(), is(0));
    }

    @Test
    void shouldSetResultedFlagToTrue_WhenHearingResultStatusUpdatedEventIsApplied() {
        // Given
        final UUID testHearingId = randomUUID();

        // Initialize hearing with HearingListed event
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(testHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .build())
                .build());

        // When - set hearing result status
        final Stream<Object> events = hearing.setHearingResultStatus(testHearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());

        // Apply the event to verify resulted flag is set
        eventsList.forEach(event -> hearing.apply(event));

        // Then - verify that resulted flag prevents further operations
        // Attempting to delete a resulted hearing should return empty stream
        final Stream<Object> deleteEvents = hearing.deleteHearing(randomUUID(), testHearingId);
        final List<Object> deleteEventsList = deleteEvents.collect(Collectors.toList());
        assertThat(deleteEventsList.size(), is(0));
    }

    @Test
    void shouldReturnHearingResultStatusUpdatedEvent_WithCorrectHearingId() {
        // Given
        final UUID testHearingId = randomUUID();
        final UUID differentHearingId = randomUUID();

        // Initialize hearing with HearingListed event
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(testHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .build())
                .build());

        // When
        final Stream<Object> events = hearing.setHearingResultStatus(testHearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());

        // Then
        assertThat(eventsList.size(), is(1));
        final HearingResultStatusUpdated event = (HearingResultStatusUpdated) eventsList.get(0);
        assertThat(event.getHearingId(), is(testHearingId));
    }

    @Test
    void shouldReturnEmptyStream_WhenHearingIsDeleted() {
        // Given
        final UUID testHearingId = randomUUID();

        // Initialize hearing
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(testHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .build())
                .build());

        // Delete the hearing (this sets currentHearingEventState to null)
        hearing.apply(HearingDeleted.hearingDeleted()
                .withHearingIdToBeDeleted(testHearingId)
                .build());

        // When
        final Stream<Object> events = hearing.setHearingResultStatus(testHearingId);
        final List<Object> eventsList = events.collect(Collectors.toList());

        // Then
        assertThat(eventsList.size(), is(0));
    }

    @Test
    public void shouldNotRaisedOffencesRemovedFromHearingEvent() {
        final UUID seedingHearingId = randomUUID();
        final UUID seedingHearingId2 = randomUUID();
        final UUID case1Id = randomUUID();
        final UUID case2Id = randomUUID();
        final UUID defendant1Id = randomUUID();
        final UUID defendant2Id = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final UUID offence3Id = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withEndDate(now().plusDays(1))
                        .withStartDate(now())
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withListedCases(new ArrayList<>(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case1Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant1Id)
                                                .withOffences(new ArrayList<>(asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                .withSeedingHearingId(seedingHearingId)
                                                                .build())
                                                        .build())))
                                                .build())))
                                        .build(),
                                uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(case2Id)
                                        .withDefendants(new ArrayList<>(asList(Defendant.defendant()
                                                .withId(defendant2Id)
                                                .withOffences(new ArrayList<>(asList(
                                                        Offence.offence()
                                                                .withId(offence2Id)
                                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                                        .withSeedingHearingId(seedingHearingId2)
                                                                        .build())
                                                                .build())))

                                                .build())))
                                        .build())))
                        .build())
                .build());

        hearing.apply(HearingAllocatedForListingV2.hearingAllocatedForListingV2()
                .withHearingId(hearingId)
                .withCourtRoomId(randomUUID())
                .withProsecutionCaseDefendantsOffenceIds(new ArrayList<>(asList(
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(case1Id)
                                .withDefendants(new ArrayList<>(asList(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(defendant1Id)
                                        .withOffenceIds(new ArrayList<>(asList(OffenceIds.offenceIds()
                                                .withId(offence3Id)
                                                .withSeedingHearing(SeedingHearing.seedingHearing()
                                                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                                                        .withSeedingHearingId(seedingHearingId)
                                                        .build())
                                                .build())))
                                        .build())))
                                .build())))
                .build());

        final Stream<Object> deleteHearingStream = hearing.deleteHearing(seedingHearingId, hearingId);

        final List<Object> deleteHearingEventsList = deleteHearingStream.collect(Collectors.toList());
        // no OffencesRemovedFromHearing event raised
        assertThat(deleteHearingEventsList.size(), is(1));
        assertThat(deleteHearingEventsList.get(0), CoreMatchers.instanceOf(AvailableSlotsForHearingFreed.class));
    }
    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantOnAllocation() {
        final UUID caseId = randomUUID();
        final UUID under18DefendantId = randomUUID();
        final UUID under18MasterDefendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String under18Dob = hearingStartDate.minusYears(16).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(under18DefendantId)
                                        .withMasterDefendantId(under18MasterDefendantId)
                                        .withDateOfBirth(under18Dob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final List<Object> allocationEvents = hearing.applyAllocationRules(
                Arrays.asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(under18DefendantId)
                                .withOffences(Arrays.asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build()),
                true, true).collect(Collectors.toList());

        assertThat(allocationEvents, hasSize(2));
        assertThat(allocationEvents.get(0), is(CoreMatchers.instanceOf(HearingAllocatedForListingV2.class)));
        assertThat(allocationEvents.get(1), is(CoreMatchers.instanceOf(CourtListRestricted.class)));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) allocationEvents.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
    }

    @Test
    void shouldNotEmitCourtListRestrictedForAdultDefendantOnAllocation() {
        final UUID caseId = randomUUID();
        final UUID adultDefendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String adultDob = hearingStartDate.minusYears(25).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(adultDefendantId)
                                        .withDateOfBirth(adultDob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final List<Object> allocationEvents = hearing.applyAllocationRules(
                Arrays.asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(adultDefendantId)
                                .withOffences(Arrays.asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build()),
                true, true).collect(Collectors.toList());

        assertThat(allocationEvents, hasSize(1));
        assertThat(allocationEvents.get(0), is(CoreMatchers.instanceOf(HearingAllocatedForListingV2.class)));
    }

    @Test
    void shouldOnlyRestrictUnder18DefendantsWhenMixOfAdultAndYouth() {
        final UUID caseId = randomUUID();
        final UUID youthDefendantId = randomUUID();
        final UUID adultDefendantId = randomUUID();
        final UUID offence1Id = randomUUID();
        final UUID offence2Id = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String youthDob = hearingStartDate.minusYears(15).toString();
        final String adultDob = hearingStartDate.minusYears(30).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(
                                        Defendant.defendant()
                                                .withId(youthDefendantId)
                                                .withMasterDefendantId(youthDefendantId)
                                                .withDateOfBirth(youthDob)
                                                .withRestrictFromCourtList(false)
                                                .withOffences(Arrays.asList(Offence.offence()
                                                        .withId(offence1Id)
                                                        .build()))
                                                .build(),
                                        Defendant.defendant()
                                                .withId(adultDefendantId)
                                                .withMasterDefendantId(adultDefendantId)
                                                .withDateOfBirth(adultDob)
                                                .withRestrictFromCourtList(false)
                                                .withOffences(Arrays.asList(Offence.offence()
                                                        .withId(offence2Id)
                                                        .build()))
                                                .build()))
                                .build()))
                        .build())
                .build());

        final List<Object> allocationEvents = hearing.applyAllocationRules(
                Arrays.asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(
                                uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                        .withId(youthDefendantId)
                                        .withOffences(Arrays.asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                                .withId(offence1Id)
                                                .build()))
                                        .build(),
                                uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                        .withId(adultDefendantId)
                                        .withOffences(Arrays.asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                                .withId(offence2Id)
                                                .build()))
                                        .build()))
                        .build()),
                true, true).collect(Collectors.toList());

        assertThat(allocationEvents, hasSize(2));
        assertThat(allocationEvents.get(0), is(CoreMatchers.instanceOf(HearingAllocatedForListingV2.class)));
        assertThat(allocationEvents.get(1), is(CoreMatchers.instanceOf(CourtListRestricted.class)));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) allocationEvents.get(1);
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(youthDefendantId));
    }

    @Test
    void shouldNotEmitCourtListRestrictedWhenDefendantAlreadyRestricted() {
        final UUID caseId = randomUUID();
        final UUID under18DefendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String under18Dob = hearingStartDate.minusYears(16).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(under18DefendantId)
                                        .withDateOfBirth(under18Dob)
                                        .withRestrictFromCourtList(true)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final List<Object> allocationEvents = hearing.applyAllocationRules(
                Arrays.asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(under18DefendantId)
                                .withOffences(Arrays.asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build()),
                true, true).collect(Collectors.toList());

        assertThat(allocationEvents, hasSize(1));
        assertThat(allocationEvents.get(0), is(CoreMatchers.instanceOf(HearingAllocatedForListingV2.class)));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantAddedViaHearingExtension() {
        final UUID existingDefendantId = randomUUID();
        final UUID newUnder18DefendantId = randomUUID();
        final UUID prosecutionCaseId = randomUUID();
        final UUID newCaseId = randomUUID();
        final UUID hearingId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID newOffenceId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String under18Dob = hearingStartDate.minusYears(15).toString();

        uk.gov.justice.listing.events.Hearing firstHearing = uk.gov.justice.listing.events.Hearing.hearing()
                .withId(hearingId)
                .withType(uk.gov.justice.listing.events.Type.type().build())
                .withHearingLanguage(HearingLanguage.ENGLISH)
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                .withStartDate(hearingStartDate)
                .withEndDate(hearingStartDate.plusDays(1))
                .withCourtRoomId(randomUUID())
                .withAllocated(Boolean.TRUE)
                .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                        .withId(prosecutionCaseId)
                        .withDefendants(Arrays.asList(Defendant.defendant()
                                .withId(existingDefendantId)
                                .withDateOfBirth(hearingStartDate.minusYears(30).toString())
                                .withRestrictFromCourtList(false)
                                .withOffences(Arrays.asList(Offence.offence()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build()))
                .build();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(firstHearing)
                .build());

        uk.gov.justice.listing.events.ListedCase newCase = uk.gov.justice.listing.events.ListedCase.listedCase()
                .withId(newCaseId)
                .withMarkers(emptyList())
                .withDefendants(Arrays.asList(Defendant.defendant()
                        .withId(newUnder18DefendantId)
                        .withDateOfBirth(under18Dob)
                        .withRestrictFromCourtList(false)
                        .withOffences(Arrays.asList(Offence.offence()
                                .withId(newOffenceId)
                                .build()))
                        .build()))
                .build();

        uk.gov.justice.listing.events.Hearing extendedHearing = uk.gov.justice.listing.events.Hearing.hearing()
                .withValuesFrom(firstHearing)
                .withListedCases(Arrays.asList(firstHearing.getListedCases().get(0), newCase))
                .build();

        hearing.apply(HearingListedCaseUpdated.hearingListedCaseUpdated()
                .withHearing(extendedHearing)
                .withUnAllocatedListedCases(Arrays.asList(newCase))
                .build());

        final List<Object> extensionEvents = hearing.applyAllocationRulesForExtendedHearing(extendedHearing, false, false)
                .collect(Collectors.toList());

        assertThat(extensionEvents, hasSize(1));
        assertThat(extensionEvents.get(0), is(CoreMatchers.instanceOf(AllocatedHearingExtendedForListingV2.class)));

    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantOnWeekCommencingDateChange() {
        final UUID caseId = randomUUID();
        final UUID under18DefendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final LocalDate wcStartDate = LocalDate.now().plusDays(30);
        final LocalDate wcEndDate = wcStartDate.plusWeeks(1);
        final String under18Dob = wcStartDate.minusYears(16).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(under18DefendantId)
                                        .withMasterDefendantId(under18DefendantId)
                                        .withDateOfBirth(under18Dob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final List<Object> events = hearing.changeWeekCommencingDate(
                wcStartDate, wcEndDate, 1, hearingId).collect(Collectors.toList());

        assertThat(events, hasSize(2));
        assertThat(events.get(0), is(CoreMatchers.instanceOf(WeekCommencingDateChangedForHearing.class)));
        assertThat(events.get(1), is(CoreMatchers.instanceOf(CourtListRestricted.class)));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) events.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
    }

    @Test
    void shouldNotEmitCourtListRestrictedForAdultDefendantOnWeekCommencingDateChange() {
        final UUID caseId = randomUUID();
        final UUID adultDefendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final LocalDate wcStartDate = LocalDate.now().plusDays(30);
        final LocalDate wcEndDate = wcStartDate.plusWeeks(1);
        final String adultDob = wcStartDate.minusYears(25).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(adultDefendantId)
                                        .withDateOfBirth(adultDob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final List<Object> events = hearing.changeWeekCommencingDate(
                wcStartDate, wcEndDate, 1, hearingId).collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), is(CoreMatchers.instanceOf(WeekCommencingDateChangedForHearing.class)));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantOnStartDateChangeWhenAllocated() {
        final UUID caseId = randomUUID();
        final UUID under18DefendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final LocalDate originalStartDate = LocalDate.now().plusDays(60);
        final LocalDate newStartDate = LocalDate.now().plusDays(30);
        final String under18Dob = newStartDate.minusYears(16).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withAllocated(Boolean.TRUE)
                        .withStartDate(originalStartDate)
                        .withEndDate(originalStartDate.plusDays(3))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(under18DefendantId)
                                        .withMasterDefendantId(under18DefendantId)
                                        .withDateOfBirth(under18Dob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final List<Object> events = hearing.changeStartDate(newStartDate, hearingId)
                .collect(Collectors.toList());

        assertThat(events, hasSize(2));
        assertThat(events.get(0), is(CoreMatchers.instanceOf(StartDateChangedForHearing.class)));
        assertThat(events.get(1), is(CoreMatchers.instanceOf(CourtListRestricted.class)));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) events.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantOnAllocationViaListCourtHearing() {
        final UUID caseId = randomUUID();
        final UUID under18DefendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String under18Dob = hearingStartDate.minusYears(16).toString();
        final UUID bookingReference = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(under18DefendantId)
                                        .withMasterDefendantId(under18DefendantId)
                                        .withDateOfBirth(under18Dob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final List<Object> allocationEvents = hearing.applyAllocationRules(
                Optional.of(bookingReference), false, false,
                Arrays.asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(under18DefendantId)
                                .withOffences(Arrays.asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build()),
                Optional.empty(), false).collect(Collectors.toList());

        assertThat(allocationEvents, hasSize(2));
        assertThat(allocationEvents.get(0), is(CoreMatchers.instanceOf(HearingAllocatedForListingV2.class)));
        assertThat(allocationEvents.get(1), is(CoreMatchers.instanceOf(CourtListRestricted.class)));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) allocationEvents.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
    }

    @Test
    void shouldEmitCourtListRestrictedWhenDefendantDateOfBirthChangesToUnder18() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String adultDob = hearingStartDate.minusYears(25).toString();
        final String under18Dob = hearingStartDate.minusYears(16).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withAllocated(Boolean.TRUE)
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withMasterDefendantId(defendantId)
                                        .withDateOfBirth(adultDob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final List<uk.gov.moj.cpp.listing.domain.Defendant> updatedDefendants = Arrays.asList(
                uk.gov.moj.cpp.listing.domain.Defendant.defendant()
                        .withId(defendantId)
                        .withMasterDefendantId( Optional.of(defendantId))
                        .withDateOfBirth(of(under18Dob))
                        .build()
        );

        final List<Object> events = hearing.updateDefendants(caseId, updatedDefendants).collect(Collectors.toList());

        assertThat(events, hasSize(2));
        assertThat(events.get(0), is(CoreMatchers.instanceOf(NewDefendantDetailsUpdated.class)));
        assertThat(events.get(1), is(CoreMatchers.instanceOf(CourtListRestricted.class)));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) events.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(defendantId));
    }

    @Test
    void shouldNotEmitCourtListRestrictedWhenDefendantDateOfBirthIsUnchanged() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String adultDob = hearingStartDate.minusYears(25).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withAllocated(Boolean.TRUE)
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withDateOfBirth(adultDob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final List<uk.gov.moj.cpp.listing.domain.Defendant> updatedDefendants = Arrays.asList(
                uk.gov.moj.cpp.listing.domain.Defendant.defendant()
                        .withId(defendantId)
                        .withDateOfBirth(of(adultDob))
                        .build()
        );

        final List<Object> events = hearing.updateDefendants(caseId, updatedDefendants).collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), is(CoreMatchers.instanceOf(NewDefendantDetailsUpdated.class)));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18SubjectOnAllocation() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID courtApplicationId = randomUUID();
        final UUID subjectId = randomUUID();
        final UUID subjectMasterDefendantId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String adultDob = hearingStartDate.minusYears(25).toString();
        final String under18Dob = hearingStartDate.minusYears(16).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withDateOfBirth(adultDob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .withCourtApplications(new ArrayList<>(asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(courtApplicationId)
                                .withApplicant(ApplicantRespondent.applicantRespondent().withId(randomUUID()).build())
                                .withSubject(ApplicantRespondent.applicantRespondent()
                                        .withId(subjectId)
                                        .withMasterDefendantId(subjectMasterDefendantId)
                                        .withDateOfBirth(under18Dob)
                                        .withRestrictFromCourtList(false)
                                        .build())
                                .build())))
                        .build())
                .build());

        final List<Object> allocationEvents = hearing.applyAllocationRules(
                Arrays.asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendantId)
                                .withOffences(Arrays.asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build()),
                true, true).collect(Collectors.toList());

        assertThat(allocationEvents, hasSize(2));
        assertThat(allocationEvents.get(0), is(CoreMatchers.instanceOf(HearingAllocatedForListingV2.class)));
        assertThat(allocationEvents.get(1), is(CoreMatchers.instanceOf(CourtListRestricted.class)));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) allocationEvents.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getCourtApplicationSubjectIds(), hasSize(1));
        assertThat(courtListRestricted.getCourtApplicationSubjectIds(), hasItem(subjectId));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18RespondentOnAllocation() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID courtApplicationId = randomUUID();
        final UUID respondentId = randomUUID();
        final UUID respondentMasterDefendantId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String adultDob = hearingStartDate.minusYears(25).toString();
        final String under18Dob = hearingStartDate.minusYears(16).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withDateOfBirth(adultDob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .withCourtApplications(new ArrayList<>(asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(courtApplicationId)
                                .withApplicant(ApplicantRespondent.applicantRespondent().withId(randomUUID()).build())
                                .withRespondents(Arrays.asList(ApplicantRespondent.applicantRespondent()
                                        .withId(respondentId)
                                        .withMasterDefendantId(respondentMasterDefendantId)
                                        .withDateOfBirth(under18Dob)
                                        .withRestrictFromCourtList(false)
                                        .withIsRespondent(true)
                                        .build()))
                                .build())))
                        .build())
                .build());

        final List<Object> allocationEvents = hearing.applyAllocationRules(
                Arrays.asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendantId)
                                .withOffences(Arrays.asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build()),
                true, true).collect(Collectors.toList());

        assertThat(allocationEvents, hasSize(2));
        assertThat(allocationEvents.get(0), is(CoreMatchers.instanceOf(HearingAllocatedForListingV2.class)));
        assertThat(allocationEvents.get(1), is(CoreMatchers.instanceOf(CourtListRestricted.class)));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) allocationEvents.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getCourtApplicationRespondentIds(), hasSize(1));
        assertThat(courtListRestricted.getCourtApplicationRespondentIds(), hasItem(respondentId));
    }

    @Test
    void shouldNotEmitCourtListRestrictedForAdultSubjectAndRespondentOnAllocation() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID courtApplicationId = randomUUID();
        final UUID subjectId = randomUUID();
        final UUID respondentId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String adultDob = hearingStartDate.minusYears(25).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withDateOfBirth(adultDob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .withCourtApplications(new ArrayList<>(asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(courtApplicationId)
                                .withApplicant(ApplicantRespondent.applicantRespondent().withId(randomUUID()).build())
                                .withSubject(ApplicantRespondent.applicantRespondent()
                                        .withId(subjectId)
                                        .withMasterDefendantId(randomUUID())
                                        .withDateOfBirth(adultDob)
                                        .withRestrictFromCourtList(false)
                                        .build())
                                .withRespondents(Arrays.asList(ApplicantRespondent.applicantRespondent()
                                        .withId(respondentId)
                                        .withMasterDefendantId(randomUUID())
                                        .withDateOfBirth(adultDob)
                                        .withRestrictFromCourtList(false)
                                        .withIsRespondent(true)
                                        .build()))
                                .build())))
                        .build())
                .build());

        final List<Object> allocationEvents = hearing.applyAllocationRules(
                Arrays.asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(defendantId)
                                .withOffences(Arrays.asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build()),
                true, true).collect(Collectors.toList());

        assertThat(allocationEvents, hasSize(1));
        assertThat(allocationEvents.get(0), is(CoreMatchers.instanceOf(HearingAllocatedForListingV2.class)));
    }

    @Test
    void shouldEmitCourtListRestrictedForMixOfUnder18SubjectRespondentAndDefendantOnAllocation() {
        final UUID caseId = randomUUID();
        final UUID under18DefendantId = randomUUID();
        final UUID under18MasterDefendantId = randomUUID();
        final UUID offenceId = randomUUID();
        final UUID courtApplicationId = randomUUID();
        final UUID under18SubjectId = randomUUID();
        final UUID under18SubjectMasterDefendantId = randomUUID();
        final UUID under18RespondentId = randomUUID();
        final UUID under18RespondentMasterDefendantId = randomUUID();
        final UUID adultRespondentId = randomUUID();
        final LocalDate hearingStartDate = LocalDate.now().plusDays(30);
        final String under18Dob = hearingStartDate.minusYears(16).toString();
        final String adultDob = hearingStartDate.minusYears(30).toString();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(Arrays.asList(HearingDay.hearingDay().withCourtScheduleId(randomUUID()).build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(hearingStartDate)
                        .withEndDate(hearingStartDate.plusDays(1))
                        .withEstimatedMinutes(30)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withMasterDefendantId(under18MasterDefendantId)
                                        .withId(under18DefendantId)
                                        .withDateOfBirth(under18Dob)
                                        .withRestrictFromCourtList(false)
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(offenceId)
                                                .build()))
                                        .build()))
                                .build()))
                        .withCourtApplications(new ArrayList<>(asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(courtApplicationId)
                                .withApplicant(ApplicantRespondent.applicantRespondent().withId(randomUUID()).build())
                                .withSubject(ApplicantRespondent.applicantRespondent()
                                        .withId(under18SubjectId)
                                        .withMasterDefendantId(under18SubjectMasterDefendantId)
                                        .withDateOfBirth(under18Dob)
                                        .withRestrictFromCourtList(false)
                                        .build())
                                .withRespondents(Arrays.asList(
                                        ApplicantRespondent.applicantRespondent()
                                                .withId(under18RespondentId)
                                                .withMasterDefendantId(under18RespondentMasterDefendantId)
                                                .withDateOfBirth(under18Dob)
                                                .withRestrictFromCourtList(false)
                                                .withIsRespondent(true)
                                                .build(),
                                        ApplicantRespondent.applicantRespondent()
                                                .withId(adultRespondentId)
                                                .withMasterDefendantId(randomUUID())
                                                .withDateOfBirth(adultDob)
                                                .withRestrictFromCourtList(false)
                                                .withIsRespondent(true)
                                                .build()))
                                .build())))
                        .build())
                .build());

        final List<Object> allocationEvents = hearing.applyAllocationRules(
                Arrays.asList(uk.gov.moj.cpp.listing.domain.ProsecutionCaseDefendantOffenceIds.prosecutionCaseDefendantOffenceIds()
                        .withId(caseId)
                        .withDefendants(Arrays.asList(uk.gov.moj.cpp.listing.domain.DefendantOffenceIds.defendantOffenceIds()
                                .withId(under18DefendantId)
                                .withOffences(Arrays.asList(uk.gov.moj.cpp.listing.domain.OffenceIds.offenceIds()
                                        .withId(offenceId)
                                        .build()))
                                .build()))
                        .build()),
                true, true).collect(Collectors.toList());

        assertThat(allocationEvents, hasSize(2));
        assertThat(allocationEvents.get(0), is(CoreMatchers.instanceOf(HearingAllocatedForListingV2.class)));
        assertThat(allocationEvents.get(1), is(CoreMatchers.instanceOf(CourtListRestricted.class)));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) allocationEvents.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
        assertThat(courtListRestricted.getCourtApplicationSubjectIds(), hasSize(1));
        assertThat(courtListRestricted.getCourtApplicationSubjectIds(), hasItem(under18SubjectId));
        assertThat(courtListRestricted.getCourtApplicationRespondentIds(), hasSize(1));
        assertThat(courtListRestricted.getCourtApplicationRespondentIds(), hasItem(under18RespondentId));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantWhenListedWithWeekCommencingStartDate() {
        final UUID caseId = randomUUID();
        final UUID under18DefendantId = randomUUID();
        final LocalDate wcStartDate = LocalDate.now().plusDays(30);
        final LocalDate wcEndDate = wcStartDate.plusWeeks(1);
        final String under18Dob = wcStartDate.minusYears(16).toString();

        final List<ListedCase> cases = Arrays.asList(
                ListedCase.listedCase()
                        .withId(caseId)
                        .withCaseIdentifier(uk.gov.moj.cpp.listing.domain.CaseIdentifier.caseIdentifier().withAuthorityCode("test").build())
                        .withIsCivil(Optional.empty())
                        .withGroupId(Optional.empty())
                        .withIsGroupMember(Optional.empty())
                        .withIsGroupMaster(Optional.empty())
                        .withDefendants(Arrays.asList(
                                uk.gov.moj.cpp.listing.domain.Defendant.defendant()
                                        .withId(under18DefendantId)
                                        .withDateOfBirth(of(under18Dob))
                                        .build()
                        ))
                        .build()
        );

        final List<Object> events = hearing.list(
                hearingId, type, estimateMinutes, estimatedDuration, cases,
                courtCentreId, judiciary, courtRoomId, listingDirections, jurisdictionType,
                prosecutorDatesToAvoid, reportingRestrictionReason, null, null, courtCentreDefaults,
                courtApplications, courtApplicationPartyListingNeeds, adjournedFromDate,
                of(wcStartDate), of(wcEndDate), of(1),
                emptyList(), emptyList(), emptyList(), isSlotsBooked, "", "", null, Optional.empty(), of(false), empty()
        , null).collect(Collectors.toList());

        assertThat(events, hasSize(2));
        assertThat(events.get(0), is(CoreMatchers.instanceOf(HearingListed.class)));
        assertThat(events.get(1), is(CoreMatchers.instanceOf(CourtListRestricted.class)));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) events.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
    }

    @Test
    void shouldNotEmitCourtListRestrictedForAdultDefendantWhenListedWithWeekCommencingStartDate() {
        final UUID caseId = randomUUID();
        final UUID adultDefendantId = randomUUID();
        final LocalDate wcStartDate = LocalDate.now().plusDays(30);
        final LocalDate wcEndDate = wcStartDate.plusWeeks(1);
        final String adultDob = wcStartDate.minusYears(25).toString();

        final List<ListedCase> cases = Arrays.asList(
                ListedCase.listedCase()
                        .withId(caseId)
                        .withCaseIdentifier(uk.gov.moj.cpp.listing.domain.CaseIdentifier.caseIdentifier().withAuthorityCode("test").build())
                        .withIsCivil(Optional.empty())
                        .withGroupId(Optional.empty())
                        .withIsGroupMember(Optional.empty())
                        .withIsGroupMaster(Optional.empty())
                        .withDefendants(Arrays.asList(
                                uk.gov.moj.cpp.listing.domain.Defendant.defendant()
                                        .withId(adultDefendantId)
                                        .withDateOfBirth(of(adultDob))
                                        .build()
                        ))
                        .build()
        );

        final List<Object> events = hearing.list(
                hearingId, type, estimateMinutes, estimatedDuration, cases,
                courtCentreId, judiciary, courtRoomId, listingDirections, jurisdictionType,
                prosecutorDatesToAvoid, reportingRestrictionReason, null, null, courtCentreDefaults,
                courtApplications, courtApplicationPartyListingNeeds, adjournedFromDate,
                of(wcStartDate), of(wcEndDate), of(1),
                emptyList(), emptyList(), emptyList(), isSlotsBooked, "", "", null, Optional.empty(), of(false), empty()
        , null).collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), is(CoreMatchers.instanceOf(HearingListed.class)));
    }

    @Test
    void shouldEmitCourtListRestrictedForUnder18DefendantWhenListedUnscheduledWithWeekCommencingStartDate() {
        final UUID caseId = randomUUID();
        final UUID under18DefendantId = randomUUID();
        final LocalDate wcStartDate = LocalDate.now().plusDays(30);
        final LocalDate wcEndDate = wcStartDate.plusWeeks(1);
        final String under18Dob = wcStartDate.minusYears(16).toString();

        final List<ListedCase> cases = Arrays.asList(
                ListedCase.listedCase()
                        .withId(caseId)
                        .withCaseIdentifier(uk.gov.moj.cpp.listing.domain.CaseIdentifier.caseIdentifier().withAuthorityCode("test").build())
                        .withIsCivil(Optional.empty())
                        .withGroupId(Optional.empty())
                        .withIsGroupMember(Optional.empty())
                        .withIsGroupMaster(Optional.empty())
                        .withDefendants(Arrays.asList(
                                uk.gov.moj.cpp.listing.domain.Defendant.defendant()
                                        .withId(under18DefendantId)
                                        .withDateOfBirth(of(under18Dob))
                                        .build()
                        ))
                        .build()
        );

        final List<Object> events = hearing.listUnscheduled(
                hearingId, type, cases, courtCentreId, judiciary, courtRoomId, listingDirections,
                jurisdictionType, prosecutorDatesToAvoid, reportingRestrictionReason, null,
                LocalDate.now().plusDays(37), courtCentreDefaults, courtApplications,
                courtApplicationPartyListingNeeds, estimateMinutes,
                of(wcStartDate), of(wcEndDate), of(1), null
        , null).collect(Collectors.toList());

        assertThat(events, hasSize(2));
        assertThat(events.get(0), is(CoreMatchers.instanceOf(HearingListed.class)));
        assertThat(events.get(1), is(CoreMatchers.instanceOf(CourtListRestricted.class)));

        final CourtListRestricted courtListRestricted = (CourtListRestricted) events.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getDefendantIds(), hasSize(1));
        assertThat(courtListRestricted.getDefendantIds(), hasItem(under18DefendantId));
    }

    @Test
    void shouldNotEmitCourtListRestrictedForAdultDefendantWhenListedUnscheduledWithWeekCommencingStartDate() {
        final UUID caseId = randomUUID();
        final UUID adultDefendantId = randomUUID();
        final LocalDate wcStartDate = LocalDate.now().plusDays(30);
        final LocalDate wcEndDate = wcStartDate.plusWeeks(1);
        final String adultDob = wcStartDate.minusYears(25).toString();

        final List<ListedCase> cases = Arrays.asList(
                ListedCase.listedCase()
                        .withId(caseId)
                        .withCaseIdentifier(uk.gov.moj.cpp.listing.domain.CaseIdentifier.caseIdentifier().withAuthorityCode("test").build())
                        .withIsCivil(Optional.empty())
                        .withGroupId(Optional.empty())
                        .withIsGroupMember(Optional.empty())
                        .withIsGroupMaster(Optional.empty())
                        .withDefendants(Arrays.asList(
                                uk.gov.moj.cpp.listing.domain.Defendant.defendant()
                                        .withId(adultDefendantId)
                                        .withDateOfBirth(of(adultDob))
                                        .build()
                        ))
                        .build()
        );

        final List<Object> events = hearing.listUnscheduled(
                hearingId, type, cases, courtCentreId, judiciary, courtRoomId, listingDirections,
                jurisdictionType, prosecutorDatesToAvoid, reportingRestrictionReason, null,
                LocalDate.now().plusDays(37), courtCentreDefaults, courtApplications,
                courtApplicationPartyListingNeeds, estimateMinutes,
                of(wcStartDate), of(wcEndDate), of(1), null
        , null).collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), is(CoreMatchers.instanceOf(HearingListed.class)));
    }

    @Test
    void shouldEnrichCourtApplicationSubjectIdsWhenDefendantMasterDefendantIdMatchesSubject() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID masterDefendantId = randomUUID();
        final UUID applicationId = randomUUID();
        final UUID subjectId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withMasterDefendantId(masterDefendantId)
                                        .withOffences(Arrays.asList(Offence.offence().withId(randomUUID()).build()))
                                        .build()))
                                .build()))
                        .withCourtApplications(Arrays.asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(applicationId)
                                .withSubject(ApplicantRespondent.applicantRespondent()
                                        .withId(subjectId)
                                        .withMasterDefendantId(masterDefendantId)
                                        .build())
                                .build()))
                        .build())
                .build());

        final uk.gov.moj.cpp.listing.domain.RestrictCourtList restrictCourtList = uk.gov.moj.cpp.listing.domain.RestrictCourtList.restrictCourtList()
                .withHearingId(hearingId)
                .withDefendantIds(Arrays.asList(defendantId))
                .withCaseIds(emptyList())
                .withOffenceIds(emptyList())
                .withCourtApplicationApplicantIds(emptyList())
                .withCourtApplicatonIds(emptyList())
                .withCourtApplicatonRespondentIds(emptyList())
                .withCourtApplicationSubjectIds(emptyList())
                .withRestrictFromCourtList(true)
                .build();

        final List<Object> events = hearing.restrictDetailsFromCourt(hearingId, restrictCourtList)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(CourtListRestricted.class));
        final CourtListRestricted event = (CourtListRestricted) events.get(0);
        assertThat(event.getCourtApplicationSubjectIds(), hasSize(1));
        assertThat(event.getCourtApplicationSubjectIds(), hasItem(subjectId));
        assertThat(event.getCourtApplicationApplicantIds(), hasSize(0));
        assertThat(event.getCourtApplicationRespondentIds(), hasSize(0));
    }

    @Test
    void shouldEnrichCourtApplicationApplicantIdsWhenDefendantMasterDefendantIdMatchesApplicant() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID masterDefendantId = randomUUID();
        final UUID applicationId = randomUUID();
        final UUID applicantId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withMasterDefendantId(masterDefendantId)
                                        .withOffences(Arrays.asList(Offence.offence().withId(randomUUID()).build()))
                                        .build()))
                                .build()))
                        .withCourtApplications(Arrays.asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(applicationId)
                                .withApplicant(ApplicantRespondent.applicantRespondent()
                                        .withId(applicantId)
                                        .withMasterDefendantId(masterDefendantId)
                                        .build())
                                .build()))
                        .build())
                .build());

        final uk.gov.moj.cpp.listing.domain.RestrictCourtList restrictCourtList = uk.gov.moj.cpp.listing.domain.RestrictCourtList.restrictCourtList()
                .withHearingId(hearingId)
                .withDefendantIds(Arrays.asList(defendantId))
                .withCaseIds(emptyList())
                .withOffenceIds(emptyList())
                .withCourtApplicationApplicantIds(emptyList())
                .withCourtApplicatonIds(emptyList())
                .withCourtApplicatonRespondentIds(emptyList())
                .withCourtApplicationSubjectIds(emptyList())
                .withRestrictFromCourtList(true)
                .build();

        final List<Object> events = hearing.restrictDetailsFromCourt(hearingId, restrictCourtList)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(CourtListRestricted.class));
        final CourtListRestricted event = (CourtListRestricted) events.get(0);
        assertThat(event.getCourtApplicationApplicantIds(), hasSize(1));
        assertThat(event.getCourtApplicationApplicantIds(), hasItem(applicantId));
        assertThat(event.getCourtApplicationSubjectIds(), hasSize(0));
        assertThat(event.getCourtApplicationRespondentIds(), hasSize(0));
    }

    @Test
    void shouldEnrichCourtApplicationRespondentIdsWhenDefendantMasterDefendantIdMatchesRespondent() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID masterDefendantId = randomUUID();
        final UUID applicationId = randomUUID();
        final UUID respondentId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withMasterDefendantId(masterDefendantId)
                                        .withOffences(Arrays.asList(Offence.offence().withId(randomUUID()).build()))
                                        .build()))
                                .build()))
                        .withCourtApplications(Arrays.asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(applicationId)
                                .withRespondents(Arrays.asList(ApplicantRespondent.applicantRespondent()
                                        .withId(respondentId)
                                        .withMasterDefendantId(masterDefendantId)
                                        .build()))
                                .build()))
                        .build())
                .build());

        final uk.gov.moj.cpp.listing.domain.RestrictCourtList restrictCourtList = uk.gov.moj.cpp.listing.domain.RestrictCourtList.restrictCourtList()
                .withHearingId(hearingId)
                .withDefendantIds(Arrays.asList(defendantId))
                .withCaseIds(emptyList())
                .withOffenceIds(emptyList())
                .withCourtApplicationApplicantIds(emptyList())
                .withCourtApplicatonIds(emptyList())
                .withCourtApplicatonRespondentIds(emptyList())
                .withCourtApplicationSubjectIds(emptyList())
                .withRestrictFromCourtList(true)
                .build();

        final List<Object> events = hearing.restrictDetailsFromCourt(hearingId, restrictCourtList)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(CourtListRestricted.class));
        final CourtListRestricted event = (CourtListRestricted) events.get(0);
        assertThat(event.getCourtApplicationRespondentIds(), hasSize(1));
        assertThat(event.getCourtApplicationRespondentIds(), hasItem(respondentId));
        assertThat(event.getCourtApplicationSubjectIds(), hasSize(0));
        assertThat(event.getCourtApplicationApplicantIds(), hasSize(0));
    }

    @Test
    void shouldNotEnrichPartyIdsWhenDefendantHasNoMasterDefendantId() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID applicationId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withOffences(Arrays.asList(Offence.offence().withId(randomUUID()).build()))
                                        // no masterDefendantId
                                        .build()))
                                .build()))
                        .withCourtApplications(Arrays.asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(applicationId)
                                .withSubject(ApplicantRespondent.applicantRespondent()
                                        .withId(randomUUID())
                                        .withMasterDefendantId(randomUUID())
                                        .build())
                                .build()))
                        .build())
                .build());

        final uk.gov.moj.cpp.listing.domain.RestrictCourtList restrictCourtList = uk.gov.moj.cpp.listing.domain.RestrictCourtList.restrictCourtList()
                .withHearingId(hearingId)
                .withDefendantIds(Arrays.asList(defendantId))
                .withCaseIds(emptyList())
                .withOffenceIds(emptyList())
                .withCourtApplicationApplicantIds(emptyList())
                .withCourtApplicatonIds(emptyList())
                .withCourtApplicatonRespondentIds(emptyList())
                .withCourtApplicationSubjectIds(emptyList())
                .withRestrictFromCourtList(true)
                .build();

        final List<Object> events = hearing.restrictDetailsFromCourt(hearingId, restrictCourtList)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        final CourtListRestricted event = (CourtListRestricted) events.get(0);
        assertThat(event.getCourtApplicationSubjectIds(), hasSize(0));
        assertThat(event.getCourtApplicationApplicantIds(), hasSize(0));
        assertThat(event.getCourtApplicationRespondentIds(), hasSize(0));
    }

    @Test
    void shouldNotEnrichPartyIdsWhenNoApplicationPartySharesMasterDefendantId() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID masterDefendantId = randomUUID();
        final UUID applicationId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withMasterDefendantId(masterDefendantId)
                                        .withOffences(Arrays.asList(Offence.offence().withId(randomUUID()).build()))
                                        .build()))
                                .build()))
                        .withCourtApplications(Arrays.asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(applicationId)
                                .withSubject(ApplicantRespondent.applicantRespondent()
                                        .withId(randomUUID())
                                        .withMasterDefendantId(randomUUID()) // different masterDefendantId
                                        .build())
                                .build()))
                        .build())
                .build());

        final uk.gov.moj.cpp.listing.domain.RestrictCourtList restrictCourtList = uk.gov.moj.cpp.listing.domain.RestrictCourtList.restrictCourtList()
                .withHearingId(hearingId)
                .withDefendantIds(Arrays.asList(defendantId))
                .withCaseIds(emptyList())
                .withOffenceIds(emptyList())
                .withCourtApplicationApplicantIds(emptyList())
                .withCourtApplicatonIds(emptyList())
                .withCourtApplicatonRespondentIds(emptyList())
                .withCourtApplicationSubjectIds(emptyList())
                .withRestrictFromCourtList(true)
                .build();

        final List<Object> events = hearing.restrictDetailsFromCourt(hearingId, restrictCourtList)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        final CourtListRestricted event = (CourtListRestricted) events.get(0);
        assertThat(event.getCourtApplicationSubjectIds(), hasSize(0));
        assertThat(event.getCourtApplicationApplicantIds(), hasSize(0));
        assertThat(event.getCourtApplicationRespondentIds(), hasSize(0));
    }

    @Test
    void shouldDeduplicateSubjectIdAlreadyPresentInCommandAndFoundViaMasterDefendantId() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID masterDefendantId = randomUUID();
        final UUID applicationId = randomUUID();
        final UUID subjectId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withMasterDefendantId(masterDefendantId)
                                        .withOffences(Arrays.asList(Offence.offence().withId(randomUUID()).build()))
                                        .build()))
                                .build()))
                        .withCourtApplications(Arrays.asList(uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                .withId(applicationId)
                                .withSubject(ApplicantRespondent.applicantRespondent()
                                        .withId(subjectId)
                                        .withMasterDefendantId(masterDefendantId)
                                        .build())
                                .build()))
                        .build())
                .build());

        final uk.gov.moj.cpp.listing.domain.RestrictCourtList restrictCourtList = uk.gov.moj.cpp.listing.domain.RestrictCourtList.restrictCourtList()
                .withHearingId(hearingId)
                .withDefendantIds(Arrays.asList(defendantId))
                .withCaseIds(emptyList())
                .withOffenceIds(emptyList())
                .withCourtApplicationApplicantIds(emptyList())
                .withCourtApplicatonIds(emptyList())
                .withCourtApplicatonRespondentIds(emptyList())
                .withCourtApplicationSubjectIds(Arrays.asList(subjectId)) // already present in command
                .withRestrictFromCourtList(true)
                .build();

        final List<Object> events = hearing.restrictDetailsFromCourt(hearingId, restrictCourtList)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        final CourtListRestricted event = (CourtListRestricted) events.get(0);
        assertThat(event.getCourtApplicationSubjectIds(), hasSize(1)); // deduplicated
        assertThat(event.getCourtApplicationSubjectIds(), hasItem(subjectId));
    }

    @Test
    void shouldReturnEmptyStreamWhenHearingEndDateIsInThePast() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID masterDefendantId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withStartDate(LocalDate.now().minusDays(2))
                        .withEndDate(LocalDate.now().minusDays(1)) // past hearing
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withMasterDefendantId(masterDefendantId)
                                        .withOffences(Arrays.asList(Offence.offence().withId(randomUUID()).build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final uk.gov.moj.cpp.listing.domain.RestrictCourtList restrictCourtList = uk.gov.moj.cpp.listing.domain.RestrictCourtList.restrictCourtList()
                .withHearingId(hearingId)
                .withDefendantIds(Arrays.asList(defendantId))
                .withCaseIds(emptyList())
                .withOffenceIds(emptyList())
                .withCourtApplicationApplicantIds(emptyList())
                .withCourtApplicatonIds(emptyList())
                .withCourtApplicatonRespondentIds(emptyList())
                .withCourtApplicationSubjectIds(emptyList())
                .withRestrictFromCourtList(true)
                .build();

        final List<Object> events = hearing.restrictDetailsFromCourt(hearingId, restrictCourtList)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
    }

    @Test
    void shouldEnrichAllRolesWhenDefendantMasterDefendantIdMatchesPartyInMultipleApplications() {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID masterDefendantId = randomUUID();
        final UUID subjectId = randomUUID();
        final UUID applicantId = randomUUID();
        final UUID respondentId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(caseId)
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(defendantId)
                                        .withMasterDefendantId(masterDefendantId)
                                        .withOffences(Arrays.asList(Offence.offence().withId(randomUUID()).build()))
                                        .build()))
                                .build()))
                        .withCourtApplications(Arrays.asList(
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(randomUUID())
                                        .withSubject(ApplicantRespondent.applicantRespondent()
                                                .withId(subjectId)
                                                .withMasterDefendantId(masterDefendantId)
                                                .build())
                                        .build(),
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(randomUUID())
                                        .withApplicant(ApplicantRespondent.applicantRespondent()
                                                .withId(applicantId)
                                                .withMasterDefendantId(masterDefendantId)
                                                .build())
                                        .build(),
                                uk.gov.justice.listing.events.CourtApplication.courtApplication()
                                        .withId(randomUUID())
                                        .withRespondents(Arrays.asList(ApplicantRespondent.applicantRespondent()
                                                .withId(respondentId)
                                                .withMasterDefendantId(masterDefendantId)
                                                .build()))
                                        .build()
                        ))
                        .build())
                .build());

        final uk.gov.moj.cpp.listing.domain.RestrictCourtList restrictCourtList = uk.gov.moj.cpp.listing.domain.RestrictCourtList.restrictCourtList()
                .withHearingId(hearingId)
                .withDefendantIds(Arrays.asList(defendantId))
                .withCaseIds(emptyList())
                .withOffenceIds(emptyList())
                .withCourtApplicationApplicantIds(emptyList())
                .withCourtApplicatonIds(emptyList())
                .withCourtApplicatonRespondentIds(emptyList())
                .withCourtApplicationSubjectIds(emptyList())
                .withRestrictFromCourtList(true)
                .build();

        final List<Object> events = hearing.restrictDetailsFromCourt(hearingId, restrictCourtList)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        final CourtListRestricted event = (CourtListRestricted) events.get(0);
        assertThat(event.getCourtApplicationSubjectIds(), hasSize(1));
        assertThat(event.getCourtApplicationSubjectIds(), hasItem(subjectId));
        assertThat(event.getCourtApplicationApplicantIds(), hasSize(1));
        assertThat(event.getCourtApplicationApplicantIds(), hasItem(applicantId));
        assertThat(event.getCourtApplicationRespondentIds(), hasSize(1));
        assertThat(event.getCourtApplicationRespondentIds(), hasItem(respondentId));
    }

    // ─── CROWN allocation with courtScheduleIds and isDraft tests ────────

    @Test
    void shouldAllocateCrownHearingWhenAllHearingDaysHaveCourtScheduleIdsAndNoneAreDraft() {
        final UUID crownHearingId = randomUUID();
        final UUID crownCourtRoomId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(Arrays.asList(
                                HearingDay.hearingDay()
                                        .withCourtScheduleId(randomUUID())
                                        .withHearingDate(LocalDate.now().plusDays(5))
                                        .withIsDraft(false)
                                        .build()))
                        .withCourtRoomId(crownCourtRoomId)
                        .withStartDate(LocalDate.now().plusDays(5))
                        .withEndDate(LocalDate.now().plusDays(5))
                        .withEstimatedMinutes(240)
                        .withEstimatedDuration("240 minutes")
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(randomUUID())
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(randomUUID())
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(randomUUID())
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final Stream<Object> allocationStream = Stream.of(hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(), empty(), null)).flatMap(i -> i);
        final List<Object> allocationEvents = allocationStream.toList();

        assertThat(allocationEvents.size(), is(1));
        assertTrue(allocationEvents.get(0) instanceof HearingAllocatedForListingV2);
    }

    @Test
    void shouldEmitHearingAllocatedForListingV2WhenCrownHearingHasSingleDraftSession() {
        final UUID crownHearingId = randomUUID();
        final UUID crownCourtRoomId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(Arrays.asList(
                                HearingDay.hearingDay()
                                        .withCourtScheduleId(randomUUID())
                                        .withHearingDate(LocalDate.now().plusDays(5))
                                        .withIsDraft(true)  // draft session
                                        .build()))
                        .withCourtRoomId(crownCourtRoomId)
                        .withStartDate(LocalDate.now().plusDays(5))
                        .withEndDate(LocalDate.now().plusDays(5))
                        .withEstimatedMinutes(240)
                        .withEstimatedDuration("240 minutes")
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(randomUUID())
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(randomUUID())
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(randomUUID())
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final Stream<Object> allocationStream = Stream.of(hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(), empty(), null)).flatMap(i -> i);
        final List<Object> allocationEvents = allocationStream.toList();

        // Should NOT allocate because isDraft=true
        assertThat(allocationEvents.size(), is(0));
    }

    @Test
    void shouldEmitHearingAllocatedForListingV2WhenCrownMultiDayHearingHasOneDraftSession() {
        final UUID crownHearingId = randomUUID();
        final UUID crownCourtRoomId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(Arrays.asList(
                                HearingDay.hearingDay()
                                        .withCourtScheduleId(randomUUID())
                                        .withHearingDate(LocalDate.now().plusDays(5))
                                        .withIsDraft(false)
                                        .build(),
                                HearingDay.hearingDay()
                                        .withCourtScheduleId(randomUUID())
                                        .withHearingDate(LocalDate.now().plusDays(6))
                                        .withIsDraft(true)  // one day is draft
                                        .build()))
                        .withCourtRoomId(crownCourtRoomId)
                        .withStartDate(LocalDate.now().plusDays(5))
                        .withEndDate(LocalDate.now().plusDays(6))
                        .withEstimatedMinutes(720)
                        .withEstimatedDuration("720 minutes")
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(randomUUID())
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(randomUUID())
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(randomUUID())
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final Stream<Object> allocationStream = Stream.of(hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(), empty(), null)).flatMap(i -> i);
        final List<Object> allocationEvents = allocationStream.toList();

        // Should NOT allocate because one hearingDay has isDraft=true
        assertThat(allocationEvents.size(), is(0));
    }

    @Test
    void shouldNotAllocateCrownHearingWhenHearingDaysMissCourtScheduleIds() {
        final UUID crownHearingId = randomUUID();
        final UUID crownCourtRoomId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(Arrays.asList(
                                HearingDay.hearingDay()
                                        .withHearingDate(LocalDate.now().plusDays(5))
                                        .withIsDraft(false)
                                        .build()))  // no courtScheduleId — must NOT allocate
                        .withCourtRoomId(crownCourtRoomId)
                        .withStartDate(LocalDate.now().plusDays(5))
                        .withEndDate(LocalDate.now().plusDays(5))
                        .withEstimatedMinutes(240)
                        .withEstimatedDuration("240 minutes")
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(randomUUID())
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(randomUUID())
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(randomUUID())
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final Stream<Object> allocationStream = Stream.of(hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(), empty(), null)).flatMap(i -> i);
        final List<Object> allocationEvents = allocationStream.toList();

        // Crown hearings without courtScheduleIds must NOT allocate
        assertThat(allocationEvents.size(), is(0));
    }

    @Test
    void shouldNotAllocateCrownHearingWhenHearingDaysEmpty() {
        final UUID crownHearingId = randomUUID();
        final UUID crownCourtRoomId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(emptyList())
                        .withCourtRoomId(crownCourtRoomId)
                        .withStartDate(LocalDate.now().plusDays(5))
                        .withEndDate(LocalDate.now().plusDays(5))
                        .withEstimatedMinutes(240)
                        .withEstimatedDuration("240 minutes")
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(randomUUID())
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(randomUUID())
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(randomUUID())
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        final Stream<Object> allocationStream = Stream.of(hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(), empty(), null)).flatMap(i -> i);
        final List<Object> allocationEvents = allocationStream.toList();

        // Crown hearings with empty hearingDays must NOT allocate — no courtScheduleIds
        assertThat(allocationEvents.size(), is(0));
    }

    @Test
    void shouldEmitHearingAllocatedAndRescheduledWithAllocatedTrueWhenCrownHearingMovesFromDraftToNonDraftSession() {
        // Regression test for the CROWN reschedule allocation bug:
        // A hearing originally in a draft session (unallocated) is rescheduled onto a non-draft session.
        // After enrichment fixes the hearingDay to isDraft=false, the aggregate must:
        //   1. emit hearing-allocated-for-listing-v2 (allocation gate opens)
        //   2. emit HearingRescheduled with allocated=true (not the previous allocated=false)
        final UUID crownHearingId = randomUUID();
        final UUID crownCourtRoomId = randomUUID();
        final UUID oldDraftCourtScheduleId = randomUUID();
        final UUID newNonDraftCourtScheduleId = randomUUID();
        final LocalDate originalDate = LocalDate.now().plusDays(5);
        final LocalDate rescheduledDate = LocalDate.now().plusDays(10);

        // Step 1: set up the hearing in its original DRAFT / unallocated state
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(Arrays.asList(
                                HearingDay.hearingDay()
                                        .withCourtScheduleId(oldDraftCourtScheduleId)
                                        .withHearingDate(originalDate)
                                        .withDurationMinutes(240)
                                        .withIsDraft(true)  // old session is draft → gate closed
                                        .build()))
                        .withCourtRoomId(crownCourtRoomId)
                        .withStartDate(originalDate)
                        .withEndDate(originalDate)
                        .withEstimatedMinutes(240)
                        .withEstimatedDuration("240 minutes")
                        .withAllocated(false)
                        .withListedCases(Arrays.asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(randomUUID())
                                .withDefendants(Arrays.asList(Defendant.defendant()
                                        .withId(randomUUID())
                                        .withOffences(Arrays.asList(Offence.offence()
                                                .withId(randomUUID())
                                                .build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        // Confirm gate is closed in draft state (guard: existing behaviour preserved)
        final List<Object> preMigrationEvents = Stream.of(
                hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(), empty(), null))
                .flatMap(i -> i).toList();
        assertThat("isDraft=true must prevent allocation", preMigrationEvents.size(), is(0));

        // Step 2: simulate the enrichment layer having promoted the new non-draft id + isDraft=false
        hearing.apply(HearingDaysChangedForHearing.hearingDaysChangedForHearing()
                .withHearingId(crownHearingId)
                .withHearingDays(Arrays.asList(
                        HearingDay.hearingDay()
                                .withCourtScheduleId(newNonDraftCourtScheduleId)
                                .withHearingDate(rescheduledDate)
                                .withDurationMinutes(240)
                                .withIsDraft(false)  // new session is non-draft → gate opens
                                .build()))
                .build());

        // Step 3: applyAllocationRules must now emit hearing-allocated-for-listing-v2
        final List<Object> allocationEvents = Stream.of(
                hearing.applyAllocationRules(of(randomUUID()), true, true, emptyList(), empty(), null))
                .flatMap(i -> i).toList();
        assertThat("non-draft session must trigger allocation", allocationEvents.size(), is(1));
        assertTrue(allocationEvents.get(0) instanceof HearingAllocatedForListingV2,
                "expected HearingAllocatedForListingV2, got: " + allocationEvents.get(0).getClass().getSimpleName());

        // Step 4: apply the allocation event so aggregate knows it is now allocated
        hearing.apply((HearingAllocatedForListingV2) allocationEvents.get(0));

        // Step 5: applyRescheduledCheck with a StartDateChangedForHearing must emit HearingRescheduled
        // with allocated=true (not the buggy allocated=false)
        final StartDateChangedForHearing startDateChanged = StartDateChangedForHearing.startDateChangedForHearing()
                .withHearingId(crownHearingId)
                .withStartDate(rescheduledDate.toString())
                .build();
        final List<Object> rescheduledEvents = hearing.applyRescheduledCheck(Arrays.asList(startDateChanged)).toList();
        assertThat("applyRescheduledCheck must emit HearingRescheduled", rescheduledEvents.size(), is(1));
        assertTrue(rescheduledEvents.get(0) instanceof uk.gov.justice.listing.events.HearingRescheduled,
                "expected HearingRescheduled");
        final uk.gov.justice.listing.events.HearingRescheduled rescheduled =
                (uk.gov.justice.listing.events.HearingRescheduled) rescheduledEvents.get(0);
        assertThat("HearingRescheduled.allocated must be true after moving to non-draft session",
                rescheduled.getAllocated(), is(true));
    }

    // ─── CROWN vacate-trial slot payback tests ───────────────────────────

    @Test
    void shouldEmitAvailableSlotsForHearingFreedWhenVacatingCrownTrialWithCourtScheduleIds() {
        final UUID crownHearingId = randomUUID();
        final UUID vacatingTrialReasonId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(Arrays.asList(
                                HearingDay.hearingDay()
                                        .withCourtScheduleId(randomUUID())
                                        .withHearingDate(LocalDate.now().plusDays(5))
                                        .withIsDraft(false)
                                        .build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(5))
                        .withEndDate(LocalDate.now().plusDays(5))
                        .withEstimatedMinutes(240)
                        .withEstimatedDuration("240 minutes")
                        .build())
                .build());

        final Stream<Object> events = hearing.hearingVacateTrial(Optional.of(vacatingTrialReasonId));
        final List<Object> eventsList = events.toList();

        // Should emit both HearingTrialVacated + AvailableSlotsForHearingFreed
        assertThat(eventsList.size(), is(2));
        assertTrue(eventsList.stream().anyMatch(e -> e instanceof uk.gov.justice.listing.events.HearingTrialVacated));
        assertTrue(eventsList.stream().anyMatch(AvailableSlotsForHearingFreed.class::isInstance));
    }

    @Test
    void shouldEmitAvailableSlotsForHearingFreedWhenVacatingCrownTrial() {
        final UUID crownHearingId = randomUUID();
        final UUID vacatingTrialReasonId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(Arrays.asList(
                                HearingDay.hearingDay()
                                        .withHearingDate(LocalDate.now().plusDays(5))
                                        .build()))  // no courtScheduleId
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(5))
                        .withEstimatedMinutes(240)
                        .build())
                .build());

        final Stream<Object> events = hearing.hearingVacateTrial(Optional.of(vacatingTrialReasonId));
        final List<Object> eventsList = events.toList();

        // Should emit both HearingTrialVacated + AvailableSlotsForHearingFreed for Crown jurisdiction
        assertThat(eventsList.size(), is(2));
        assertTrue(eventsList.stream().anyMatch(e -> e instanceof uk.gov.justice.listing.events.HearingTrialVacated));
        assertTrue(eventsList.stream().anyMatch(AvailableSlotsForHearingFreed.class::isInstance));
    }

    @Test
    void shouldNotEmitAvailableSlotsForHearingFreedWhenVacatingCrownTrialWithoutReason() {
        final UUID crownHearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(Arrays.asList(
                                HearingDay.hearingDay()
                                        .withCourtScheduleId(randomUUID())
                                        .withHearingDate(LocalDate.now().plusDays(5))
                                        .build()))
                        .withCourtRoomId(randomUUID())
                        .withStartDate(LocalDate.now().plusDays(5))
                        .withEstimatedMinutes(240)
                        .build())
                .build());

        final Stream<Object> events = hearing.hearingVacateTrial(Optional.empty());  // no reason
        final List<Object> eventsList = events.toList();

        // Should only emit HearingTrialVacated (no slot freed because vacatingTrialReasonId is empty)
        assertThat(eventsList.size(), is(1));
        assertTrue(eventsList.get(0) instanceof uk.gov.justice.listing.events.HearingTrialVacated);
    }

    @Test
    void shouldRecalculateEstimatedMinutesWhenHearingDaysChanged() {
        final UUID crownHearingId = randomUUID();
        final UUID crownCourtRoomId = randomUUID();
        final UUID crownCourtCentreId = randomUUID();
        final ZonedDateTime startTime = ZonedDateTime.now().plusDays(5).withHour(9).withMinute(0);

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(singletonList(HearingDay.hearingDay()
                                .withCourtScheduleId(randomUUID())
                                .withHearingDate(LocalDate.now().plusDays(5))
                                .withStartTime(startTime)
                                .withDurationMinutes(20)
                                .withCourtRoomId(crownCourtRoomId)
                                .withCourtCentreId(crownCourtCentreId)
                                .build()))
                        .withCourtRoomId(crownCourtRoomId)
                        .withCourtCentreId(crownCourtCentreId)
                        .withStartDate(LocalDate.now().plusDays(5))
                        .withEndDate(LocalDate.now().plusDays(5))
                        .withEstimatedMinutes(20)
                        .build())
                .build());

        assertThat(hearing.getCurrentHearingEventState().getEstimatedMinutes(), is(20));

        hearing.apply(HearingDaysChangedForHearing.hearingDaysChangedForHearing()
                .withHearingId(crownHearingId)
                .withHearingDays(singletonList(HearingDay.hearingDay()
                        .withCourtScheduleId(randomUUID())
                        .withHearingDate(LocalDate.now().plusDays(5))
                        .withStartTime(startTime)
                        .withDurationMinutes(120)
                        .withCourtRoomId(crownCourtRoomId)
                        .withCourtCentreId(crownCourtCentreId)
                        .build()))
                .build());

        assertThat(hearing.getCurrentHearingEventState().getEstimatedMinutes(), is(120));
    }

    @Test
    void shouldSumEstimatedMinutesAcrossMultipleHearingDays() {
        final UUID crownHearingId = randomUUID();
        final UUID crownCourtRoomId = randomUUID();
        final UUID crownCourtCentreId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(singletonList(HearingDay.hearingDay()
                                .withCourtScheduleId(randomUUID())
                                .withHearingDate(LocalDate.now().plusDays(5))
                                .withDurationMinutes(20)
                                .build()))
                        .withCourtRoomId(crownCourtRoomId)
                        .withStartDate(LocalDate.now().plusDays(5))
                        .withEndDate(LocalDate.now().plusDays(5))
                        .withEstimatedMinutes(20)
                        .build())
                .build());

        final ZonedDateTime day1Start = ZonedDateTime.now().plusDays(5).withHour(9).withMinute(0);
        final ZonedDateTime day2Start = ZonedDateTime.now().plusDays(6).withHour(9).withMinute(0);
        hearing.apply(HearingDaysChangedForHearing.hearingDaysChangedForHearing()
                .withHearingId(crownHearingId)
                .withHearingDays(Arrays.asList(
                        HearingDay.hearingDay()
                                .withCourtScheduleId(randomUUID())
                                .withHearingDate(LocalDate.now().plusDays(5))
                                .withStartTime(day1Start)
                                .withDurationMinutes(360)
                                .withCourtRoomId(crownCourtRoomId)
                                .withCourtCentreId(crownCourtCentreId)
                                .build(),
                        HearingDay.hearingDay()
                                .withCourtScheduleId(randomUUID())
                                .withHearingDate(LocalDate.now().plusDays(6))
                                .withStartTime(day2Start)
                                .withDurationMinutes(180)
                                .withCourtRoomId(crownCourtRoomId)
                                .withCourtCentreId(crownCourtCentreId)
                                .build()))
                .build());

        assertThat(hearing.getCurrentHearingEventState().getEstimatedMinutes(), is(540));
    }

    @Test
    void shouldPreserveEstimatedMinutesWhenHearingDaysHaveNoDuration() {
        final UUID crownHearingId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(crownHearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                        .withHearingDays(singletonList(HearingDay.hearingDay()
                                .withHearingDate(LocalDate.now().plusDays(5))
                                .withDurationMinutes(30)
                                .build()))
                        .withStartDate(LocalDate.now().plusDays(5))
                        .withEstimatedMinutes(30)
                        .build())
                .build());

        hearing.apply(HearingDaysChangedForHearing.hearingDaysChangedForHearing()
                .withHearingId(crownHearingId)
                .withHearingDays(singletonList(HearingDay.hearingDay()
                        .withHearingDate(LocalDate.now().plusDays(5))
                        // no durationMinutes - mirrors a sequence-reset / courtScheduleId-only path
                        .build()))
                .build());

        // When no day carries a duration the sum is 0 — don't clobber the prior estimate.
        assertThat(hearing.getCurrentHearingEventState().getEstimatedMinutes(), is(30));
    }

    // SPRDT-807 defence in depth — onHearingListed must never leave this.estimatedMinutes as null/0/1.
    @Test
    void shouldCoerceNullEstimatedMinutesOnHearingListedToDefaultMin() {
        assertOnHearingListedCoerces(null, 20);
    }

    @Test
    void shouldCoerceZeroEstimatedMinutesOnHearingListedToDefaultMin() {
        assertOnHearingListedCoerces(0, 20);
    }

    @Test
    void shouldCoerceOneMinuteEstimatedMinutesOnHearingListedToDefaultMin() {
        assertOnHearingListedCoerces(1, 20);
    }

    @Test
    void shouldPreserveValidEstimatedMinutesOnHearingListed() {
        assertOnHearingListedCoerces(45, 45);
    }

    private void assertOnHearingListedCoerces(final Integer input, final int expected) {
        final UUID crownHearingId = randomUUID();
        final uk.gov.justice.listing.events.Hearing.Builder listedBuilder = uk.gov.justice.listing.events.Hearing.hearing()
                .withId(crownHearingId)
                .withType(uk.gov.justice.listing.events.Type.type().build())
                .withHearingLanguage(HearingLanguage.ENGLISH)
                .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.CROWN)
                .withHearingDays(emptyList())
                .withStartDate(LocalDate.now().plusDays(5));
        if (input != null) {
            listedBuilder.withEstimatedMinutes(input);
        }
        hearing.apply(HearingListed.hearingListed().withHearing(listedBuilder.build()).build());

        assertThat(hearing.getCurrentHearingEventState().getEstimatedMinutes(), is(expected));
    }

    // ---------- changeCourtRoomForMultidayHearing ----------

    private static final int CHANGE_ROOM_DAY_DURATION = 360;

    @Test
    void changeCourtRoom_emitsMergedDaySetWithOnlyChangedDaysAltered() {
        final UUID room1 = randomUUID();
        final UUID room2 = randomUUID();
        final UUID courtCentre1 = randomUUID();
        final LocalDate d1Date = now().plusDays(7);
        final LocalDate d2Date = now().plusDays(8);
        final LocalDate d3Date = now().plusDays(9);
        final List<HearingDay> original = applyThreeDayCrownAllocatedHearing(room1, courtCentre1, d1Date, d2Date, d3Date);
        final HearingDay originalD1 = original.get(0);

        final ZonedDateTime newStart2 = ZonedDateTime.of(d2Date, LocalTime.parse("11:00"), UTC);
        final ZonedDateTime newStart3 = ZonedDateTime.of(d3Date, LocalTime.parse("11:00"), UTC);
        final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays = List.of(
                changedDomainDay(d2Date, room2, courtCentre1, newStart2),
                changedDomainDay(d3Date, room2, courtCentre1, newStart3));
        final List<HearingDayCourtSchedule> schedules = List.of(
                new HearingDayCourtSchedule(randomUUID(), d2Date),
                new HearingDayCourtSchedule(randomUUID(), d3Date));

        final List<Object> events = hearing.changeCourtRoomForMultidayHearing(hearingId, changedDays, schedules, true)
                .collect(Collectors.toList());

        final HearingDaysChangedForHearing daysChanged = events.stream()
                .filter(HearingDaysChangedForHearing.class::isInstance)
                .map(HearingDaysChangedForHearing.class::cast)
                .findFirst().orElseThrow();
        assertThat(daysChanged.getHearingDays(), hasSize(3));

        final HearingDay emittedD1 = dayFor(daysChanged, d1Date);
        // Day 1 was not changed: every field must survive the merge byte-for-byte.
        assertThat(emittedD1.getCourtRoomId(), is(originalD1.getCourtRoomId()));
        assertThat(emittedD1.getCourtCentreId(), is(originalD1.getCourtCentreId()));
        assertThat(emittedD1.getCourtScheduleId(), is(originalD1.getCourtScheduleId()));
        assertThat(emittedD1.getStartTime(), is(originalD1.getStartTime()));
        assertThat(emittedD1.getEndTime(), is(originalD1.getEndTime()));
        assertThat(emittedD1.getDurationMinutes(), is(originalD1.getDurationMinutes()));
        assertThat(emittedD1.getSequence(), is(originalD1.getSequence()));
        assertThat(emittedD1.getHearingDate(), is(originalD1.getHearingDate()));
        assertThat(emittedD1.getIsCancelled(), is(originalD1.getIsCancelled()));
        assertThat(emittedD1.getIsDraft(), is(originalD1.getIsDraft()));
        assertThat(emittedD1, is(originalD1));

        final HearingDay emittedD2 = dayFor(daysChanged, d2Date);
        assertThat(emittedD2.getCourtRoomId(), is(room2));
        assertThat(emittedD2.getStartTime(), is(newStart2));
        final HearingDay emittedD3 = dayFor(daysChanged, d3Date);
        assertThat(emittedD3.getCourtRoomId(), is(room2));
        assertThat(emittedD3.getStartTime(), is(newStart3));
    }

    @Test
    void changeCourtRoom_magistratesHearing_emitsMergedDaysScheduleUpdatesAndAllocation() {
        final UUID room1 = randomUUID();
        final UUID room2 = randomUUID();
        final UUID courtCentre1 = randomUUID();
        final LocalDate d1Date = now().plusDays(7);
        final LocalDate d2Date = now().plusDays(8);
        final LocalDate d3Date = now().plusDays(9);
        final List<HearingDay> original = applyThreeDayAllocatedHearing(
                uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES, room1, courtCentre1, d1Date, d2Date, d3Date);

        final ZonedDateTime newStart2 = ZonedDateTime.of(d2Date, LocalTime.parse("10:00"), UTC);
        final UUID newScheduleD2 = randomUUID();
        final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays = List.of(
                changedDomainDay(d2Date, room2, courtCentre1, newStart2));
        final List<HearingDayCourtSchedule> schedules = List.of(new HearingDayCourtSchedule(newScheduleD2, d2Date));

        final List<Object> events = hearing.changeCourtRoomForMultidayHearing(hearingId, changedDays, schedules, true)
                .collect(Collectors.toList());

        final HearingDaysChangedForHearing daysChanged = events.stream()
                .filter(HearingDaysChangedForHearing.class::isInstance)
                .map(HearingDaysChangedForHearing.class::cast)
                .findFirst().orElseThrow();
        assertThat(daysChanged.getHearingDays(), hasSize(3));
        assertThat(dayFor(daysChanged, d1Date), is(original.get(0)));
        assertThat(dayFor(daysChanged, d2Date).getCourtRoomId(), is(room2));
        assertThat(dayFor(daysChanged, d2Date).getStartTime(), is(newStart2));
        assertThat(dayFor(daysChanged, d3Date), is(original.get(2)));

        final HearingDayCourtScheduleUpdated scheduleUpdated = events.stream()
                .filter(HearingDayCourtScheduleUpdated.class::isInstance)
                .map(HearingDayCourtScheduleUpdated.class::cast)
                .findFirst().orElseThrow();
        assertThat(scheduleUpdated.getHearingDayCourtSchedules(), hasSize(1));
        assertThat(scheduleUpdated.getHearingDayCourtSchedules().get(0).getHearingDate(), is(d2Date));
        assertThat(scheduleUpdated.getHearingDayCourtSchedules().get(0).getCourtScheduleId(), is(newScheduleD2));
        assertThat(events.stream().anyMatch(AllocatedHearingUpdatedForListingV2.class::isInstance), is(true));
    }

    @Test
    void changeCourtRoom_emitsAllocationEventsUsingAggregateCases() {
        final UUID room1 = randomUUID();
        final UUID room2 = randomUUID();
        final UUID courtCentre1 = randomUUID();
        final LocalDate d1Date = now().plusDays(7);
        final LocalDate d2Date = now().plusDays(8);
        final LocalDate d3Date = now().plusDays(9);
        applyThreeDayCrownAllocatedHearing(room1, courtCentre1, d1Date, d2Date, d3Date);

        final ZonedDateTime newStart2 = ZonedDateTime.of(d2Date, LocalTime.parse("11:00"), UTC);
        final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays = List.of(
                changedDomainDay(d2Date, room2, courtCentre1, newStart2));
        final List<HearingDayCourtSchedule> schedules = List.of(new HearingDayCourtSchedule(randomUUID(), d2Date));

        final List<Object> events = hearing.changeCourtRoomForMultidayHearing(hearingId, changedDays, schedules, true)
                .collect(Collectors.toList());

        final AllocatedHearingUpdatedForListingV2 allocation = events.stream()
                .filter(AllocatedHearingUpdatedForListingV2.class::isInstance)
                .map(AllocatedHearingUpdatedForListingV2.class::cast)
                .findFirst().orElseThrow();
        assertThat(allocation.getProsecutionCaseDefendantsOffenceIds(), is(notNullValue()));
        assertThat(allocation.getProsecutionCaseDefendantsOffenceIds().isEmpty(), is(false));
        assertThat(allocation.getProsecutionCaseDefendantsOffenceIds().get(0).getId(), is(changeRoomCaseId));
    }

    @Test
    void changeCourtRoom_emitsHearingDayCourtScheduleUpdatedForChangedDaysOnly() {
        final UUID room1 = randomUUID();
        final UUID room2 = randomUUID();
        final UUID courtCentre1 = randomUUID();
        final LocalDate d1Date = now().plusDays(7);
        final LocalDate d2Date = now().plusDays(8);
        final LocalDate d3Date = now().plusDays(9);
        applyThreeDayCrownAllocatedHearing(room1, courtCentre1, d1Date, d2Date, d3Date);

        final UUID sched2 = randomUUID();
        final UUID sched3 = randomUUID();
        final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays = List.of(
                changedDomainDay(d2Date, room2, courtCentre1, ZonedDateTime.of(d2Date, LocalTime.parse("11:00"), UTC)),
                changedDomainDay(d3Date, room2, courtCentre1, ZonedDateTime.of(d3Date, LocalTime.parse("11:00"), UTC)));
        final List<HearingDayCourtSchedule> schedules = List.of(
                new HearingDayCourtSchedule(sched2, d2Date),
                new HearingDayCourtSchedule(sched3, d3Date));

        final List<Object> events = hearing.changeCourtRoomForMultidayHearing(hearingId, changedDays, schedules, true)
                .collect(Collectors.toList());

        final HearingDayCourtScheduleUpdated scheduleUpdated = events.stream()
                .filter(HearingDayCourtScheduleUpdated.class::isInstance)
                .map(HearingDayCourtScheduleUpdated.class::cast)
                .findFirst().orElseThrow();
        assertThat(scheduleUpdated.getHearingDayCourtSchedules(), hasSize(2));
        assertThat(scheduleUpdated.getHearingDayCourtSchedules().stream().map(HearingDayCourtSchedule::getHearingDate).toList(),
                hasItems(d2Date, d3Date));
        assertThat(scheduleUpdated.getHearingDayCourtSchedules().stream().map(HearingDayCourtSchedule::getCourtScheduleId).toList(),
                hasItems(sched2, sched3));
    }

    @Test
    void changeCourtRoom_returnsEmptyWhenDuplicateOrDeleted() {
        final UUID room1 = randomUUID();
        final UUID room2 = randomUUID();
        final UUID courtCentre1 = randomUUID();
        final LocalDate d1Date = now().plusDays(7);
        final LocalDate d2Date = now().plusDays(8);
        final LocalDate d3Date = now().plusDays(9);
        applyThreeDayCrownAllocatedHearing(room1, courtCentre1, d1Date, d2Date, d3Date);
        hearing.apply(HearingMarkedAsDuplicate.hearingMarkedAsDuplicate().withHearingId(hearingId).build());

        final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays = List.of(
                changedDomainDay(d2Date, room2, courtCentre1, ZonedDateTime.of(d2Date, LocalTime.parse("11:00"), UTC)));
        final List<HearingDayCourtSchedule> schedules = List.of(new HearingDayCourtSchedule(randomUUID(), d2Date));

        final List<Object> events = hearing.changeCourtRoomForMultidayHearing(hearingId, changedDays, schedules, true)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
    }

    @Test
    void changeCourtRoom_returnsEmptyWhenDeleted() {
        final UUID room1 = randomUUID();
        final UUID room2 = randomUUID();
        final UUID courtCentre1 = randomUUID();
        final LocalDate d1Date = now().plusDays(7);
        final LocalDate d2Date = now().plusDays(8);
        final LocalDate d3Date = now().plusDays(9);
        applyThreeDayCrownAllocatedHearing(room1, courtCentre1, d1Date, d2Date, d3Date);
        hearing.apply(HearingDeleted.hearingDeleted().withHearingIdToBeDeleted(hearingId).build());

        final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays = List.of(
                changedDomainDay(d2Date, room2, courtCentre1, ZonedDateTime.of(d2Date, LocalTime.parse("11:00"), UTC)));
        final List<HearingDayCourtSchedule> schedules = List.of(new HearingDayCourtSchedule(randomUUID(), d2Date));

        final List<Object> events = hearing.changeCourtRoomForMultidayHearing(hearingId, changedDays, schedules, true)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
    }

    @Test
    void changeCourtRoom_duplicateDateInAggregateState_replacesOnlyTheNonCancelledDay() {
        final UUID room1 = randomUUID();
        final UUID room2 = randomUUID();
        final UUID courtCentre1 = randomUUID();
        final LocalDate d1Date = now().plusDays(7);
        final LocalDate d2Date = now().plusDays(8);
        final List<HearingDay> original = applyThreeDayCrownAllocatedHearing(room1, courtCentre1, d1Date, d2Date, d2Date.plusDays(1));
        final HearingDay originalD1 = original.get(0);

        // Simulate aggregate state holding TWO days on d2Date: the active day (originalD2, startTime 09:30)
        // plus a cancelled sibling at a different startTime (e.g. a cancelled day + its re-listed replacement --
        // the aggregate keys by startTime, not date, precisely to tolerate this).
        final HearingDay activeD2 = HearingDay.hearingDay()
                .withHearingDate(d2Date)
                .withStartTime(ZonedDateTime.of(d2Date, LocalTime.parse("09:30"), UTC))
                .withEndTime(ZonedDateTime.of(d2Date, LocalTime.parse("15:30"), UTC))
                .withDurationMinutes(CHANGE_ROOM_DAY_DURATION)
                .withSequence(2)
                .withCourtScheduleId(randomUUID())
                .withCourtCentreId(courtCentre1)
                .withCourtRoomId(room1)
                .withIsCancelled(false)
                .withIsDraft(false)
                .build();
        final HearingDay cancelledD2Sibling = HearingDay.hearingDay()
                .withHearingDate(d2Date)
                .withStartTime(ZonedDateTime.of(d2Date, LocalTime.parse("13:00"), UTC))
                .withEndTime(ZonedDateTime.of(d2Date, LocalTime.parse("19:00"), UTC))
                .withDurationMinutes(CHANGE_ROOM_DAY_DURATION)
                .withSequence(99)
                .withCourtScheduleId(randomUUID())
                .withCourtCentreId(courtCentre1)
                .withCourtRoomId(room1)
                .withIsCancelled(true)
                .withIsDraft(false)
                .build();
        hearing.apply(HearingDaysChangedForHearing.hearingDaysChangedForHearing()
                .withHearingId(hearingId)
                .withHearingDays(List.of(original.get(0), activeD2, cancelledD2Sibling))
                .build());

        final ZonedDateTime newStart2 = ZonedDateTime.of(d2Date, LocalTime.parse("11:00"), UTC);
        final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays = List.of(
                changedDomainDay(d2Date, room2, courtCentre1, newStart2));
        final List<HearingDayCourtSchedule> schedules = List.of(new HearingDayCourtSchedule(randomUUID(), d2Date));

        final List<Object> events = hearing.changeCourtRoomForMultidayHearing(hearingId, changedDays, schedules, true)
                .collect(Collectors.toList());

        final HearingDaysChangedForHearing daysChanged = events.stream()
                .filter(HearingDaysChangedForHearing.class::isInstance)
                .map(HearingDaysChangedForHearing.class::cast)
                .findFirst().orElseThrow();
        // Exactly 3 rows: d1 verbatim, the ACTIVE d2 replaced by the changed day, the CANCELLED d2 sibling
        // passed through verbatim. No duplication of the changed row, no dropped sibling.
        assertThat(daysChanged.getHearingDays(), hasSize(3));

        final HearingDay emittedD1 = dayFor(daysChanged, d1Date);
        assertThat(emittedD1, is(originalD1));

        final long changedRoomRows = daysChanged.getHearingDays().stream()
                .filter(day -> d2Date.equals(day.getHearingDate()) && room2.equals(day.getCourtRoomId()))
                .count();
        assertThat(changedRoomRows, is(1L));

        final HearingDay emittedCancelledSibling = daysChanged.getHearingDays().stream()
                .filter(day -> d2Date.equals(day.getHearingDate()) && !room2.equals(day.getCourtRoomId()))
                .findFirst().orElseThrow();
        assertThat(emittedCancelledSibling.getStartTime(), is(cancelledD2Sibling.getStartTime()));
        assertThat(emittedCancelledSibling.getEndTime(), is(cancelledD2Sibling.getEndTime()));
        assertThat(emittedCancelledSibling.getCourtRoomId(), is(cancelledD2Sibling.getCourtRoomId()));
        assertThat(emittedCancelledSibling.getCourtCentreId(), is(cancelledD2Sibling.getCourtCentreId()));
        assertThat(emittedCancelledSibling.getCourtScheduleId(), is(cancelledD2Sibling.getCourtScheduleId()));
        assertThat(emittedCancelledSibling.getDurationMinutes(), is(cancelledD2Sibling.getDurationMinutes()));
        assertThat(emittedCancelledSibling.getSequence(), is(cancelledD2Sibling.getSequence()));
        assertThat(emittedCancelledSibling.getIsCancelled(), is(cancelledD2Sibling.getIsCancelled()));
        assertThat(emittedCancelledSibling.getIsDraft(), is(cancelledD2Sibling.getIsDraft()));
    }

    @Test
    void changeCourtRoom_realDay_updatesHearingDayWithoutBookingAndPersistsNonDefaultDay() {
        final UUID room1 = randomUUID();
        final UUID room2 = randomUUID();
        final UUID courtCentre1 = randomUUID();
        final LocalDate d1Date = now().plusDays(7);
        final LocalDate d2Date = now().plusDays(8);
        final LocalDate d3Date = now().plusDays(9);
        final List<HearingDay> original = applyThreeDayCrownAllocatedHearing(room1, courtCentre1, d1Date, d2Date, d3Date);
        final HearingDay originalD2 = original.get(1);

        // A real day (virtual false) carried only in the nonDefaultDays list, with no virtual days at all.
        final ZonedDateTime realStart = ZonedDateTime.of(d2Date, LocalTime.parse("11:00"), UTC);
        final List<NonDefaultDay> realDays = List.of(NonDefaultDay.nonDefaultDay()
                .withStartTime(realStart)
                .withDuration(of(CHANGE_ROOM_DAY_DURATION))
                .withCourtCentreId(of(courtCentre1.toString()))
                .withRoomId(of(room2.toString()))
                .withCourtScheduleId(of(originalD2.getCourtScheduleId().toString()))
                .withVirtual(of(false))
                .build());

        final List<Object> events = hearing.changeCourtRoomForMultidayHearing(
                hearingId, List.of(), List.of(), realDays, true)
                .collect(Collectors.toList());

        // Persisted as a nonDefaultDay ...
        final uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing assigned = events.stream()
                .filter(uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing.class::isInstance)
                .map(uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing.class::cast)
                .findFirst().orElseThrow();
        assertThat(assigned.getNonDefaultDays(), hasSize(1));
        assertThat(assigned.getNonDefaultDays().get(0).getRoomId(), is(room2.toString()));
        assertThat(assigned.getNonDefaultDays().get(0).getStartTime(), is(realStart));

        // ... AND the hearing day for that date moves to the new room WITHOUT a booking:
        // courtScheduleId is preserved (no courtscheduler interaction), isDraft is preserved.
        final HearingDaysChangedForHearing daysChanged = events.stream()
                .filter(HearingDaysChangedForHearing.class::isInstance)
                .map(HearingDaysChangedForHearing.class::cast)
                .findFirst().orElseThrow();
        final HearingDay emittedD2 = dayFor(daysChanged, d2Date);
        assertThat(emittedD2.getCourtRoomId(), is(room2));
        assertThat(emittedD2.getStartTime(), is(realStart));
        assertThat(emittedD2.getCourtScheduleId(), is(originalD2.getCourtScheduleId()));
        assertThat(emittedD2.getIsDraft(), is(originalD2.getIsDraft()));
        assertThat(emittedD2.getIsCancelled(), is(originalD2.getIsCancelled()));
        // Untouched days are verbatim.
        assertThat(dayFor(daysChanged, d1Date), is(original.get(0)));
        assertThat(dayFor(daysChanged, d3Date), is(original.get(2)));

        // No schedules changed -> no HearingDayCourtScheduleUpdated event.
        assertThat(events.stream().anyMatch(HearingDayCourtScheduleUpdated.class::isInstance), is(false));
    }

    @Test
    void changeCourtRoom_mixed_virtualAndRealDaysBothMoveRoom_realKeepsSchedule() {
        final UUID room1 = randomUUID();
        final UUID room2 = randomUUID();
        final UUID room3 = randomUUID();
        final UUID courtCentre1 = randomUUID();
        final LocalDate d1Date = now().plusDays(7);
        final LocalDate d2Date = now().plusDays(8);
        final LocalDate d3Date = now().plusDays(9);
        final List<HearingDay> original = applyThreeDayCrownAllocatedHearing(room1, courtCentre1, d1Date, d2Date, d3Date);
        final HearingDay originalD2 = original.get(1);
        final HearingDay originalD3 = original.get(2);

        // d2 is a VIRTUAL day (already booked by COMMAND_API) -> moves to room2 with the NEW schedule id.
        final UUID newScheduleD2 = randomUUID();
        final ZonedDateTime virtualStart = ZonedDateTime.of(d2Date, LocalTime.parse("11:00"), UTC);
        final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays = List.of(
                changedDomainDayWithSchedule(d2Date, room2, courtCentre1, virtualStart, newScheduleD2));
        final List<HearingDayCourtSchedule> schedules = List.of(new HearingDayCourtSchedule(newScheduleD2, d2Date));

        // d3 is a REAL day -> moves to room3, keeps its existing schedule id, and persists as a nonDefaultDay.
        final ZonedDateTime realStart = ZonedDateTime.of(d3Date, LocalTime.parse("11:00"), UTC);
        final List<NonDefaultDay> realDays = List.of(NonDefaultDay.nonDefaultDay()
                .withStartTime(realStart)
                .withDuration(of(CHANGE_ROOM_DAY_DURATION))
                .withCourtCentreId(of(courtCentre1.toString()))
                .withRoomId(of(room3.toString()))
                .withCourtScheduleId(of(originalD3.getCourtScheduleId().toString()))
                .withVirtual(of(false))
                .build());

        final List<Object> events = hearing.changeCourtRoomForMultidayHearing(
                hearingId, changedDays, schedules, realDays, true)
                .collect(Collectors.toList());

        final HearingDaysChangedForHearing daysChanged = events.stream()
                .filter(HearingDaysChangedForHearing.class::isInstance)
                .map(HearingDaysChangedForHearing.class::cast)
                .findFirst().orElseThrow();
        // BOTH submitted days moved room; d1 untouched.
        final HearingDay emittedD2 = dayFor(daysChanged, d2Date);
        assertThat(emittedD2.getCourtRoomId(), is(room2));
        assertThat(emittedD2.getCourtScheduleId(), is(newScheduleD2));
        assertThat(emittedD2.getIsDraft(), is(originalD2.getIsDraft()));
        final HearingDay emittedD3 = dayFor(daysChanged, d3Date);
        assertThat(emittedD3.getCourtRoomId(), is(room3));
        assertThat(emittedD3.getCourtScheduleId(), is(originalD3.getCourtScheduleId()));
        assertThat(emittedD3.getIsDraft(), is(originalD3.getIsDraft()));
        assertThat(dayFor(daysChanged, d1Date), is(original.get(0)));

        // The real day also lands in the nonDefaultDays projection.
        final uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing assigned = events.stream()
                .filter(uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing.class::isInstance)
                .map(uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing.class::cast)
                .findFirst().orElseThrow();
        assertThat(assigned.getNonDefaultDays(), hasSize(1));
        assertThat(assigned.getNonDefaultDays().get(0).getRoomId(), is(room3.toString()));

        // Only the VIRTUAL day's schedule changed.
        final HearingDayCourtScheduleUpdated scheduleUpdated = events.stream()
                .filter(HearingDayCourtScheduleUpdated.class::isInstance)
                .map(HearingDayCourtScheduleUpdated.class::cast)
                .findFirst().orElseThrow();
        assertThat(scheduleUpdated.getHearingDayCourtSchedules(), hasSize(1));
        assertThat(scheduleUpdated.getHearingDayCourtSchedules().get(0).getCourtScheduleId(), is(newScheduleD2));
    }

    /**
     * SPRDT-1225: a REAL day whose courtScheduleId changed is rebooked by COMMAND_API and arrives in
     * BOTH lists - pre-booked in changedDays (new schedule + session isDraft) and in
     * changedNonDefaultDays (nonDefaultDay persistence). The aggregate must apply the hearing-day
     * change exactly ONCE, preferring the pre-booked entry, and raise the schedule update.
     */
    @Test
    void changeCourtRoom_rebookedRealDay_inBothLists_appliedOnceWithNewSchedule() {
        final UUID room1 = randomUUID();
        final UUID room2 = randomUUID();
        final UUID courtCentre1 = randomUUID();
        final LocalDate d1Date = now().plusDays(7);
        final LocalDate d2Date = now().plusDays(8);
        final LocalDate d3Date = now().plusDays(9);
        final List<HearingDay> original = applyThreeDayCrownAllocatedHearing(room1, courtCentre1, d1Date, d2Date, d3Date);

        // d2 is a REAL day moving to room2 on a DIFFERENT session: COMMAND_API rebooked it, so the
        // pre-booked changedDays entry carries the NEW courtScheduleId + the booked session's isDraft,
        // while the same day also travels as a nonDefaultDay for persistence.
        final UUID newScheduleD2 = randomUUID();
        final ZonedDateTime realStart = ZonedDateTime.of(d2Date, LocalTime.parse("11:00"), UTC);
        final List<uk.gov.moj.cpp.listing.domain.HearingDay> changedDays = List.of(
                uk.gov.moj.cpp.listing.domain.HearingDay.hearingDay()
                        .withHearingDate(d2Date)
                        .withStartTime(realStart)
                        .withEndTime(realStart.plusMinutes(CHANGE_ROOM_DAY_DURATION))
                        .withDurationMinutes(CHANGE_ROOM_DAY_DURATION)
                        .withCourtCentreId(of(courtCentre1))
                        .withCourtRoomId(of(room2))
                        .withCourtScheduleId(of(newScheduleD2))
                        .withIsDraft(of(false))
                        .build());
        final List<HearingDayCourtSchedule> schedules = List.of(new HearingDayCourtSchedule(newScheduleD2, d2Date));
        final List<NonDefaultDay> realDays = List.of(NonDefaultDay.nonDefaultDay()
                .withStartTime(realStart)
                .withDuration(of(CHANGE_ROOM_DAY_DURATION))
                .withCourtCentreId(of(courtCentre1.toString()))
                .withRoomId(of(room2.toString()))
                .withCourtScheduleId(of(newScheduleD2.toString()))
                .withVirtual(of(false))
                .build());

        final List<Object> events = hearing.changeCourtRoomForMultidayHearing(
                hearingId, changedDays, schedules, realDays, true)
                .collect(Collectors.toList());

        // The hearing-day change is applied exactly once (no duplicate day for d2's date) and carries
        // the NEW schedule, the new room, and the real day's custom start time.
        final HearingDaysChangedForHearing daysChanged = events.stream()
                .filter(HearingDaysChangedForHearing.class::isInstance)
                .map(HearingDaysChangedForHearing.class::cast)
                .findFirst().orElseThrow();
        assertThat(daysChanged.getHearingDays(), hasSize(3));
        final HearingDay emittedD2 = dayFor(daysChanged, d2Date);
        assertThat(emittedD2.getCourtRoomId(), is(room2));
        assertThat(emittedD2.getCourtScheduleId(), is(newScheduleD2));
        assertThat(emittedD2.getStartTime(), is(realStart));
        assertThat(dayFor(daysChanged, d1Date), is(original.get(0)));
        assertThat(dayFor(daysChanged, d3Date), is(original.get(2)));

        // The day still persists as a nonDefaultDay carrying the new room and NEW schedule.
        final uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing assigned = events.stream()
                .filter(uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing.class::isInstance)
                .map(uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing.class::cast)
                .findFirst().orElseThrow();
        assertThat(assigned.getNonDefaultDays(), hasSize(1));
        assertThat(assigned.getNonDefaultDays().get(0).getRoomId(), is(room2.toString()));
        assertThat(assigned.getNonDefaultDays().get(0).getCourtScheduleId(), is(newScheduleD2.toString()));

        // The rebooked real day's schedule update fires downstream.
        final HearingDayCourtScheduleUpdated scheduleUpdated = events.stream()
                .filter(HearingDayCourtScheduleUpdated.class::isInstance)
                .map(HearingDayCourtScheduleUpdated.class::cast)
                .findFirst().orElseThrow();
        assertThat(scheduleUpdated.getHearingDayCourtSchedules(), hasSize(1));
        assertThat(scheduleUpdated.getHearingDayCourtSchedules().get(0).getCourtScheduleId(), is(newScheduleD2));
    }

    @Test
    void changeCourtRoom_mergePreservesExistingNonDefaultDayFields() {
        final UUID room1 = randomUUID();
        final UUID room2 = randomUUID();
        final UUID courtCentre1 = randomUUID();
        final LocalDate d1Date = now().plusDays(7);
        final LocalDate d2Date = now().plusDays(8);
        final LocalDate d3Date = now().plusDays(9);
        applyThreeDayCrownAllocatedHearing(room1, courtCentre1, d1Date, d2Date, d3Date);

        // The aggregate already holds a nonDefaultDay on d2 carrying legacy/extra fields.
        final ZonedDateTime existingStart = ZonedDateTime.of(d2Date, LocalTime.parse("09:30"), UTC);
        hearing.apply(uk.gov.justice.listing.events.NonDefaultDaysAssignedToHearing.nonDefaultDaysAssignedToHearing()
                .withHearingId(hearingId)
                .withIsPublicEvent(false)
                .withNonDefaultDays(List.of(uk.gov.justice.listing.events.NonDefaultDay.nonDefaultDay()
                        .withStartTime(existingStart)
                        .withDuration(CHANGE_ROOM_DAY_DURATION)
                        .withOucode("B01LY00")
                        .withSession("AM")
                        .withCourtRoomId(772)
                        .withCourtCentreId(courtCentre1.toString())
                        .withRoomId(room1.toString())
                        .withCourtScheduleId(randomUUID().toString())
                        .build()))
                .build());

        // The change moves d2 to room2 (real day).
        final ZonedDateTime realStart = ZonedDateTime.of(d2Date, LocalTime.parse("11:00"), UTC);
        final UUID keptSchedule = randomUUID();
        final List<NonDefaultDay> realDays = List.of(NonDefaultDay.nonDefaultDay()
                .withStartTime(realStart)
                .withDuration(of(CHANGE_ROOM_DAY_DURATION))
                .withCourtCentreId(of(courtCentre1.toString()))
                .withRoomId(of(room2.toString()))
                .withCourtScheduleId(of(keptSchedule.toString()))
                .withVirtual(of(false))
                .build());

        final List<Object> events = hearing.changeCourtRoomForMultidayHearing(
                hearingId, List.of(), List.of(), realDays, true)
                .collect(Collectors.toList());

        final NonDefaultDaysChangedForHearing changed = events.stream()
                .filter(NonDefaultDaysChangedForHearing.class::isInstance)
                .map(NonDefaultDaysChangedForHearing.class::cast)
                .findFirst().orElseThrow();
        assertThat(changed.getNonDefaultDays(), hasSize(1));
        final uk.gov.justice.listing.events.NonDefaultDay merged = changed.getNonDefaultDays().get(0);
        // Changed fields take the new values...
        assertThat(merged.getRoomId(), is(room2.toString()));
        assertThat(merged.getStartTime(), is(realStart));
        assertThat(merged.getCourtScheduleId(), is(keptSchedule.toString()));
        // ...while fields the change does not own are PRESERVED from the existing record...
        assertThat(merged.getOucode(), is("B01LY00"));
        assertThat(merged.getSession(), is("AM"));
        // ...EXCEPT the legacy integer courtRoomId: it identifies the OLD room, so a room change
        // must drop it rather than persist a stale reference.
        assertThat(merged.getCourtRoomId(), is(nullValue()));
    }

    private UUID changeRoomCaseId;

    private List<HearingDay> applyThreeDayCrownAllocatedHearing(final UUID room1, final UUID courtCentre1,
            final LocalDate d1Date, final LocalDate d2Date, final LocalDate d3Date) {
        return applyThreeDayAllocatedHearing(CROWN, room1, courtCentre1, d1Date, d2Date, d3Date);
    }

    private List<HearingDay> applyThreeDayAllocatedHearing(final uk.gov.justice.core.courts.JurisdictionType jurisdictionType,
            final UUID room1, final UUID courtCentre1,
            final LocalDate d1Date, final LocalDate d2Date, final LocalDate d3Date) {
        final HearingDay d1 = crownHearingDay(d1Date, room1, courtCentre1, randomUUID(), 1);
        final HearingDay d2 = crownHearingDay(d2Date, room1, courtCentre1, randomUUID(), 2);
        final HearingDay d3 = crownHearingDay(d3Date, room1, courtCentre1, randomUUID(), 3);

        changeRoomCaseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(jurisdictionType)
                        .withCourtRoomId(room1)
                        .withCourtCentreId(courtCentre1)
                        .withStartDate(d1Date)
                        .withEndDate(d3Date)
                        .withEstimatedMinutes(30)
                        .withEstimatedDuration("30 minutes")
                        .withHearingDays(List.of(d1, d2, d3))
                        .withListedCases(List.of(uk.gov.justice.listing.events.ListedCase.listedCase()
                                .withId(changeRoomCaseId)
                                .withDefendants(List.of(Defendant.defendant()
                                        .withId(defendantId)
                                        .withOffences(List.of(Offence.offence().withId(offenceId).build()))
                                        .build()))
                                .build()))
                        .build())
                .build());

        // A courtroom change targets an already-allocated hearing, so allocate it (isAllocated() -> true)
        // which makes the subsequent allocation emit the AllocatedHearingUpdatedForListingV2 variant.
        hearing.apply(HearingAllocatedForListingV2.hearingAllocatedForListingV2()
                .withHearingId(hearingId)
                .withCourtRoomId(room1)
                .withProsecutionCaseDefendantsOffenceIds(List.of(
                        ProsecutionCaseDefendantOffenceIdsV2.prosecutionCaseDefendantOffenceIdsV2()
                                .withId(changeRoomCaseId)
                                .withDefendants(List.of(DefendantOffenceIdsV2.defendantOffenceIdsV2()
                                        .withId(defendantId)
                                        .withOffenceIds(List.of(OffenceIds.offenceIds().withId(offenceId).build()))
                                        .build()))
                                .build()))
                .build());

        return List.of(d1, d2, d3);
    }

    private HearingDay crownHearingDay(final LocalDate date, final UUID room, final UUID courtCentre,
            final UUID courtScheduleId, final int sequence) {
        final ZonedDateTime start = ZonedDateTime.of(date, LocalTime.parse("09:30"), UTC);
        return HearingDay.hearingDay()
                .withHearingDate(date)
                .withStartTime(start)
                .withEndTime(start.plusMinutes(CHANGE_ROOM_DAY_DURATION))
                .withDurationMinutes(CHANGE_ROOM_DAY_DURATION)
                .withSequence(sequence)
                .withCourtScheduleId(courtScheduleId)
                .withCourtCentreId(courtCentre)
                .withCourtRoomId(room)
                .withIsCancelled(false)
                .withIsDraft(false)
                .build();
    }

    private uk.gov.moj.cpp.listing.domain.HearingDay changedDomainDay(final LocalDate date, final UUID room2,
            final UUID courtCentre, final ZonedDateTime start) {
        return uk.gov.moj.cpp.listing.domain.HearingDay.hearingDay()
                .withHearingDate(date)
                .withStartTime(start)
                .withEndTime(start.plusMinutes(CHANGE_ROOM_DAY_DURATION))
                .withDurationMinutes(CHANGE_ROOM_DAY_DURATION)
                .withCourtCentreId(of(courtCentre))
                .withCourtRoomId(of(room2))
                .build();
    }

    /** A virtual changed day as the enriched handler now builds it - carrying the NEW courtScheduleId. */
    private uk.gov.moj.cpp.listing.domain.HearingDay changedDomainDayWithSchedule(final LocalDate date, final UUID room2,
            final UUID courtCentre, final ZonedDateTime start, final UUID newCourtScheduleId) {
        return uk.gov.moj.cpp.listing.domain.HearingDay.hearingDay()
                .withHearingDate(date)
                .withStartTime(start)
                .withEndTime(start.plusMinutes(CHANGE_ROOM_DAY_DURATION))
                .withDurationMinutes(CHANGE_ROOM_DAY_DURATION)
                .withCourtCentreId(of(courtCentre))
                .withCourtRoomId(of(room2))
                .withCourtScheduleId(of(newCourtScheduleId))
                .build();
    }

    private static HearingDay dayFor(final HearingDaysChangedForHearing event, final LocalDate date) {
        return event.getHearingDays().stream()
                .filter(day -> date.equals(day.getHearingDate()))
                .findFirst().orElseThrow();
    }

    @Test
    void shouldEnrichAllCourtApplicationIdsInHearingWhenCaseIsRestricted() {
        final UUID caseId = randomUUID();
        final UUID linkedApplicationId = randomUUID();
        final UUID unlinkedApplicationId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId), asList(
                courtApplicationLinkedTo(linkedApplicationId, asList(caseId)),
                courtApplicationLinkedTo(unlinkedApplicationId, null)));

        final CourtListRestricted event = restrictCaseFromCourtList(caseId, emptyList(), true);

        assertThat(event.getCaseIds(), hasItem(caseId));
        assertThat(event.getCourtApplicationIds(), hasSize(2));
        assertThat(event.getCourtApplicationIds(), hasItems(linkedApplicationId, unlinkedApplicationId));
        assertThat(event.getRestrictCourtList(), is(true));
    }

    @Test
    void shouldNotEnrichCourtApplicationIdsWhenHearingHasNoApplications() {
        final UUID caseId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId), new ArrayList<>());

        final CourtListRestricted event = restrictCaseFromCourtList(caseId, emptyList(), true);

        assertThat(event.getCourtApplicationIds(), hasSize(0));
    }

    @Test
    void shouldNotDuplicateCourtApplicationIdWhenAlreadyRequested() {
        final UUID caseId = randomUUID();
        final UUID applicationId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId), asList(courtApplicationLinkedTo(applicationId, asList(caseId))));

        final CourtListRestricted event = restrictCaseFromCourtList(caseId, asList(applicationId), true);

        assertThat(event.getCourtApplicationIds(), hasSize(1));
        assertThat(event.getCourtApplicationIds(), hasItem(applicationId));
    }

    @Test
    void shouldEnrichAllCourtApplicationIdsWhenOnlyRestrictedCaseIsUnrestricted() {
        final UUID caseId = randomUUID();
        final UUID applicationId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId), asList(courtApplicationLinkedTo(applicationId, null)));
        restrictCaseFromCourtList(caseId, emptyList(), true);

        final CourtListRestricted event = restrictCaseFromCourtList(caseId, emptyList(), false);

        assertThat(event.getCourtApplicationIds(), hasItem(applicationId));
        assertThat(event.getRestrictCourtList(), is(false));
    }

    @Test
    void shouldNotUnrestrictCourtApplicationsWhileAnotherCaseInHearingIsRestricted() {
        final UUID caseId = randomUUID();
        final UUID otherCaseId = randomUUID();
        final UUID applicationId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId, otherCaseId), asList(courtApplicationLinkedTo(applicationId, asList(caseId))));
        restrictCaseFromCourtList(caseId, emptyList(), true);
        restrictCaseFromCourtList(otherCaseId, emptyList(), true);

        final CourtListRestricted firstUnrestrict = restrictCaseFromCourtList(caseId, emptyList(), false);
        assertThat(firstUnrestrict.getCourtApplicationIds(), hasSize(0));

        final CourtListRestricted lastUnrestrict = restrictCaseFromCourtList(otherCaseId, emptyList(), false);
        assertThat(lastUnrestrict.getCourtApplicationIds(), hasItem(applicationId));
    }

    @Test
    void shouldRestrictCourtApplicationAddedAfterCaseInHearingWasRestricted() {
        final UUID caseId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId), new ArrayList<>());
        restrictCaseFromCourtList(caseId, emptyList(), true);
        final CourtApplication courtApplication = courtApplicationLinkedToCases(asList(randomUUID()));

        final List<Object> events = hearing.addCourtApplication(hearingId, courtApplication).collect(Collectors.toList());

        assertThat(events, hasSize(2));
        assertThat(events.get(0), CoreMatchers.instanceOf(CourtApplicationAddedForHearing.class));
        assertThat(events.get(1), CoreMatchers.instanceOf(CourtListRestricted.class));
        final CourtListRestricted courtListRestricted = (CourtListRestricted) events.get(1);
        assertThat(courtListRestricted.getHearingId(), is(hearingId));
        assertThat(courtListRestricted.getRestrictCourtList(), is(true));
        assertThat(courtListRestricted.getCourtApplicationIds(), hasSize(1));
        assertThat(courtListRestricted.getCourtApplicationIds(), hasItem(courtApplication.getId()));
        assertThat(courtListRestricted.getCaseIds(), is(nullValue()));
    }

    @Test
    void shouldNotRestrictCourtApplicationAddedWhenNoCaseInHearingIsRestricted() {
        final UUID caseId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId), new ArrayList<>());
        restrictCaseFromCourtList(caseId, emptyList(), true);
        restrictCaseFromCourtList(caseId, emptyList(), false);

        final List<Object> events = hearing.addCourtApplication(hearingId, courtApplicationLinkedToCases(asList(caseId)))
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(CourtApplicationAddedForHearing.class));
    }

    @Test
    void shouldNotRestrictCourtApplicationAddedAfterRestrictedCaseWasEjected() {
        final UUID caseId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId), new ArrayList<>());
        restrictCaseFromCourtList(caseId, emptyList(), true);
        hearing.ejectCase(hearingId, caseId, "removal reason").collect(Collectors.toList());

        final List<Object> events = hearing.addCourtApplication(hearingId, courtApplicationLinkedToCases(asList(caseId)))
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(CourtApplicationAddedForHearing.class));
    }

    @Test
    void shouldUnrestrictCourtApplicationsWhenOtherRestrictedCaseInHearingWasEjected() {
        final UUID caseId = randomUUID();
        final UUID ejectedCaseId = randomUUID();
        final UUID applicationId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId, ejectedCaseId), asList(courtApplicationLinkedTo(applicationId, asList(caseId))));
        restrictCaseFromCourtList(caseId, emptyList(), true);
        restrictCaseFromCourtList(ejectedCaseId, emptyList(), true);
        hearing.ejectCase(hearingId, ejectedCaseId, "removal reason").collect(Collectors.toList());

        final CourtListRestricted unrestrict = restrictCaseFromCourtList(caseId, emptyList(), false);

        assertThat(unrestrict.getCourtApplicationIds(), hasItem(applicationId));
    }

    @Test
    void shouldNotUnrestrictDirectlyRestrictedCourtApplicationWhenCaseIsUnrestricted() {
        final UUID caseId = randomUUID();
        final UUID directlyRestrictedApplicationId = randomUUID();
        final UUID otherApplicationId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId), asList(
                courtApplicationLinkedTo(directlyRestrictedApplicationId, null),
                courtApplicationLinkedTo(otherApplicationId, null)));
        restrictCourtApplicationFromCourtList(directlyRestrictedApplicationId, true);
        restrictCaseFromCourtList(caseId, emptyList(), true);

        final CourtListRestricted event = restrictCaseFromCourtList(caseId, emptyList(), false);

        assertThat(event.getRestrictCourtList(), is(false));
        assertThat(event.getCourtApplicationIds(), hasSize(1));
        assertThat(event.getCourtApplicationIds(), hasItem(otherApplicationId));
    }

    @Test
    void shouldNotUnrestrictDirectlyRestrictedApplicationWhenCaseAddedLaterIsUnrestricted() {
        final UUID applicationId = randomUUID();
        listHearingWithCasesAndApplications(emptyList(), asList(courtApplicationLinkedTo(applicationId, null)));
        restrictCourtApplicationFromCourtList(applicationId, true);

        final UUID caseId = randomUUID();
        hearing.addCasesToUnAllocatedHearing(asList(uk.gov.justice.listing.events.ListedCase.listedCase()
                .withId(caseId)
                .withDefendants(asList(Defendant.defendant()
                        .withId(randomUUID())
                        .withOffences(asList(Offence.offence().withId(randomUUID()).build()))
                        .build()))
                .build()), hearingId).collect(Collectors.toList());
        restrictCaseFromCourtList(caseId, emptyList(), true);

        final CourtListRestricted event = restrictCaseFromCourtList(caseId, emptyList(), false);

        assertThat(event.getCaseIds(), hasItem(caseId));
        assertThat(event.getRestrictCourtList(), is(false));
        assertThat(event.getCourtApplicationIds(), not(hasItem(applicationId)));
    }

    @Test
    void shouldUnrestrictCourtApplicationWithCaseOnceItsDirectRestrictionWasLifted() {
        final UUID caseId = randomUUID();
        final UUID applicationId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId), asList(courtApplicationLinkedTo(applicationId, null)));
        restrictCourtApplicationFromCourtList(applicationId, true);
        restrictCourtApplicationFromCourtList(applicationId, false);
        restrictCaseFromCourtList(caseId, emptyList(), true);

        final CourtListRestricted event = restrictCaseFromCourtList(caseId, emptyList(), false);

        assertThat(event.getCourtApplicationIds(), hasItem(applicationId));
    }

    @Test
    void shouldUnrestrictCourtApplicationAddedAfterCaseWasRestrictedWhenCaseIsUnrestricted() {
        final UUID caseId = randomUUID();
        listHearingWithCasesAndApplications(asList(caseId), new ArrayList<>());
        restrictCaseFromCourtList(caseId, emptyList(), true);
        final CourtApplication courtApplication = courtApplicationLinkedToCases(asList(randomUUID()));
        hearing.addCourtApplication(hearingId, courtApplication).collect(Collectors.toList());

        final CourtListRestricted event = restrictCaseFromCourtList(caseId, emptyList(), false);

        assertThat(event.getCourtApplicationIds(), hasItem(courtApplication.getId()));
    }

    private CourtApplication courtApplicationLinkedToCases(final List<UUID> linkedCaseIds) {
        return CourtApplication.courtApplication()
                .withId(randomUUID())
                .withApplicationType(STRING.next())
                .withLinkedCaseIds(linkedCaseIds)
                .withApplicant(applicationParty(randomUUID(), null, null))
                .withRespondents(emptyList())
                .build();
    }

    private void listHearingWithCasesAndApplications(final List<UUID> caseIds, final List<uk.gov.justice.listing.events.CourtApplication> courtApplications) {
        hearing.apply(HearingListed.hearingListed()
                .withHearing(uk.gov.justice.listing.events.Hearing.hearing()
                        .withId(hearingId)
                        .withType(uk.gov.justice.listing.events.Type.type().build())
                        .withHearingLanguage(HearingLanguage.ENGLISH)
                        .withJurisdictionType(uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES)
                        .withHearingDays(emptyList())
                        .withListedCases(caseIds.stream()
                                .map(caseId -> uk.gov.justice.listing.events.ListedCase.listedCase()
                                        .withId(caseId)
                                        .withDefendants(asList(Defendant.defendant()
                                                .withId(randomUUID())
                                                .withOffences(asList(Offence.offence().withId(randomUUID()).build()))
                                                .build()))
                                        .build())
                                .collect(Collectors.toList()))
                        .withCourtApplications(courtApplications)
                        .build())
                .build());
    }

    private uk.gov.justice.listing.events.CourtApplication courtApplicationLinkedTo(final UUID applicationId, final List<UUID> linkedCaseIds) {
        return uk.gov.justice.listing.events.CourtApplication.courtApplication()
                .withId(applicationId)
                .withLinkedCaseIds(linkedCaseIds)
                .withApplicant(ApplicantRespondent.applicantRespondent().withId(randomUUID()).build())
                .build();
    }

    private CourtListRestricted restrictCourtApplicationFromCourtList(final UUID courtApplicationId, final boolean restrict) {
        final uk.gov.moj.cpp.listing.domain.RestrictCourtList restrictCourtList = uk.gov.moj.cpp.listing.domain.RestrictCourtList.restrictCourtList()
                .withHearingId(hearingId)
                .withCaseIds(emptyList())
                .withDefendantIds(emptyList())
                .withOffenceIds(emptyList())
                .withCourtApplicationApplicantIds(emptyList())
                .withCourtApplicatonIds(asList(courtApplicationId))
                .withCourtApplicatonRespondentIds(emptyList())
                .withCourtApplicationSubjectIds(emptyList())
                .withRestrictFromCourtList(restrict)
                .build();

        final List<Object> events = hearing.restrictDetailsFromCourt(hearingId, restrictCourtList)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(CourtListRestricted.class));
        return (CourtListRestricted) events.get(0);
    }

    private CourtListRestricted restrictCaseFromCourtList(final UUID caseId, final List<UUID> courtApplicationIds, final boolean restrict) {
        final uk.gov.moj.cpp.listing.domain.RestrictCourtList restrictCourtList = uk.gov.moj.cpp.listing.domain.RestrictCourtList.restrictCourtList()
                .withHearingId(hearingId)
                .withCaseIds(asList(caseId))
                .withDefendantIds(emptyList())
                .withOffenceIds(emptyList())
                .withCourtApplicationApplicantIds(emptyList())
                .withCourtApplicatonIds(courtApplicationIds)
                .withCourtApplicatonRespondentIds(emptyList())
                .withCourtApplicationSubjectIds(emptyList())
                .withRestrictFromCourtList(restrict)
                .build();

        final List<Object> events = hearing.restrictDetailsFromCourt(hearingId, restrictCourtList)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(CourtListRestricted.class));
        return (CourtListRestricted) events.get(0);
    }

    @Test
    void shouldCarryPtphDetailOntoHearingListedEvent() {
        final Stream<Object> listedHearing = hearing.list(hearingId, type, estimateMinutes, estimatedDuration, listedCases, courtCentreId, judiciary, courtRoomId, listingDirections, jurisdictionType, prosecutorDatesToAvoid,
                reportingRestrictionReason, startDate, endDate, courtCentreDefaults, courtApplications, courtApplicationPartyListingNeeds, adjournedFromDate, weekCommencingStartDate, weekCommencingEndDate, weekCommencingDurationInWeeks, hearingDays, nonDefaultDays, nonSittingDays, isSlotsBooked,
                "", "'", null, of(Boolean.FALSE), of(false), empty(),
                new uk.gov.moj.cpp.listing.domain.PtphDetail("TIER_3", "TYPE_1_FIXED", "Vulnerable witness"));

        final HearingListed hearingListed = (HearingListed) listedHearing.findFirst().get();
        final uk.gov.justice.listing.events.Hearing listedEventHearing = hearingListed.getHearing();

        assertThat(listedEventHearing.getTier(), is("TIER_3"));
        assertThat(listedEventHearing.getListType(), is("TYPE_1_FIXED"));
        assertThat(listedEventHearing.getKeyReason(), is("Vulnerable witness"));
    }

    @Test
    void shouldLeavePtphDetailFieldsNullWhenNotSupplied() {
        final Stream<Object> listedHearing = hearing.list(hearingId, type, estimateMinutes, estimatedDuration, listedCases, courtCentreId, judiciary, courtRoomId, listingDirections, jurisdictionType, prosecutorDatesToAvoid,
                reportingRestrictionReason, startDate, endDate, courtCentreDefaults, courtApplications, courtApplicationPartyListingNeeds, adjournedFromDate, weekCommencingStartDate, weekCommencingEndDate, weekCommencingDurationInWeeks, hearingDays, nonDefaultDays, nonSittingDays, isSlotsBooked,
                "", "'", null, of(Boolean.FALSE), of(false), empty(),
                null);

        final HearingListed hearingListed = (HearingListed) listedHearing.findFirst().get();
        final uk.gov.justice.listing.events.Hearing listedEventHearing = hearingListed.getHearing();

        assertThat(listedEventHearing.getTier(), is(nullValue()));
        assertThat(listedEventHearing.getListType(), is(nullValue()));
        assertThat(listedEventHearing.getKeyReason(), is(nullValue()));
    }

    // ---------------------------------------------------------------------------------
    // LPT-2405: the next hearing already existed, so the inherited tier / list type ride
    // the cases-added event rather than hearing-listed.
    // ---------------------------------------------------------------------------------

    @Test
    public void shouldCarryInheritedPtphDetailOntoCasesAddedToHearing() {
        final uk.gov.moj.cpp.listing.domain.aggregate.Hearing hearing = new uk.gov.moj.cpp.listing.domain.aggregate.Hearing();
        final UUID hearingId = randomUUID();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true, Map.of()))
                .build());

        final List<Object> events = hearing.addCasesToHearing(
                asList(ProsecutionCase.prosecutionCase()
                        .withId(randomUUID())
                        .withDefendants(asList())
                        .withProsecutionCaseIdentifier(prosecutionCaseIdentifier()
                                .withProsecutionAuthorityCode(STRING.next())
                                .withProsecutionAuthorityId(randomUUID())
                                .withProsecutionAuthorityReference(STRING.next())
                                .build())
                        .build()),
                asList(),
                Optional.of(randomUUID()),
                new uk.gov.moj.cpp.listing.domain.PtphDetail("TIER_3", "TYPE_1_FIXED", "Vulnerable witness"))
                .collect(java.util.stream.Collectors.toList());

        final CasesAddedToHearing casesAdded = (CasesAddedToHearing) events.stream()
                .filter(CasesAddedToHearing.class::isInstance).findFirst().get();

        assertThat(casesAdded.getTier(), is("TIER_3"));
        assertThat(casesAdded.getListType(), is("TYPE_1_FIXED"));
        assertThat(casesAdded.getKeyReason(), is("Vulnerable witness"));
    }

    @Test
    public void shouldRaiseCasesAddedToHearingWithoutPtphDetailWhenNothingInherited() {
        final uk.gov.moj.cpp.listing.domain.aggregate.Hearing hearing = new uk.gov.moj.cpp.listing.domain.aggregate.Hearing();
        final UUID hearingId = randomUUID();
        hearing.apply(HearingListed.hearingListed()
                .withHearing(prepareHearing(hearingId, true, Map.of()))
                .build());

        final List<Object> events = hearing.addCasesToHearing(
                asList(ProsecutionCase.prosecutionCase()
                        .withId(randomUUID())
                        .withDefendants(asList())
                        .withProsecutionCaseIdentifier(prosecutionCaseIdentifier()
                                .withProsecutionAuthorityCode(STRING.next())
                                .withProsecutionAuthorityId(randomUUID())
                                .withProsecutionAuthorityReference(STRING.next())
                                .build())
                        .build()),
                asList(),
                Optional.of(randomUUID()),
                null)
                .collect(java.util.stream.Collectors.toList());

        final CasesAddedToHearing casesAdded = (CasesAddedToHearing) events.stream()
                .filter(CasesAddedToHearing.class::isInstance).findFirst().get();

        assertThat(casesAdded.getTier(), is(nullValue()));
        assertThat(casesAdded.getListType(), is(nullValue()));
        assertThat(casesAdded.getKeyReason(), is(nullValue()));
    }

    @Test
    public void shouldAssignJudiciaryWhenAggregateJudiciaryAssignmentSourceIsAutoByDefaultAndRequestHasNoJudiciaryAssignmentSource() {
        final List<Object> events = hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, null)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryAssignedToHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldAssignJudiciaryWhenAggregateJudiciaryAssignmentSourceIsNullAndRequestJudiciaryAssignmentSourceIsManual() {
        final List<Object> events = hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL")
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryAssignedToHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldUpdateJudiciaryWhenAggregateJudiciaryAssignmentSourceIsManualAndRequestJudiciaryAssignmentSourceIsManual() {
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL")
                .collect(Collectors.toList());

        final List<Object> events = hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL")
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryChangedForHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldNotChangeJudiciaryWhenAggregateJudiciaryAssignmentSourceIsManualAndRequestHasNoJudiciaryAssignmentSource() {
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL")
                .collect(Collectors.toList());

        final List<Object> events = hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, null)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldNotChangeJudiciaryWhenAggregateJudiciaryAssignmentSourceIsManualAndRequestJudiciaryAssignmentSourceIsAuto() {
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL")
                .collect(Collectors.toList());

        final List<Object> events = hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO")
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldRemoveJudiciaryWhenAggregateJudiciaryAssignmentSourceIsManualAndRequestHasEmptyJudiciaryWithAutoSource() {
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL")
                .collect(Collectors.toList());

        final List<Object> events = hearing.assignJudiciary(emptyList(), hearingId, "AUTO")
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryRemovedFromHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldRemoveJudiciaryWhenAggregateJudiciaryAssignmentSourceIsManualAndRequestHasEmptyJudiciaryWithNoSource() {
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL")
                .collect(Collectors.toList());

        final List<Object> events = hearing.assignJudiciary(emptyList(), hearingId, null)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryRemovedFromHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldNotRaiseEventWhenRequestHasEmptyJudiciaryAndNoJudiciaryIsAssigned() {
        final List<Object> events = hearing.assignJudiciary(emptyList(), hearingId, "AUTO")
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldUpdateJudiciaryWhenAggregateJudiciaryAssignmentSourceIsAutoAndRequestHasNoJudiciaryAssignmentSource() {
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO")
                .collect(Collectors.toList());

        final List<Object> events = hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, null)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryChangedForHearing.class));
    }

    @Test
    public void shouldUpdateJudiciaryWhenAggregateJudiciaryAssignmentSourceIsAutoAndRequestJudiciaryAssignmentSourceIsAuto() {
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO")
                .collect(Collectors.toList());

        final List<Object> events = hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO")
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryChangedForHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldUpdateJudiciaryWhenAggregateJudiciaryAssignmentSourceIsAutoAndRequestJudiciaryAssignmentSourceIsManual() {
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO")
                .collect(Collectors.toList());

        final List<Object> events = hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL")
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryChangedForHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldAssignJudiciaryWhenAggregateJudiciaryAssignmentSourceIsNullAndRequestJudiciaryAssignmentSourceIsAuto() {
        final List<Object> events = hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO")
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryAssignedToHearing.class));
    }


    @Test
    public void shouldSetAggregateJudiciaryAssignmentSourceToAutoWhenJudiciaryChangedWithEmptyJudiciary() {
        hearing.apply(Stream.of(JudiciaryAssignedToHearing.judiciaryAssignedToHearing()
                .withHearingId(hearingId)
                .withJudiciaryAssignmentSource(JudiciaryAssignmentSource.valueOf("MANUAL"))
                .withJudiciary(singletonList(buildJudicialRoleEvent()))
                .build())).collect(Collectors.toList());

        final List<Object> events = hearing.apply(Stream.of(JudiciaryChangedForHearing.judiciaryChangedForHearing()
                .withHearingId(hearingId)
                .withJudiciary(emptyList())
                .build())).collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldRetainExistingAggregateJudiciaryAssignmentSourceWhenJudiciaryChangedForHearingHasNoJudiciaryAssignmentSourceAndNonEmptyJudiciary() {
        hearing.apply(Stream.of(JudiciaryAssignedToHearing.judiciaryAssignedToHearing()
                .withHearingId(hearingId)
                .withJudiciaryAssignmentSource(JudiciaryAssignmentSource.valueOf("MANUAL"))
                .withJudiciary(singletonList(buildJudicialRoleEvent()))
                .build())).collect(Collectors.toList());

        final List<Object> events = hearing.apply(Stream.of(JudiciaryChangedForHearing.judiciaryChangedForHearing()
                .withHearingId(hearingId)
                .withJudiciary(singletonList(buildJudicialRoleEvent()))
                .build())).collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldSetJudiciaryAssignmentSourceToAutoWhenJudiciaryRemovedFromHearing() {
        hearing.apply(Stream.of(JudiciaryAssignedToHearing.judiciaryAssignedToHearing()
                .withHearingId(hearingId)
                .withJudiciaryAssignmentSource(JudiciaryAssignmentSource.valueOf("MANUAL"))
                .withJudiciary(singletonList(buildJudicialRoleEvent()))
                .build())).collect(Collectors.toList());

        final List<Object> events = hearing.apply(Stream.of(JudiciaryRemovedFromHearing.judiciaryRemovedFromHearing()
                .withHearingId(hearingId)
                .build())).collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }



    @Test
    public void shouldResetManualJudiciaryToAutoWhenCourtSessionChangedEvenWhenJudiciaryIsUnchanged() {
        final JudicialRole judicialRole = buildDomainJudicialRole();
        givenManualJudiciaryInCourtSession(judicialRole, randomUUID());

        final List<Object> events = hearing.updateJudiciary(singletonList(judicialRole), hearingId, "MANUAL", singletonList(buildDomainHearingDay(randomUUID())), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryChangedForHearing.class));
        assertThat(((JudiciaryChangedForHearing) events.get(0)).getJudiciaryAssignmentSource(), is(JudiciaryAssignmentSource.AUTO));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldReplaceManualJudiciaryWithCourtSchedulerJudiciaryWhenCourtSessionChanged() {
        givenManualJudiciaryInCourtSession(buildDomainJudicialRole(), randomUUID());

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, null, singletonList(buildDomainHearingDay(randomUUID())), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryChangedForHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldRemoveManualJudiciaryWhenCourtSessionChangedAndCourtSchedulerHasNoJudiciary() {
        givenManualJudiciaryInCourtSession(buildDomainJudicialRole(), randomUUID());

        final List<Object> events = hearing.updateJudiciary(emptyList(), hearingId, null, singletonList(buildDomainHearingDay(randomUUID())), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryRemovedFromHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldChangeAutoJudiciaryWhenCourtSessionChanged() {
        givenHearingDaysWithCourtScheduleId(randomUUID());
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO").collect(Collectors.toList());

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, null, singletonList(buildDomainHearingDay(randomUUID())), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryChangedForHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldKeepManualJudiciaryWhenCourtSessionIsUnchanged() {
        final UUID courtScheduleId = randomUUID();
        givenManualJudiciaryInCourtSession(buildDomainJudicialRole(), courtScheduleId);

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO", singletonList(buildDomainHearingDay(courtScheduleId)), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldReplaceManualJudiciaryWithAutoWhenJudiciaryIsFromCourtScheduleInSameCourtSession() {
        final UUID courtScheduleId = randomUUID();
        givenManualJudiciaryInCourtSession(buildDomainJudicialRole(), courtScheduleId);

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, null, singletonList(buildDomainHearingDay(courtScheduleId)), true)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryChangedForHearing.class));
        assertThat(((JudiciaryChangedForHearing) events.get(0)).getJudiciaryAssignmentSource(), is(JudiciaryAssignmentSource.AUTO));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldResetManualJudiciaryToAutoWhenJudiciaryFromCourtScheduleIsUnchanged() {
        final UUID courtScheduleId = randomUUID();
        final JudicialRole judicialRole = buildDomainJudicialRole();
        givenManualJudiciaryInCourtSession(judicialRole, courtScheduleId);

        final List<Object> events = hearing.updateJudiciary(singletonList(judicialRole), hearingId, null, singletonList(buildDomainHearingDay(courtScheduleId)), true)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryChangedForHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldAssignAutoJudiciaryWhenJudiciaryIsFromCourtScheduleAndNoJudiciaryAssigned() {
        final UUID courtScheduleId = randomUUID();
        givenHearingDaysWithCourtScheduleId(courtScheduleId);

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, null, singletonList(buildDomainHearingDay(courtScheduleId)), true)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryAssignedToHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldKeepManualJudiciaryWhenCrownHearingJudiciaryIsFromCourtSchedule() {
        final UUID courtScheduleId = randomUUID();
        givenHearingDaysWithCourtScheduleId(courtScheduleId, uk.gov.justice.core.courts.JurisdictionType.CROWN);
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL").collect(Collectors.toList());

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, null, singletonList(buildDomainHearingDay(courtScheduleId)), true)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldKeepManualJudiciaryWhenIncomingHearingDaysHaveNoCourtScheduleId() {
        givenManualJudiciaryInCourtSession(buildDomainJudicialRole(), randomUUID());

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO", singletonList(buildDomainHearingDay(null)), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldRemoveJudiciaryWhenCourtSessionIsUnchangedAndJudiciaryIsEmpty() {
        final UUID courtScheduleId = randomUUID();
        givenManualJudiciaryInCourtSession(buildDomainJudicialRole(), courtScheduleId);

        final List<Object> events = hearing.updateJudiciary(emptyList(), hearingId, null, singletonList(buildDomainHearingDay(courtScheduleId)), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryRemovedFromHearing.class));
    }

    @Test
    public void shouldKeepManualJudiciarySourceOnFirstAllocationIntoCourtSession() {
        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL", singletonList(buildDomainHearingDay(randomUUID())), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryAssignedToHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldKeepManualJudiciaryWhenCrownHearingCourtSessionChanged() {
        givenHearingDaysWithCourtScheduleId(randomUUID(), uk.gov.justice.core.courts.JurisdictionType.CROWN);
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL").collect(Collectors.toList());

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO", singletonList(buildDomainHearingDay(randomUUID())), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldResetManualJudiciaryToAutoWhenOneDayOfMultiDayHearingMovesToNewCourtSession() {
        final UUID courtScheduleId1 = randomUUID();
        givenManualJudiciaryInCourtSessions(asList(buildEventHearingDay(courtScheduleId1, false), buildEventHearingDay(randomUUID(), false)));

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, null,
                        asList(buildDomainHearingDay(courtScheduleId1), buildDomainHearingDay(randomUUID())), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(1));
        assertThat(events.get(0), CoreMatchers.instanceOf(JudiciaryChangedForHearing.class));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("AUTO"));
    }

    @Test
    public void shouldKeepManualJudiciaryWhenMultiDayHearingIsShortened() {
        final UUID courtScheduleId1 = randomUUID();
        givenManualJudiciaryInCourtSessions(asList(buildEventHearingDay(courtScheduleId1, false), buildEventHearingDay(randomUUID(), false)));

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO", singletonList(buildDomainHearingDay(courtScheduleId1)), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldKeepManualJudiciaryWhenMultiDayHearingIsExtended() {
        final UUID courtScheduleId1 = randomUUID();
        givenManualJudiciaryInCourtSession(buildDomainJudicialRole(), courtScheduleId1);

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO",
                        asList(buildDomainHearingDay(courtScheduleId1), buildDomainHearingDay(randomUUID())), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldKeepManualJudiciaryWhenHearingDayIsCancelled() {
        final UUID courtScheduleId1 = randomUUID();
        final UUID courtScheduleId2 = randomUUID();
        givenManualJudiciaryInCourtSessions(asList(buildEventHearingDay(courtScheduleId1, false), buildEventHearingDay(courtScheduleId2, false)));

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO",
                        asList(buildDomainHearingDay(courtScheduleId1), buildDomainHearingDay(courtScheduleId2, true)), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    @Test
    public void shouldIgnoreCurrentCancelledHearingDayWhenDetectingCourtSessionChange() {
        final UUID courtScheduleId1 = randomUUID();
        givenManualJudiciaryInCourtSessions(asList(buildEventHearingDay(courtScheduleId1, false), buildEventHearingDay(randomUUID(), true)));

        final List<Object> events = hearing.updateJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "AUTO",
                        asList(buildDomainHearingDay(courtScheduleId1), buildDomainHearingDay(randomUUID())), false)
                .collect(Collectors.toList());

        assertThat(events, hasSize(0));
        assertThat(hearing.getJudiciaryAssignmentSource(), is("MANUAL"));
    }

    private void givenManualJudiciaryInCourtSessions(final List<HearingDay> hearingDays) {
        givenHearingDays(hearingDays, uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES);
        hearing.assignJudiciary(singletonList(buildDomainJudicialRole()), hearingId, "MANUAL").collect(Collectors.toList());
    }

    private void givenManualJudiciaryInCourtSession(final JudicialRole judicialRole, final UUID courtScheduleId) {
        givenHearingDaysWithCourtScheduleId(courtScheduleId);
        hearing.assignJudiciary(singletonList(judicialRole), hearingId, "MANUAL").collect(Collectors.toList());
    }

    private void givenHearingDaysWithCourtScheduleId(final UUID courtScheduleId) {
        givenHearingDaysWithCourtScheduleId(courtScheduleId, uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES);
    }

    private void givenHearingDaysWithCourtScheduleId(final UUID courtScheduleId, final uk.gov.justice.core.courts.JurisdictionType jurisdictionType) {
        givenHearingDays(singletonList(buildEventHearingDay(courtScheduleId, false)), jurisdictionType);
    }

    private void givenHearingDays(final List<HearingDay> hearingDays, final uk.gov.justice.core.courts.JurisdictionType jurisdictionType) {
        hearing.apply(Stream.of(uk.gov.justice.listing.events.JurisdictionChangedForHearing.jurisdictionChangedForHearing()
                .withHearingId(hearingId)
                .withJurisdictionType(jurisdictionType)
                .build())).collect(Collectors.toList());
        hearing.apply(Stream.of(HearingDaysChangedForHearing.hearingDaysChangedForHearing()
                .withHearingId(hearingId)
                .withHearingDays(hearingDays)
                .build())).collect(Collectors.toList());
    }

    private HearingDay buildEventHearingDay(final UUID courtScheduleId, final boolean isCancelled) {
        return HearingDay.hearingDay()
                .withCourtScheduleId(courtScheduleId)
                .withHearingDate(LocalDate.now())
                .withStartTime(ZonedDateTime.now())
                .withEndTime(ZonedDateTime.now().plusHours(1))
                .withDurationMinutes(60)
                .withSequence(0)
                .withIsCancelled(isCancelled)
                .build();
    }

    private uk.gov.moj.cpp.listing.domain.HearingDay buildDomainHearingDay(final UUID courtScheduleId) {
        return buildDomainHearingDay(courtScheduleId, false);
    }

    private uk.gov.moj.cpp.listing.domain.HearingDay buildDomainHearingDay(final UUID courtScheduleId, final boolean isCancelled) {
        return uk.gov.moj.cpp.listing.domain.HearingDay.hearingDay()
                .withCourtScheduleId(Optional.ofNullable(courtScheduleId))
                .withHearingDate(LocalDate.now())
                .withStartTime(ZonedDateTime.now())
                .withEndTime(ZonedDateTime.now().plusHours(1))
                .withDurationMinutes(60)
                .withSequence(0)
                .withIsCancelled(Optional.of(isCancelled))
                .build();
    }

    private JudicialRole buildDomainJudicialRole() {
        return JudicialRole.judicialRole()
                .withIsBenchChairman(of(true))
                .withIsDeputy(of(false))
                .withJudicialId(randomUUID())
                .withJudicialRoleType(JudicialRoleType.judicialRoleType()
                        .withJudiciaryType("JUDGE")
                        .withJudicialRoleTypeId(randomUUID())
                        .build())
                .build();
    }

    private uk.gov.justice.listing.events.JudicialRole buildJudicialRoleEvent() {
        return uk.gov.justice.listing.events.JudicialRole.judicialRole()
                .withJudicialId(randomUUID())
                .withJudicialRoleType(uk.gov.justice.listing.events.JudicialRoleType.judicialRoleType()
                        .withJudiciaryType("JUDGE")
                        .withJudicialRoleTypeId(randomUUID())
                        .build())
                .build();
    }
}
