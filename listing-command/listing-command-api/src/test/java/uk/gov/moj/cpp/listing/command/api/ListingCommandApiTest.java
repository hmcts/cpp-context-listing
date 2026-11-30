package uk.gov.moj.cpp.listing.command.api;

import static java.util.Arrays.asList;
import static java.util.Optional.of;
import static java.util.UUID.fromString;
import static java.util.UUID.randomUUID;
import static uk.gov.justice.services.messaging.JsonObjects.createArrayBuilder;
import static uk.gov.justice.services.messaging.JsonObjects.createReader;
import static org.hamcrest.CoreMatchers.anyOf;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.apache.http.HttpStatus.SC_ACCEPTED;
import static org.apache.http.HttpStatus.SC_CONFLICT;
import static org.apache.http.HttpStatus.SC_NOT_FOUND;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.justice.core.courts.JurisdictionType.MAGISTRATES;
import static uk.gov.justice.services.core.annotation.Component.COMMAND_API;
import static uk.gov.justice.services.test.utils.core.enveloper.EnveloperFactory.createEnveloper;
import static uk.gov.justice.services.test.utils.core.matchers.HandlerClassMatcher.isHandlerClass;
import static uk.gov.justice.services.test.utils.core.matchers.HandlerMethodMatcher.method;
import static uk.gov.justice.services.test.utils.core.messaging.MetadataBuilderFactory.metadataWithRandomUUID;
import static uk.gov.justice.services.test.utils.core.messaging.MetadataBuilderFactory.metadataWithRandomUUIDAndName;
import static uk.gov.moj.cpp.listing.command.api.util.FileUtil.getPayload;
import static uk.gov.moj.cpp.listing.command.api.util.FileUtil.givenPayload;

import uk.gov.justice.core.courts.CourtCentre;
import uk.gov.justice.core.courts.HearingType;
import uk.gov.justice.core.courts.HearingUnscheduledListingNeeds;
import uk.gov.justice.core.courts.JurisdictionType;
import uk.gov.justice.core.courts.NonDefaultDay;
import uk.gov.justice.core.courts.ProsecutionCase;
import uk.gov.justice.core.courts.SeedingHearing;
import uk.gov.justice.listing.commands.CourtCentreDetails;
import uk.gov.justice.listing.commands.HearingListingNeeds;
import uk.gov.justice.listing.commands.UpdateHearingForListing;
import uk.gov.justice.listing.courts.DeleteNextHearings;
import uk.gov.justice.listing.courts.ExtendHearingForHearing;
import uk.gov.justice.listing.courts.ListCourtHearingEnriched;
import uk.gov.justice.listing.courts.ListNextHearingsEnrichedV2;
import uk.gov.justice.listing.courts.ListNextHearingsV2;
import uk.gov.justice.listing.courts.ListUnscheduledCourtHearing;
import uk.gov.justice.listing.courts.ListUnscheduledCourtHearingEnriched;
import uk.gov.justice.listing.courts.ListUnscheduledNextHearings;
import uk.gov.justice.listing.courts.ListUnscheduledNextHearingsEnriched;
import uk.gov.justice.listing.courts.ProsecutionCases;
import uk.gov.justice.listing.courts.UpdateHearingForListingEnriched;
import uk.gov.justice.listing.courts.UpdateRelatedHearing;
import uk.gov.justice.services.adapter.rest.exception.BadRequestException;
import uk.gov.justice.services.common.converter.JsonObjectToObjectConverter;
import uk.gov.justice.services.common.converter.ObjectToJsonValueConverter;
import uk.gov.justice.services.common.converter.jackson.ObjectMapperProducer;
import uk.gov.justice.services.core.enveloper.Enveloper;
import uk.gov.justice.services.core.sender.Sender;
import uk.gov.justice.services.messaging.Envelope;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.Metadata;
import uk.gov.justice.services.messaging.MetadataBuilder;
import uk.gov.justice.services.messaging.spi.DefaultEnvelope;
import uk.gov.justice.services.test.utils.core.messaging.MetadataBuilderFactory;
import uk.gov.moj.cpp.listing.command.api.courtcentre.CourtCentreFactory;
import uk.gov.moj.cpp.listing.command.api.service.HearingEnrichmentOrchestrator;
import uk.gov.moj.cpp.listing.command.api.service.HearingLookupService;
import uk.gov.moj.cpp.listing.command.api.service.PtphDetailEnrichmentService;
import uk.gov.justice.listing.courts.UpdateExistingHearing;
import uk.gov.moj.cpp.listing.domain.PtphDetail;
import uk.gov.moj.cpp.listing.common.courtroomchange.ChangeCourtRoomForMultidayException;
import uk.gov.moj.cpp.listing.common.courtroomchange.ChangedDaySession;
import uk.gov.moj.cpp.listing.common.courtroomchange.RequestedChangeDay;
import uk.gov.moj.cpp.listing.common.pastdate.MoveHearingToPastDateException;
import uk.gov.moj.cpp.listing.common.pastdate.MoveHearingToPastDateResult;
import uk.gov.moj.cpp.listing.common.service.CourtSchedulerServiceAdapter;
import uk.gov.moj.cpp.listing.common.service.HearingSlotsService;
import uk.gov.moj.cpp.listing.common.service.ProgressionSplitHearingService;
import uk.gov.moj.cpp.listing.common.splithearing.SplitHearingRejectedException;
import uk.gov.moj.cpp.listing.domain.JudicialRole;
import uk.gov.moj.cpp.listing.domain.JudicialRoleType;
import uk.gov.moj.cpp.listing.domain.Type;
import uk.gov.moj.cpp.listing.domain.VacateTrialEnriched;

import java.io.StringReader;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import uk.gov.justice.services.messaging.JsonObjects;
import javax.json.Json;
import javax.json.JsonArray;
import javax.json.JsonObject;
import javax.json.JsonReader;
import javax.json.JsonValue;

import javax.ws.rs.core.Response;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ListingCommandApiTest {

    @Spy
    private final Enveloper enveloper = createEnveloper();
    @Mock
    private Sender sender;
    @Mock
    private JsonEnvelope envelope;
    @Mock
    private JsonObject payload;
    @Mock
    private JsonObjectToObjectConverter jsonObjectConverter;
    @Mock
    private ObjectToJsonValueConverter objectToJsonValueConverter;
    @Mock
    private CourtCentreFactory courtCentreFactory;
    @Mock
    private UpdateHearingForListing updateHearingForListing;
    @Mock
    private VacateTrialEnriched vacateTrialEnriched;
    @InjectMocks
    private ListingCommandApi listingCommandApi;
    @Mock
    private ExtendHearingForHearing extendHearingForHearing;
    @Captor
    private ArgumentCaptor<Envelope> envelopeArgumentCaptor;
    @Mock
    private HearingSlotsService hearingSlotsService;
    @Mock
    private ProgressionSplitHearingService progressionSplitHearingService;
    @Mock
    private HearingEnrichmentOrchestrator hearingEnrichmentOrchestrator;
    @Mock
    private CourtSchedulerServiceAdapter courtSchedulerServiceAdapter;
    @Mock
    private HearingLookupService hearingLookupService;
    @Mock
    private PtphDetailEnrichmentService ptphDetailEnrichmentService;

    /**
     * PTPH enrichment is exercised by {@link uk.gov.moj.cpp.listing.command.api.service.PtphDetailEnrichmentServiceTest};
     * here it is a pass-through so the existing expectations on the enriched command still hold.
     */
    @BeforeEach
    public void passThroughPtphDetailEnrichment() {
        lenient().when(ptphDetailEnrichmentService.enrichWithPtphDetail(anyList(), any(), any(JsonEnvelope.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static final Type HEARING_TYPE = Type.type()
            .withId(fromString("6e1bef55-7e13-4615-b3ba-8663f4438e16"))
            .withDescription("Trial")
            .build();

    // ─── SPRDT-1363: split-hearing proxy ─────────────────────────────────

    private static final java.util.UUID SPLIT_HEARING_ID = java.util.UUID.randomUUID();
    private static final java.util.UUID SPLIT_COURT_CENTRE_ID = java.util.UUID.randomUUID();
    private static final java.util.UUID SPLIT_COURT_ROOM_ID = java.util.UUID.randomUUID();

    private JsonObject splitPayload(final boolean withRoom) {
        final javax.json.JsonObjectBuilder builder = javax.json.Json.createObjectBuilder()
                .add("hearingId", SPLIT_HEARING_ID.toString())
                .add("courtCentreId", SPLIT_COURT_CENTRE_ID.toString())
                .add("jurisdictionType", "CROWN")
                .add("type", javax.json.Json.createObjectBuilder().add("id", java.util.UUID.randomUUID().toString()).add("description", "First hearing"))
                .add("nonDefaultDays", javax.json.Json.createArrayBuilder()
                        .add(javax.json.Json.createObjectBuilder()
                                .add("virtual", true)
                                .add("duration", 1080)
                                .add("startTime", "2026-09-10T09:00:00.000Z")
                                .add("courtScheduleId", java.util.UUID.randomUUID().toString())))
                .add("prosecutionCases", javax.json.Json.createArrayBuilder()
                        .add(javax.json.Json.createObjectBuilder()
                                .add("caseId", java.util.UUID.randomUUID().toString())
                                .add("defendants", javax.json.Json.createArrayBuilder()
                                        .add(javax.json.Json.createObjectBuilder()
                                                .add("defendantId", java.util.UUID.randomUUID().toString())
                                                .add("offences", javax.json.Json.createArrayBuilder()
                                                        .add(javax.json.Json.createObjectBuilder()
                                                                .add("offenceId", java.util.UUID.randomUUID().toString())))))))
                .add("sendNotificationToParties", false);
        if (withRoom) {
            builder.add("courtRoomId", SPLIT_COURT_ROOM_ID.toString());
        }
        return builder.build();
    }

    private JsonEnvelope splitEnvelope(final boolean withRoom) {
        return uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom(
                metadataWithRandomUUIDAndName().build(), splitPayload(withRoom));
    }

    /**
     * The handler validates, converts and forwards to progression. What the conversion produces is
     * asserted directly in {@link
     * uk.gov.moj.cpp.listing.command.api.service.SplitHearingPayloadConverterTest}; here we pin that
     * the handler resolves the court centre it needs and accepts both request shapes.
     */
    @Test
    public void shouldAcceptSplitHearingAndResolveTheCourtCentre() {
        final uk.gov.justice.listing.courts.Courtrooms room = uk.gov.justice.listing.courts.Courtrooms.courtrooms()
                .withId(SPLIT_COURT_ROOM_ID)
                .withCourtroomName("Courtroom 01")
                .build();
        final CourtCentreDetails courtCentre = CourtCentreDetails.courtCentreDetails()
                .withId(SPLIT_COURT_CENTRE_ID)
                .withName("Croydon Crown Court")
                .withCourtrooms(List.of(room))
                .build();
        when(courtCentreFactory.getCourtCentre(eq(SPLIT_COURT_CENTRE_ID), any(JsonEnvelope.class))).thenReturn(courtCentre);

        givenProgressionResponds(SC_ACCEPTED, null);

        listingCommandApi.handleSplitHearing(splitEnvelope(true));

        verify(courtCentreFactory).getCourtCentre(eq(SPLIT_COURT_CENTRE_ID), any(JsonEnvelope.class));
    }

    @Test
    public void shouldAcceptASplitRequestThatNamesNoRoom() {
        final CourtCentreDetails courtCentre = CourtCentreDetails.courtCentreDetails()
                .withId(SPLIT_COURT_CENTRE_ID)
                .withName("Croydon Crown Court")
                .withCourtrooms(List.of())
                .build();
        when(courtCentreFactory.getCourtCentre(eq(SPLIT_COURT_CENTRE_ID), any(JsonEnvelope.class))).thenReturn(courtCentre);

        givenProgressionResponds(SC_ACCEPTED, null);

        listingCommandApi.handleSplitHearing(splitEnvelope(false));

        verify(courtCentreFactory).getCourtCentre(eq(SPLIT_COURT_CENTRE_ID), any(JsonEnvelope.class));
    }

    /**
     * The proxy's reason to exist. Accepting the request without sending it on would satisfy every
     * other assertion here, so this pins the forward itself: the action progression is bound to, and
     * a payload carrying both the source hearing id — which fills progression's URI template — and
     * the converted list-new-hearing shape.
     */
    @Test
    public void shouldForwardTheConvertedSplitToProgression() {
        final CourtCentreDetails courtCentre = CourtCentreDetails.courtCentreDetails()
                .withId(SPLIT_COURT_CENTRE_ID)
                .withName("Croydon Crown Court")
                .withCourtrooms(List.of())
                .build();
        when(courtCentreFactory.getCourtCentre(eq(SPLIT_COURT_CENTRE_ID), any(JsonEnvelope.class))).thenReturn(courtCentre);

        givenProgressionResponds(SC_ACCEPTED, null);

        listingCommandApi.handleSplitHearing(splitEnvelope(false));

        final ArgumentCaptor<JsonObject> forwardedCaptor = forClass(JsonObject.class);
        verify(progressionSplitHearingService).splitHearing(
                eq(SPLIT_HEARING_ID.toString()), forwardedCaptor.capture(), any(Metadata.class));

        final JsonObject forwarded = forwardedCaptor.getValue();
        assertThat("progression receives the converted shape, not the front end's payload",
                forwarded.containsKey("listNewHearing"), is(true));
        assertThat("the hearing id fills the URI template, so it must not also sit in the body",
                forwarded.containsKey("hearingId"), is(false));
    }

    /**
     * SPRDT-1411. Progression's status is the front end's only way to tell a stale request from an
     * unknown hearing or from progression being down, so it must come back unchanged rather than as
     * the generic 500 the generated client would have produced.
     */
    @Test
    public void shouldSurfaceProgressionsRejectionStatusAndErrorCode() {
        final CourtCentreDetails courtCentre = CourtCentreDetails.courtCentreDetails()
                .withId(SPLIT_COURT_CENTRE_ID)
                .withName("Croydon Crown Court")
                .withCourtrooms(List.of())
                .build();
        when(courtCentreFactory.getCourtCentre(eq(SPLIT_COURT_CENTRE_ID), any(JsonEnvelope.class))).thenReturn(courtCentre);
        givenProgressionResponds(SC_CONFLICT, Json.createObjectBuilder()
                .add("errorCode", "HEARING_ALREADY_CHANGED")
                .add("message", "the hearing has moved on since this request was built")
                .build());

        final SplitHearingRejectedException thrown = assertThrows(SplitHearingRejectedException.class,
                () -> listingCommandApi.handleSplitHearing(splitEnvelope(false)));

        assertThat("progression's status must reach the caller unchanged", thrown.getHttpStatus(), is(SC_CONFLICT));
        assertThat("progression's errorCode distinguishes a stale request from any other rejection",
                thrown.getErrorCode(), is("HEARING_ALREADY_CHANGED"));
    }

    /**
     * A rejection with no parseable body must still carry the status; an empty body must not be
     * allowed to collapse the failure back into a 500.
     */
    @Test
    public void shouldSurfaceProgressionsRejectionWhenItSendsNoBody() {
        final CourtCentreDetails courtCentre = CourtCentreDetails.courtCentreDetails()
                .withId(SPLIT_COURT_CENTRE_ID)
                .withName("Croydon Crown Court")
                .withCourtrooms(List.of())
                .build();
        when(courtCentreFactory.getCourtCentre(eq(SPLIT_COURT_CENTRE_ID), any(JsonEnvelope.class))).thenReturn(courtCentre);
        givenProgressionResponds(SC_NOT_FOUND, null);

        final SplitHearingRejectedException thrown = assertThrows(SplitHearingRejectedException.class,
                () -> listingCommandApi.handleSplitHearing(splitEnvelope(false)));

        assertThat(thrown.getHttpStatus(), is(SC_NOT_FOUND));
        assertThat(thrown.getErrorCode(), is(nullValue()));
    }

    private void givenProgressionResponds(final int status, final JsonObject body) {
        when(progressionSplitHearingService.splitHearing(anyString(), any(JsonObject.class), any(Metadata.class)))
                .thenReturn(Response.status(status).entity(body).build());
    }

    @Test
    public void shouldEnrichOnlyNonDefaultDaysWithMissingOrZeroDurationAD() {
        final Metadata metadata = metadataWithRandomUUIDAndName().build();
        final UUID courtScheduleId1 = UUID.randomUUID();
        final UUID courtScheduleId2 = UUID.randomUUID();
        final UUID courtCentreId1 = UUID.randomUUID();
        final UUID courtCentreId2 = UUID.randomUUID();
        final UUID hearingTypeId = UUID.randomUUID();

        final HearingType mockType = mock(HearingType.class);
        when(mockType.getId()).thenReturn(hearingTypeId);

        final HearingListingNeeds hearingNullDuration = HearingListingNeeds.hearingListingNeeds()
                .withCourtCentre(CourtCentre.courtCentre().withId(courtCentreId1).build())
                .withNonDefaultDays(List.of(
                        NonDefaultDay.nonDefaultDay()
                                .withCourtScheduleId(courtScheduleId1.toString())
                                .withDuration(null)
                                .build()))
                .withType(mockType)
                .build();

        final HearingListingNeeds hearingWithDuration = HearingListingNeeds.hearingListingNeeds()
                .withCourtCentre(CourtCentre.courtCentre().withId(courtCentreId2).build())
                .withNonDefaultDays(List.of(
                        NonDefaultDay.nonDefaultDay()
                                .withCourtScheduleId(courtScheduleId2.toString())
                                .withDuration(20)
                                .build()))
                .withType(mockType)
                .build();

        uk.gov.justice.listing.commands.ListCourtHearing listCourtHearing1 = mock(uk.gov.justice.listing.commands.ListCourtHearing.class);

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(envelope.metadata()).willReturn(metadata);
        given(jsonObjectConverter.convert(payload, uk.gov.justice.listing.commands.ListCourtHearing.class))
                .willReturn(listCourtHearing1);
        given(listCourtHearing1.getHearings()).willReturn(List.of(hearingNullDuration, hearingWithDuration));

        HearingListingNeeds enrichedHearing = HearingListingNeeds.hearingListingNeeds()
                .withCourtCentre(hearingNullDuration.getCourtCentre())
                .withType(hearingNullDuration.getType())
                .withNonDefaultDays(List.of(
                        NonDefaultDay.nonDefaultDay()
                                .withCourtScheduleId(courtScheduleId1.toString())
                                .withDuration(15)
                                .build()
                ))
                .build();

        when(hearingEnrichmentOrchestrator.enrichListCourtHearing(any(), any())).thenReturn(List.of(enrichedHearing));

        mockCourtCentres();

        doAnswer(invocation -> {
            ListCourtHearingEnriched enriched = invocation.getArgument(0);
            return new ObjectToJsonValueConverter(new ObjectMapperProducer().objectMapper())
                    .convert(enriched);
        }).when(objectToJsonValueConverter).convert(any(ListCourtHearingEnriched.class));

        listingCommandApi.handleListCourtHearing(envelope);

        verify(sender).send(envelopeArgumentCaptor.capture());
        Envelope capturedEnvelope = envelopeArgumentCaptor.getValue();
        JsonObject sentPayload = (JsonObject) capturedEnvelope.payload();

        JsonArray hearings = sentPayload.getJsonObject("listCourtHearing").getJsonArray("hearings");
        JsonArray nonDefaultDays = hearings.getJsonObject(0).getJsonArray("nonDefaultDays");
        assertThat(nonDefaultDays.getJsonObject(0).getInt("duration"), is(15));
    }

    @Test
    public void shouldEnrichOnlyNonDefaultDaysWithMissingOrZeroDuration() {
        final Metadata metadata = metadataWithRandomUUIDAndName().build();
        final UUID courtScheduleId1 = UUID.randomUUID();
        final UUID courtScheduleId2 = UUID.randomUUID();
        final UUID courtCentreId1 = UUID.randomUUID();
        final UUID courtCentreId2 = UUID.randomUUID();
        final UUID hearingTypeId = UUID.randomUUID();

        final HearingType mockType = mock(HearingType.class);
        when(mockType.getId()).thenReturn(hearingTypeId);

        final HearingListingNeeds hearingNullDuration = HearingListingNeeds.hearingListingNeeds()
                .withCourtCentre(CourtCentre.courtCentre().withId(courtCentreId1).build())
                .withNonDefaultDays(List.of(
                        NonDefaultDay.nonDefaultDay()
                                .withCourtScheduleId(courtScheduleId1.toString())
                                .withDuration(null)
                                .build()))
                .withType(mockType)
                .build();

        final HearingListingNeeds hearingWithDuration = HearingListingNeeds.hearingListingNeeds()
                .withCourtCentre(CourtCentre.courtCentre().withId(courtCentreId2).build())
                .withNonDefaultDays(List.of(
                        NonDefaultDay.nonDefaultDay()
                                .withCourtScheduleId(courtScheduleId2.toString())
                                .withDuration(20)
                                .build()))
                .withType(mockType)
                .build();

        uk.gov.justice.listing.commands.ListCourtHearing listCourtHearing1 = mock(uk.gov.justice.listing.commands.ListCourtHearing.class);
        when(envelope.payloadAsJsonObject()).thenReturn(payload);
        when(envelope.metadata()).thenReturn(metadata);
        when(jsonObjectConverter.convert(payload, uk.gov.justice.listing.commands.ListCourtHearing.class))
                .thenReturn(listCourtHearing1);
        when(listCourtHearing1.getHearings()).thenReturn(List.of(hearingNullDuration, hearingWithDuration));

        HearingListingNeeds enrichedHearing = HearingListingNeeds.hearingListingNeeds()
                .withCourtCentre(hearingNullDuration.getCourtCentre())
                .withType(hearingNullDuration.getType())
                .withNonDefaultDays(List.of(
                        NonDefaultDay.nonDefaultDay()
                                .withCourtScheduleId(courtScheduleId1.toString())
                                .withDuration(45)
                                .build()
                ))
                .build();

        when(hearingEnrichmentOrchestrator.enrichListCourtHearing(any(), any())).thenReturn(List.of(enrichedHearing));
        mockCourtCentres();

        doAnswer(invocation -> {
            ListCourtHearingEnriched enriched = invocation.getArgument(0);
            return new ObjectToJsonValueConverter(new ObjectMapperProducer().objectMapper())
                    .convert(enriched);
        }).when(objectToJsonValueConverter).convert(any(ListCourtHearingEnriched.class));

        listingCommandApi.handleListCourtHearing(envelope);

        verify(sender).send(envelopeArgumentCaptor.capture());
        Envelope capturedEnvelope = envelopeArgumentCaptor.getValue();
        JsonObject sentPayload = (JsonObject) capturedEnvelope.payload();

        JsonArray hearings = sentPayload.getJsonObject("listCourtHearing").getJsonArray("hearings");
        JsonArray nonDefaultDays = hearings.getJsonObject(0).getJsonArray("nonDefaultDays");
        assertThat(nonDefaultDays.getJsonObject(0).getInt("duration"), is(45));
    }

    @Test
    public void shouldEnrichOnlyNonDefaultDaysWithMissingOrZeroDurationFromRefData() {
        final Metadata metadata = metadataWithRandomUUIDAndName().build();
        final UUID courtScheduleId1 = UUID.randomUUID();
        final UUID courtScheduleId2 = UUID.randomUUID();
        final UUID courtCentreId1 = UUID.randomUUID();
        final UUID courtCentreId2 = UUID.randomUUID();
        final UUID hearingTypeId = UUID.randomUUID();

        final HearingType mockType = mock(HearingType.class);
        when(mockType.getId()).thenReturn(hearingTypeId);

        final HearingListingNeeds hearingNullDuration = HearingListingNeeds.hearingListingNeeds()
                .withCourtCentre(CourtCentre.courtCentre().withId(courtCentreId1).build())
                .withNonDefaultDays(List.of(
                        NonDefaultDay.nonDefaultDay()
                                .withCourtScheduleId(courtScheduleId1.toString())
                                .withDuration(null)
                                .build()))
                .withType(mockType)
                .build();

        final HearingListingNeeds hearingWithDuration = HearingListingNeeds.hearingListingNeeds()
                .withCourtCentre(CourtCentre.courtCentre().withId(courtCentreId2).build())
                .withNonDefaultDays(List.of(
                        NonDefaultDay.nonDefaultDay()
                                .withCourtScheduleId(courtScheduleId2.toString())
                                .withDuration(20)
                                .build()))
                .withType(mockType)
                .build();

        uk.gov.justice.listing.commands.ListCourtHearing listCourtHearing1 = mock(uk.gov.justice.listing.commands.ListCourtHearing.class);
        when(envelope.payloadAsJsonObject()).thenReturn(payload);
        when(envelope.metadata()).thenReturn(metadata);
        when(jsonObjectConverter.convert(payload, uk.gov.justice.listing.commands.ListCourtHearing.class))
                .thenReturn(listCourtHearing1);
        when(listCourtHearing1.getHearings()).thenReturn(List.of(hearingNullDuration, hearingWithDuration));

        HearingListingNeeds enrichedHearing = HearingListingNeeds.hearingListingNeeds()
                .withCourtCentre(hearingNullDuration.getCourtCentre())
                .withType(hearingNullDuration.getType())
                .withNonDefaultDays(List.of(
                        NonDefaultDay.nonDefaultDay()
                                .withCourtScheduleId(courtScheduleId1.toString())
                                .withDuration(20)
                                .build()
                ))
                .build();

        when(hearingEnrichmentOrchestrator.enrichListCourtHearing(any(), any())).thenReturn(List.of(enrichedHearing));
        mockCourtCentres();

        doAnswer(invocation -> {
            ListCourtHearingEnriched enriched = invocation.getArgument(0);
            return new ObjectToJsonValueConverter(new ObjectMapperProducer().objectMapper())
                    .convert(enriched);
        }).when(objectToJsonValueConverter).convert(any(ListCourtHearingEnriched.class));

        listingCommandApi.handleListCourtHearing(envelope);

        verify(sender).send(envelopeArgumentCaptor.capture());
        Envelope capturedEnvelope = envelopeArgumentCaptor.getValue();
        JsonObject sentPayload = (JsonObject) capturedEnvelope.payload();

        JsonArray hearings = sentPayload.getJsonObject("listCourtHearing").getJsonArray("hearings");
        JsonArray nonDefaultDays = hearings.getJsonObject(0).getJsonArray("nonDefaultDays");
        assertThat(nonDefaultDays.getJsonObject(0).getInt("duration"), is(20));
    }

    @Test
    public void testIfMethodsArePassThrough() {

        assertThat(ListingCommandApi.class, isHandlerClass(COMMAND_API)
                .with(method("handleChangeJudiciaryForHearings")
                        .thatHandles("listing.command.change-judiciary-for-hearings"))
                .with(method("handleSequenceHearings")
                        .thatHandles("listing.command.sequence-hearings")));
    }

    @Test
    public void shouldUpdateHearingForListingWithProsecutionCases() {

        final JsonObject hearingSlotsResponse = givenPayload("/listing.command.hearingSlots.stub-data.json");

        final List<JudicialRole> judicialRoles = new ArrayList<>();
        ((JsonObject) hearingSlotsResponse
                .getJsonArray("hearingSlots").get(0))
                .getJsonArray("judiciaries")
                .stream()
                .map(JsonObject.class::cast)
                .forEach(judiciaryJsonObject ->
                        judicialRoles.add(JudicialRole.judicialRole()
                                .withIsBenchChairman(of(judiciaryJsonObject.getBoolean("benchChairman")))
                                .withIsDeputy(of(judiciaryJsonObject.getBoolean("deputy")))
                                .withJudicialId(UUID.fromString(judiciaryJsonObject.getString("judiciaryId")))
                                .withJudicialRoleType(
                                        JudicialRoleType.judicialRoleType()
                                                .withJudiciaryType(judiciaryJsonObject.getString("judiciaryType"))
                                                .build())
                                .build())
                );

        //given
        UUID hearingId = randomUUID();
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, UpdateHearingForListing.class)).willReturn(updateHearingForListing);
        given(updateHearingForListing.getCourtRoomId()).willReturn(UUID.randomUUID());
        given(updateHearingForListing.getHearingId()).willReturn(hearingId);

        when(hearingEnrichmentOrchestrator.enrichUpdateHearingForListing(any(), any(), any()))
                .thenReturn(updateHearingForListing);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        final ArgumentCaptor<Envelope> senderJsonEnvelopeCaptor = forClass(Envelope.class);

        final UUID caseId = randomUUID();
        final JsonObject prosecutionCases = JsonObjects.createObjectBuilder().add("caseId", caseId.toString()).build();
        final JsonArray prosecutionCasesArray = createArrayBuilder().add(prosecutionCases).build();
        given(payload.getJsonArray("prosecutionCases")).willReturn(prosecutionCasesArray);
        given(jsonObjectConverter.convert(prosecutionCases, ProsecutionCases.class)).willReturn(ProsecutionCases.prosecutionCases().build());
        mockCourtCentres();

        //when
        listingCommandApi.handleUpdateHearingForListing(envelope);

        //then
        verify(sender, times(1)).send(senderJsonEnvelopeCaptor.capture());
        verify(jsonObjectConverter).convert(prosecutionCases, ProsecutionCases.class);
    }

    @Test
    public void shouldUpdateHearingForListing() {

        final JsonObject hearingSlotsResponse = givenPayload("/listing.command.hearingSlots.stub-data.json");

        final List<JudicialRole> judicialRoles = new ArrayList<>();
        ((JsonObject) hearingSlotsResponse
                .getJsonArray("hearingSlots").get(0))
                .getJsonArray("judiciaries")
                .stream()
                .map(JsonObject.class::cast)
                .forEach(judiciaryJsonObject ->
                        judicialRoles.add(JudicialRole.judicialRole()
                                .withIsBenchChairman(of(judiciaryJsonObject.getBoolean("benchChairman")))
                                .withIsDeputy(of(judiciaryJsonObject.getBoolean("deputy")))
                                .withJudicialId(UUID.fromString(judiciaryJsonObject.getString("judiciaryId")))
                                .withJudicialRoleType(
                                        JudicialRoleType.judicialRoleType()
                                                .withJudiciaryType(judiciaryJsonObject.getString("judiciaryType"))
                                                .build())
                                .build())
                );

        //given
        UUID hearingId = randomUUID();
        HearingType hearingType = HearingType.hearingType().withId(HEARING_TYPE.getId()).build();
        LocalDate startDate = LocalDate.now();
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, UpdateHearingForListing.class)).willReturn(updateHearingForListing);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());
        given(updateHearingForListing.getCourtRoomId()).willReturn(UUID.randomUUID());
        given(updateHearingForListing.getHearingId()).willReturn(hearingId);

        when(hearingEnrichmentOrchestrator.enrichUpdateHearingForListing(any(), any(), any()))
                .thenReturn(updateHearingForListing);
        final ArgumentCaptor<Envelope> senderJsonEnvelopeCaptor = forClass(Envelope.class);

        final JsonArray prosecutionCasesArray = createArrayBuilder().build();
        given(payload.getJsonArray("prosecutionCases")).willReturn(prosecutionCasesArray);
        mockCourtCentres();

        //when
        listingCommandApi.handleUpdateHearingForListing(envelope);

        //then
        verify(sender, times(1)).send(senderJsonEnvelopeCaptor.capture());
        verify(jsonObjectConverter, never()).convert(any(), eq(ProsecutionCases.class));
    }

    @Test
    public void shouldUpdateHearingsForListing() {
        String jsonString = getPayload("listing.command.update-hearings-for-listing.json");
        JsonReader jsonReader = createReader(new StringReader(jsonString));
        final JsonObject hearingsJsonObj = jsonReader.readObject();
        final JsonArray hearingsJsonArr = hearingsJsonObj.getJsonArray("hearings");

        JsonObjectToObjectConverter jsonConverter = new JsonObjectToObjectConverter(new ObjectMapperProducer().objectMapper());
        ObjectToJsonValueConverter objConverter = new ObjectToJsonValueConverter(new ObjectMapperProducer().objectMapper());

        final JsonObject hearingJsonObj1 = hearingsJsonArr.getJsonObject(0);
        final UpdateHearingForListing hearing1 = jsonConverter.convert(hearingJsonObj1, UpdateHearingForListing.class);
        final List<ProsecutionCases> prosecutionCases1 =
                hearingJsonObj1.getJsonArray("prosecutionCases").stream().map(
                        p -> jsonConverter.convert((JsonObject) p, ProsecutionCases.class)).toList();

        final JsonObject hearingJsonObj2 = hearingsJsonArr.getJsonObject(1);
        final UpdateHearingForListing hearing2 = jsonConverter.convert(hearingJsonObj2, UpdateHearingForListing.class);
        final List<ProsecutionCases> prosecutionCases2 =
                hearingJsonObj2.getJsonArray("prosecutionCases").stream().map(
                        p -> jsonConverter.convert((JsonObject) p, ProsecutionCases.class)).toList();

        // Mock the court centre factory to return court centre details
        CourtCentreDetails courtCentreDetails = CourtCentreDetails.courtCentreDetails()
                .withDefaultDuration(30)
                .build();
        given(courtCentreFactory.getCourtCentreDetailsById(any(), eq(envelope)))
                .willReturn(Map.of(hearing1.getCourtCentreId(), courtCentreDetails));

        // Mock the enrichment orchestrator
        given(hearingEnrichmentOrchestrator.enrichUpdateHearingForListing(eq(hearing1), eq(envelope), eq(courtCentreDetails)))
                .willReturn(hearing1);
        given(hearingEnrichmentOrchestrator.enrichUpdateHearingForListing(eq(hearing2), eq(envelope), eq(courtCentreDetails)))
                .willReturn(hearing2);

        // Mock the JSON conversions
        given(envelope.payloadAsJsonObject()).willReturn(hearingsJsonObj);
        given(jsonObjectConverter.convert(hearingJsonObj1, UpdateHearingForListing.class)).willReturn(hearing1);
        given(jsonObjectConverter.convert(hearingJsonObj2, UpdateHearingForListing.class)).willReturn(hearing2);
        
        // Mock prosecution cases conversions
        AtomicInteger idx = new AtomicInteger();
        hearingJsonObj1.getJsonArray("prosecutionCases").forEach(
                pc -> given(jsonObjectConverter.convert((JsonObject) pc, ProsecutionCases.class))
                        .willReturn(prosecutionCases1.get(idx.getAndIncrement())));
        idx.set(0);
        hearingJsonObj2.getJsonArray("prosecutionCases").forEach(
                pc -> given(jsonObjectConverter.convert((JsonObject) pc, ProsecutionCases.class))
                        .willReturn(prosecutionCases2.get(idx.getAndIncrement())));

        // Mock the object to JSON conversion
        given(objectToJsonValueConverter.convert(any(UpdateHearingForListingEnriched.class)))
                .willReturn(JsonObjects.createObjectBuilder().add("test", "value").build());

        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());
        
        final ArgumentCaptor<Envelope> senderJsonEnvelopeCaptor = forClass(Envelope.class);
        
        // When
        listingCommandApi.handleUpdateHearingsForListing(envelope);

        // Then
        verify(sender, times(1)).send(senderJsonEnvelopeCaptor.capture());
        verify(jsonObjectConverter, times(1)).convert(hearingJsonObj1, UpdateHearingForListing.class);
        verify(jsonObjectConverter, times(1)).convert(hearingJsonObj2, UpdateHearingForListing.class);
        verify(hearingEnrichmentOrchestrator, times(1)).enrichUpdateHearingForListing(hearing1, envelope, courtCentreDetails);
        verify(hearingEnrichmentOrchestrator, times(1)).enrichUpdateHearingForListing(hearing2, envelope, courtCentreDetails);
        
        // Verify prosecution cases were converted
        hearingJsonObj1.getJsonArray("prosecutionCases").forEach(
                pc -> verify(jsonObjectConverter, times(2)).convert((JsonObject) pc, ProsecutionCases.class));
        hearingJsonObj2.getJsonArray("prosecutionCases").forEach(
                pc -> verify(jsonObjectConverter, times(2)).convert((JsonObject) pc, ProsecutionCases.class));
    }


    @Test
    void shouldThrowBadRequestException_WhenStartDateGreaterThanEndDate() {

        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.minusDays(1);
        //given
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, UpdateHearingForListing.class)).willReturn(updateHearingForListing);
        given(updateHearingForListing.getStartDate()).willReturn(startDate);
        given(updateHearingForListing.getEndDate()).willReturn(endDate);

        //when
        BadRequestException exception = assertThrows(BadRequestException.class, () -> {
            listingCommandApi.handleUpdateHearingForListing(envelope);
        });
        assertThat(exception.getMessage(), is("startDate must be smaller than endDate"));
    }

    @Test
    void shouldThrowBadRequestException_WhenWeekCommencingStartDateGreaterThanWeekCommencingEndDate() {

        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.minusDays(1);
        //given
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, UpdateHearingForListing.class)).willReturn(updateHearingForListing);
        given(updateHearingForListing.getWeekCommencingStartDate()).willReturn(startDate);
        given(updateHearingForListing.getWeekCommencingEndDate()).willReturn(endDate);

        //when
        BadRequestException exception = assertThrows(BadRequestException.class, () -> {
            listingCommandApi.handleUpdateHearingForListing(envelope);
        });
        assertThat(exception.getMessage(), is("Week commencing start date must be smaller than week commencing end date"));
    }

    @Test
    public void shouldVacateTheTrial() {

        //given
        UUID hearingId = randomUUID();
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, VacateTrialEnriched.class)).willReturn(vacateTrialEnriched);
        given(vacateTrialEnriched.getHearingId()).willReturn(hearingId);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        final ArgumentCaptor<Envelope> senderJsonEnvelopeCaptor = forClass(Envelope.class);
        //when
        listingCommandApi.handleVacateTrial(envelope);

        //then
        verify(sender, times(1)).send(senderJsonEnvelopeCaptor.capture());
    }

    /** Stubs the request-body fields shared by every move-hearing-to-past-date test (courtRoomId now mandatory, main-contract aligned). */
    private void givenMovePayload(final UUID hearingId, final UUID courtCentreId, final UUID courtRoomId,
                                  final String startDateTime, final String endDateTime) {
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getString("courtCentreId")).willReturn(courtCentreId.toString());
        given(payload.getString("courtRoomId")).willReturn(courtRoomId.toString());
        given(payload.getString("startDateTime")).willReturn(startDateTime);
        given(payload.getString("endDateTime")).willReturn(endDateTime);
    }

    @Test
    void shouldRejectMoveHearingToPastDateWhenHearingIdUnknown() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();

        givenMovePayload(hearingId, courtCentreId, courtRoomId, "2026-05-01T10:00:00Z", "2026-05-01T17:00:00Z");
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.empty());

        final MoveHearingToPastDateException thrown = assertThrows(MoveHearingToPastDateException.class,
                () -> listingCommandApi.handleMoveHearingToPastDate(envelope));

        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("HEARING_ID_NOT_FOUND"));
        verify(sender, never()).send(any());
    }

    /**
     * SPRDT-1447: the moved day's duration is endDateTime - startDateTime, sent to courtscheduler and
     * carried on the enrichment, so the handler's endTime (startTime + duration) is the submitted
     * endDateTime. The hearing's previous estimatedMinutes must not be used.
     */
    @Test
    void shouldUseTheSubmittedWindowNotTheHearingEstimateAsTheMovedDayDuration() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final UUID courtScheduleId = randomUUID();
        final LocalDate startDate = LocalDate.now().minusDays(7);
        final ZonedDateTime startInstant = ZonedDateTime.parse(startDate + "T10:30:00Z");
        final ZonedDateTime endInstant = ZonedDateTime.parse(startDate + "T10:50:00Z");

        givenMovePayload(hearingId, courtCentreId, courtRoomId, startInstant.toString(), endInstant.toString());
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());
        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "MAGISTRATES")
                .add("estimatedMinutes", 90)
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));
        given(courtSchedulerServiceAdapter.moveHearingToPastDate(hearingId, courtCentreId, courtRoomId, startInstant, endInstant, 20, "MAGISTRATES"))
                .willReturn(new MoveHearingToPastDateResult(courtScheduleId, courtRoomId.toString(), startDate,
                        startDate + "T10:30:00.000Z", startDate + "T10:50:00.000Z", 20));
        final ArgumentCaptor<Envelope> captor = forClass(Envelope.class);

        listingCommandApi.handleMoveHearingToPastDate(envelope);

        verify(courtSchedulerServiceAdapter).moveHearingToPastDate(hearingId, courtCentreId, courtRoomId, startInstant, endInstant, 20, "MAGISTRATES");
        verify(sender).send(captor.capture());
        final JsonObject sent = (JsonObject) captor.getValue().payload();
        assertThat(sent.getInt("durationInMinutes"), is(20));
        assertThat(sent.getString("sessionStartTime"), is(startDate + "T10:30:00.000Z"));
        assertThat(sent.getString("sessionEndTime"), is(startDate + "T10:50:00.000Z"));
        assertThat(sent.getJsonArray("sessions").getJsonObject(0).getInt("durationInMinutes"), is(20));
    }

    @Test
    public void shouldMoveMagistratesHearingToPastDateEnrichWithSlotDetailsAndSend() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final UUID courtScheduleId = randomUUID();
        final LocalDate startDate = LocalDate.now().minusDays(7);
        final ZonedDateTime startInstant = ZonedDateTime.parse(startDate + "T10:00:00Z");
        final ZonedDateTime endInstant = ZonedDateTime.parse(startDate + "T17:00:00Z");

        givenMovePayload(hearingId, courtCentreId, courtRoomId, startInstant.toString(), endInstant.toString());
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "MAGISTRATES")
                .add("estimatedMinutes", 30)
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final MoveHearingToPastDateResult slot = new MoveHearingToPastDateResult(courtScheduleId,
                "9d324f4f-6c3b-451f-ac1e-f459db781153", startDate, startDate + "T09:00:00Z", startDate + "T17:00:00Z", 30);
        given(courtSchedulerServiceAdapter.moveHearingToPastDate(hearingId, courtCentreId, courtRoomId, startInstant, endInstant, 420, "MAGISTRATES"))
                .willReturn(slot);

        final ArgumentCaptor<Envelope> captor = forClass(Envelope.class);

        listingCommandApi.handleMoveHearingToPastDate(envelope);

        verify(courtSchedulerServiceAdapter).moveHearingToPastDate(hearingId, courtCentreId, courtRoomId, startInstant, endInstant, 420, "MAGISTRATES");
        verify(sender, times(1)).send(captor.capture());
        final JsonObject sent = (JsonObject) captor.getValue().payload();
        assertThat(sent.getString("hearingId"), is(hearingId.toString()));
        assertThat(sent.getString("jurisdiction"), is("MAGISTRATES"));
        assertThat(sent.getString("courtScheduleId"), is(courtScheduleId.toString()));
        assertThat(sent.getString("sessionDate"), is(startDate.toString()));
        assertThat(sent.getString("endDate"), is(startDate.toString()));
        // the submitted 10:00-17:00 window (420), not the hearing's old estimatedMinutes (30)
        assertThat(sent.getInt("durationInMinutes"), is(420));
        assertThat(sent.getJsonArray("sessions").size(), is(1));
        assertThat(sent.getJsonArray("sessions").getJsonObject(0).getString("courtScheduleId"), is(courtScheduleId.toString()));
    }

    @Test
    void shouldRejectMagistratesMoveToFutureDateWithoutCallingCourtScheduler() {
        // Ported validation now applies to MAGS too: listing rejects a future date itself, before
        // courtscheduler is ever called (previously MAGS had no listing-side date check at all).
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final String future = LocalDate.now().plusDays(1).toString();

        givenMovePayload(hearingId, courtCentreId, courtRoomId, future + "T10:00:00Z", future + "T17:00:00Z");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "MAGISTRATES")
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final MoveHearingToPastDateException thrown = assertThrows(MoveHearingToPastDateException.class,
                () -> listingCommandApi.handleMoveHearingToPastDate(envelope));
        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("FUTURE_DATE_NOT_ALLOWED"));
        verify(courtSchedulerServiceAdapter, never()).moveHearingToPastDate(any(), any(), any(), any(), any(), any(), any());
        verify(sender, never()).send(any());
    }

    @Test
    void shouldRejectMoveToTodayWithoutCallingCourtScheduler() {
        // SPRDT-1185: today itself is rejected, not just future dates - now enforced for both jurisdictions.
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final String today = LocalDate.now().toString();

        givenMovePayload(hearingId, courtCentreId, courtRoomId, today + "T10:00:00Z", today + "T17:00:00Z");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "MAGISTRATES")
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final MoveHearingToPastDateException thrown = assertThrows(MoveHearingToPastDateException.class,
                () -> listingCommandApi.handleMoveHearingToPastDate(envelope));
        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("FUTURE_DATE_NOT_ALLOWED"));
        verify(sender, never()).send(any());
    }

    @Test
    void shouldRejectMoveWithInvalidDateWhenStartDateTimeIsMalformed() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();

        // startDateTime is parsed (and fails) before endDateTime is ever read, so only stub the
        // fields actually consulted on this path - an endDateTime stub here would go unused.
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getString("courtCentreId")).willReturn(courtCentreId.toString());
        given(payload.getString("courtRoomId")).willReturn(courtRoomId.toString());
        given(payload.getString("startDateTime")).willReturn("not-a-date");

        final MoveHearingToPastDateException thrown = assertThrows(MoveHearingToPastDateException.class,
                () -> listingCommandApi.handleMoveHearingToPastDate(envelope));
        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("INVALID_DATE"));
        verify(hearingLookupService, never()).findHearing(any(), any());
        verify(sender, never()).send(any());
    }

    @Test
    void shouldRejectMoveWithInvalidDateRangeWhenEndDateTimeBeforeStartDateTime() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();

        givenMovePayload(hearingId, courtCentreId, courtRoomId, "2026-05-01T17:00:00Z", "2026-05-01T10:00:00Z");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "MAGISTRATES")
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final MoveHearingToPastDateException thrown = assertThrows(MoveHearingToPastDateException.class,
                () -> listingCommandApi.handleMoveHearingToPastDate(envelope));
        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("INVALID_DATE_RANGE"));
        verify(sender, never()).send(any());
    }

    @Test
    void shouldRejectMoveWhenStartDateIsMoreThanSixMonthsInThePast() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final String tooOld = LocalDate.now().minusMonths(7).toString();

        givenMovePayload(hearingId, courtCentreId, courtRoomId, tooOld + "T10:00:00Z", tooOld + "T17:00:00Z");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final MoveHearingToPastDateException thrown = assertThrows(MoveHearingToPastDateException.class,
                () -> listingCommandApi.handleMoveHearingToPastDate(envelope));
        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("START_DATE_TOO_OLD"));
        verify(sender, never()).send(any());
    }

    @Test
    void shouldRejectMultiDayCrownRequestWindowWithMultiDayNotAllowed() {
        // Ported from main (D-C/Q5): the request window is a single calendar day for BOTH
        // jurisdictions. Multi-day CROWN payback comes from the hearing's estimate (duration path),
        // not from a multi-day startDateTime/endDateTime range.
        assertMultiDayRequestWindowRejected("CROWN");
    }

    @Test
    void shouldRejectMultiDayMagistratesRequestWindowWithMultiDayNotAllowed() {
        assertMultiDayRequestWindowRejected("MAGISTRATES");
    }

    private void assertMultiDayRequestWindowRejected(final String jurisdictionType) {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final String start = LocalDate.now().minusDays(7).toString();
        final String end = LocalDate.now().minusDays(5).toString();

        givenMovePayload(hearingId, courtCentreId, courtRoomId, start + "T10:00:00Z", end + "T17:00:00Z");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", jurisdictionType)
                .add("estimatedMinutes", 1080)
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final MoveHearingToPastDateException thrown = assertThrows(MoveHearingToPastDateException.class,
                () -> listingCommandApi.handleMoveHearingToPastDate(envelope));
        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("MULTI_DAY_NOT_ALLOWED"));
        verify(courtSchedulerServiceAdapter, never()).moveHearingToPastDate(any(), any(), any(), any(), any(), any(), any());
        verify(sender, never()).send(any());
    }

    @Test
    public void shouldNotSendWhenCourtschedulerFindsNoSessionForMagistratesMove() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final LocalDate startDate = LocalDate.now().minusDays(7);

        givenMovePayload(hearingId, courtCentreId, courtRoomId, startDate + "T10:00:00Z", startDate + "T17:00:00Z");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "MAGISTRATES")
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final JsonObject noSessionBody = Json.createObjectBuilder()
                .add("errorCode", "NO_SESSION_FOUND")
                .add("message", "No suitable sessions are available for the selected date. Please select another date.")
                .build();
        given(courtSchedulerServiceAdapter.moveHearingToPastDate(any(), any(), any(), any(), any(), any(), any()))
                .willThrow(new MoveHearingToPastDateException(422, noSessionBody, "no session"));

        final MoveHearingToPastDateException thrown = assertThrows(MoveHearingToPastDateException.class,
                () -> listingCommandApi.handleMoveHearingToPastDate(envelope));
        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("NO_SESSION_FOUND"));
        verify(sender, never()).send(any());
    }

    /**
     * Regression test: courtscheduler can return 200 OK with an empty sessions[] (a genuine
     * multi-day, duration-sized search that matched nothing - exploratory, prior allocation left intact,
     * NOT an error at the adapter layer). Before this fix, command-api would still try to enrich
     * and send a command built from zero sessions, producing a broken
     * listing.command.move-hearing-to-past-date-enriched (missing courtScheduleId/sessionDate on
     * sessions[0], since the adapter's legacy flat-body fallback fabricated one null session from
     * the empty envelope) that failed schema validation on the handler side. Nothing to enrich must
     * surface as the same NO_SESSION_FOUND failure a single-date miss gets.
     */
    @Test
    void shouldRejectMoveWithNoSessionFoundWhenAdapterReturnsEmptySessions() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final LocalDate startDate = LocalDate.now().minusDays(7);
        final ZonedDateTime startInstant = ZonedDateTime.parse(startDate + "T10:00:00Z");
        final ZonedDateTime endInstant = ZonedDateTime.parse(startDate + "T17:00:00Z");

        givenMovePayload(hearingId, courtCentreId, courtRoomId, startInstant.toString(), endInstant.toString());

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("estimatedMinutes", 1080)
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));
        given(courtSchedulerServiceAdapter.moveHearingToPastDate(hearingId, courtCentreId, courtRoomId, startInstant, endInstant, 420, "CROWN"))
                .willReturn(new MoveHearingToPastDateResult(java.util.List.of()));

        final MoveHearingToPastDateException thrown = assertThrows(MoveHearingToPastDateException.class,
                () -> listingCommandApi.handleMoveHearingToPastDate(envelope));
        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("NO_SESSION_FOUND"));
        verify(sender, never()).send(any());
    }

    @Test
    void shouldMoveCrownHearingToPastDateViaCourtScheduler() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final UUID courtScheduleId = randomUUID();
        final LocalDate startDate = LocalDate.now().minusDays(1);
        final ZonedDateTime startInstant = ZonedDateTime.parse(startDate + "T10:00:00Z");
        final ZonedDateTime endInstant = ZonedDateTime.parse(startDate + "T17:00:00Z");

        givenMovePayload(hearingId, courtCentreId, courtRoomId, startInstant.toString(), endInstant.toString());
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final MoveHearingToPastDateResult slot = new MoveHearingToPastDateResult(courtScheduleId,
                "9d324f4f-6c3b-451f-ac1e-f459db781153", startDate, startDate + "T09:00:00Z", startDate + "T17:00:00Z", null);
        given(courtSchedulerServiceAdapter.moveHearingToPastDate(hearingId, courtCentreId, courtRoomId, startInstant, endInstant, 420, "CROWN"))
                .willReturn(slot);

        final ArgumentCaptor<Envelope> captor = forClass(Envelope.class);

        listingCommandApi.handleMoveHearingToPastDate(envelope);

        verify(courtSchedulerServiceAdapter).moveHearingToPastDate(hearingId, courtCentreId, courtRoomId, startInstant, endInstant, 420, "CROWN");
        verify(sender, times(1)).send(captor.capture());
        final JsonObject sent = (JsonObject) captor.getValue().payload();
        assertThat(sent.getString("hearingId"), is(hearingId.toString()));
        assertThat(sent.getString("jurisdiction"), is("CROWN"));
        assertThat(sent.getString("startDate"), is(startDate.toString()));
        assertThat(sent.getString("courtScheduleId"), is(courtScheduleId.toString()));
        assertThat(sent.getString("courtRoomId"), is("9d324f4f-6c3b-451f-ac1e-f459db781153"));
        assertThat(sent.getString("sessionDate"), is(startDate.toString()));
        // no hearing estimate needed: the duration is the submitted window
        assertThat(sent.getInt("durationInMinutes"), is(420));
    }

    /**
     * If courtscheduler returns several booked sessions, the enrichment must carry EVERY session so the
     * handler re-issues one hearing day per session, each with the submitted window's duration
     * (endDateTime - startDateTime, never the hearing's estimatedMinutes), endDate = last session, and
     * the flat single-day fields mirroring the first session - never the hearing's old day details.
     */
    @Test
    void shouldEnrichEveryBookedSessionWithTheSubmittedWindowDuration() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final UUID schedule1 = randomUUID();
        final UUID schedule2 = randomUUID();
        final UUID schedule3 = randomUUID();
        final UUID bookedRoomId = randomUUID();
        final UUID existingRoomId = randomUUID();
        final LocalDate startDate = LocalDate.now().minusDays(7);
        final ZonedDateTime startInstant = ZonedDateTime.parse(startDate + "T10:00:00Z");
        final ZonedDateTime endInstant = ZonedDateTime.parse(startDate + "T17:00:00Z");

        givenMovePayload(hearingId, courtCentreId, courtRoomId, startInstant.toString(), endInstant.toString());
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("estimatedMinutes", 1080)
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder()
                                .add("hearingDate", LocalDate.now().plusDays(3).toString())
                                .add("startTime", LocalDate.now().plusDays(3) + "T10:30:00Z")
                                .add("durationMinutes", 360)
                                .add("courtRoomId", existingRoomId.toString())))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final MoveHearingToPastDateResult slot = new MoveHearingToPastDateResult(java.util.List.of(
                new MoveHearingToPastDateResult.BookedSession(schedule1, bookedRoomId.toString(), courtCentreId, startDate,
                        startDate + "T09:00:00Z", startDate + "T17:00:00Z", null, false),
                new MoveHearingToPastDateResult.BookedSession(schedule2, bookedRoomId.toString(), courtCentreId, startDate.plusDays(1),
                        startDate.plusDays(1) + "T09:00:00Z", startDate.plusDays(1) + "T17:00:00Z", null, false),
                new MoveHearingToPastDateResult.BookedSession(schedule3, bookedRoomId.toString(), courtCentreId, startDate.plusDays(2),
                        startDate.plusDays(2) + "T09:00:00Z", startDate.plusDays(2) + "T17:00:00Z", null, false)));
        given(courtSchedulerServiceAdapter.moveHearingToPastDate(hearingId, courtCentreId, courtRoomId, startInstant, endInstant, 420, "CROWN"))
                .willReturn(slot);

        final ArgumentCaptor<Envelope> captor = forClass(Envelope.class);

        listingCommandApi.handleMoveHearingToPastDate(envelope);

        verify(courtSchedulerServiceAdapter).moveHearingToPastDate(hearingId, courtCentreId, courtRoomId, startInstant, endInstant, 420, "CROWN");
        verify(sender, times(1)).send(captor.capture());
        final JsonObject sent = (JsonObject) captor.getValue().payload();
        // flat fields = first session, duration = the submitted 10:00-17:00 window, not 1080 / 3
        assertThat(sent.getString("courtScheduleId"), is(schedule1.toString()));
        assertThat(sent.getString("sessionDate"), is(startDate.toString()));
        assertThat(sent.getString("courtRoomId"), is(bookedRoomId.toString()));
        assertThat(sent.getString("sessionStartTime"), is(startDate + "T09:00:00Z"));
        assertThat(sent.getInt("durationInMinutes"), is(420));
        assertThat(sent.getString("endDate"), is(startDate.plusDays(2).toString()));
        // every session carried, in order, each with the submitted window duration
        final javax.json.JsonArray sessions = sent.getJsonArray("sessions");
        assertThat(sessions.size(), is(3));
        assertThat(sessions.getJsonObject(0).getString("courtScheduleId"), is(schedule1.toString()));
        assertThat(sessions.getJsonObject(1).getString("courtScheduleId"), is(schedule2.toString()));
        assertThat(sessions.getJsonObject(2).getString("courtScheduleId"), is(schedule3.toString()));
        assertThat(sessions.getJsonObject(2).getString("sessionDate"), is(startDate.plusDays(2).toString()));
        assertThat(sessions.getJsonObject(2).getString("courtCentreId"), is(courtCentreId.toString()));
        assertThat(sessions.getJsonObject(1).getInt("durationInMinutes"), is(420));
        assertThat(sessions.getJsonObject(1).getBoolean("isDraft"), is(false));
    }

    @Test
    void shouldRejectCrownMoveToFutureDate() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final String future = LocalDate.now().plusDays(1).toString();

        givenMovePayload(hearingId, courtCentreId, courtRoomId, future + "T10:00:00Z", future + "T17:00:00Z");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final MoveHearingToPastDateException thrown = assertThrows(MoveHearingToPastDateException.class,
                () -> listingCommandApi.handleMoveHearingToPastDate(envelope));

        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("FUTURE_DATE_NOT_ALLOWED"));
        verify(courtSchedulerServiceAdapter, never()).moveHearingToPastDate(any(), any(), any(), any(), any(), any(), any());
        verify(sender, never()).send(any());
    }

    @Test
    void shouldChangeCourtRoomForMultidayHearingBuildingChangedDaysFromAdapterResponseByDate() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID requestedCourtRoomId = randomUUID();
        final UUID courtScheduleId2b = randomUUID();
        final UUID courtScheduleId3b = randomUUID();
        final LocalDate d1 = LocalDate.parse("2026-07-14");
        final LocalDate d2 = LocalDate.parse("2026-07-15");
        final LocalDate d3 = LocalDate.parse("2026-07-16");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", d1.toString()))
                        .add(Json.createObjectBuilder().add("hearingDate", d2.toString()))
                        .add(Json.createObjectBuilder().add("hearingDate", d3.toString())))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final JsonArray nonDefaultDays = Json.createArrayBuilder()
                .add(Json.createObjectBuilder()
                        .add("startTime", d2 + "T09:30:00Z")
                        .add("duration", 360)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", requestedCourtRoomId.toString())
                        .add("courtScheduleId", courtScheduleId2b.toString())
                        .add("virtual", true))
                .add(Json.createObjectBuilder()
                        .add("startTime", d3 + "T09:30:00Z")
                        .add("duration", 360)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", requestedCourtRoomId.toString())
                        .add("courtScheduleId", courtScheduleId3b.toString())
                        .add("virtual", true))
                .build();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getJsonArray("nonDefaultDays")).willReturn(nonDefaultDays);
        given(payload.getBoolean("sendNotificationToParties", true)).willReturn(true);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        // Adapter response is returned in REVERSE order to the request, and with a different
        // confirmed room/startTime per day - if the join were positional (booked.get(i) <->
        // nonDefaultDays.get(i)) day2 would incorrectly pick up day3's confirmed values.
        final List<ChangedDaySession> booked = List.of(
                new ChangedDaySession(courtScheduleId3b, "confirmed-room-3", d3, d3 + "T10:00:00Z", 360),
                new ChangedDaySession(courtScheduleId2b, "confirmed-room-2", d2, d2 + "T10:00:00Z", 360)
        );
        given(courtSchedulerServiceAdapter.changeCourtRoomForMultidayHearing(eq(hearingId), any()))
                .willReturn(booked);

        listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope);

        final ArgumentCaptor<List<RequestedChangeDay>> daysCaptor = forClass(List.class);
        verify(courtSchedulerServiceAdapter).changeCourtRoomForMultidayHearing(eq(hearingId), daysCaptor.capture());
        assertThat(daysCaptor.getValue(), is(List.of(
                new RequestedChangeDay(d2, courtScheduleId2b, 360),
                new RequestedChangeDay(d3, courtScheduleId3b, 360))));

        final ArgumentCaptor<Envelope> captor = forClass(Envelope.class);
        verify(sender, times(1)).send(captor.capture());
        final JsonObject sent = (JsonObject) captor.getValue().payload();
        assertThat(sent.getString("hearingId"), is(hearingId.toString()));
        assertThat(sent.getBoolean("sendNotificationToParties"), is(true));

        final JsonArray changedDays = sent.getJsonArray("changedDays");
        assertThat(changedDays.size(), is(2));

        final JsonObject d2Entry = changedDays.stream().map(JsonObject.class::cast)
                .filter(o -> o.getString("hearingDate").equals(d2.toString())).findFirst().orElseThrow();
        assertThat(d2Entry.getString("startTime"), is(d2 + "T10:00:00Z"));
        assertThat(d2Entry.getInt("durationMinutes"), is(360));
        assertThat(d2Entry.getString("courtCentreId"), is(courtCentreId.toString()));
        assertThat(d2Entry.getString("courtRoomId"), is("confirmed-room-2"));
        assertThat(d2Entry.getString("courtScheduleId"), is(courtScheduleId2b.toString()));

        final JsonObject d3Entry = changedDays.stream().map(JsonObject.class::cast)
                .filter(o -> o.getString("hearingDate").equals(d3.toString())).findFirst().orElseThrow();
        assertThat(d3Entry.getString("startTime"), is(d3 + "T10:00:00Z"));
        assertThat(d3Entry.getString("courtRoomId"), is("confirmed-room-3"));
        assertThat(d3Entry.getString("courtScheduleId"), is(courtScheduleId3b.toString()));
    }

    @Test
    void shouldPartitionVirtualDaysToCourtschedulerAndRealDaysToNonDefaultDays() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID realRoomId = randomUUID();
        final UUID virtualRoomId = randomUUID();
        final UUID realScheduleId = randomUUID();
        final UUID virtualScheduleId = randomUUID();
        final LocalDate d1 = LocalDate.parse("2026-07-14");
        final LocalDate d2 = LocalDate.parse("2026-07-15");   // real day (virtual absent)
        final LocalDate d3 = LocalDate.parse("2026-07-16");   // virtual day

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", d1.toString()))
                        .add(Json.createObjectBuilder().add("hearingDate", d2.toString()))
                        .add(Json.createObjectBuilder().add("hearingDate", d3.toString())))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final JsonArray nonDefaultDays = Json.createArrayBuilder()
                // REAL day: no 'virtual' flag, plus the FE's legacy integer courtRoomId that must be ignored.
                .add(Json.createObjectBuilder()
                        .add("startTime", d2 + "T09:00:00Z")
                        .add("duration", 360)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", realRoomId.toString())
                        .add("courtScheduleId", realScheduleId.toString())
                        .add("courtRoomId", 772))
                // VIRTUAL day.
                .add(Json.createObjectBuilder()
                        .add("startTime", d3 + "T09:00:00Z")
                        .add("duration", 360)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", virtualRoomId.toString())
                        .add("courtScheduleId", virtualScheduleId.toString())
                        .add("virtual", true))
                .build();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getJsonArray("nonDefaultDays")).willReturn(nonDefaultDays);
        given(payload.getBoolean("sendNotificationToParties", true)).willReturn(true);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        given(courtSchedulerServiceAdapter.changeCourtRoomForMultidayHearing(eq(hearingId), any()))
                .willReturn(List.of(new ChangedDaySession(virtualScheduleId, "confirmed-room-3", d3, d3 + "T10:00:00Z", 360, true)));

        listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope);

        // Only the VIRTUAL day is sent to courtscheduler.
        final ArgumentCaptor<List<RequestedChangeDay>> daysCaptor = forClass(List.class);
        verify(courtSchedulerServiceAdapter).changeCourtRoomForMultidayHearing(eq(hearingId), daysCaptor.capture());
        assertThat(daysCaptor.getValue(), is(List.of(new RequestedChangeDay(d3, virtualScheduleId, 360))));

        final ArgumentCaptor<Envelope> captor = forClass(Envelope.class);
        verify(sender, times(1)).send(captor.capture());
        final JsonObject sent = (JsonObject) captor.getValue().payload();

        // changedDays holds ONLY the virtual day, resolved from the adapter response - including the
        // booked session's draft state, threaded through so the hearing day doesn't lose isDraft.
        final JsonArray changedDays = sent.getJsonArray("changedDays");
        assertThat(changedDays.size(), is(1));
        assertThat(changedDays.getJsonObject(0).getString("hearingDate"), is(d3.toString()));
        assertThat(changedDays.getJsonObject(0).getString("courtRoomId"), is("confirmed-room-3"));
        assertThat(changedDays.getJsonObject(0).getBoolean("isDraft"), is(true));

        // nonDefaultDays holds ONLY the real day; the legacy integer courtRoomId is dropped, roomId kept.
        final JsonArray enrichedNonDefaultDays = sent.getJsonArray("nonDefaultDays");
        assertThat(enrichedNonDefaultDays.size(), is(1));
        final JsonObject realDay = enrichedNonDefaultDays.getJsonObject(0);
        assertThat(realDay.getString("startTime"), is(d2 + "T09:00:00Z"));
        assertThat(realDay.getInt("durationMinutes"), is(360));
        assertThat(realDay.getString("courtCentreId"), is(courtCentreId.toString()));
        assertThat(realDay.getString("roomId"), is(realRoomId.toString()));
        assertThat(realDay.getString("courtScheduleId"), is(realScheduleId.toString()));
        assertThat(realDay.containsKey("courtRoomId"), is(false));
    }

    @Test
    void shouldNotCallCourtschedulerWhenAllDaysAreReal() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID realRoomId = randomUUID();
        final LocalDate d1 = LocalDate.parse("2026-07-14");
        final LocalDate d2 = LocalDate.parse("2026-07-15");
        final LocalDate d3 = LocalDate.parse("2026-07-16");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", d1.toString()))
                        .add(Json.createObjectBuilder().add("hearingDate", d2.toString()))
                        .add(Json.createObjectBuilder().add("hearingDate", d3.toString())))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final JsonArray nonDefaultDays = Json.createArrayBuilder()
                .add(Json.createObjectBuilder()
                        .add("startTime", d2 + "T09:00:00Z")
                        .add("duration", 360)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", realRoomId.toString())
                        .add("courtScheduleId", randomUUID().toString())
                        .add("virtual", false))
                .build();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getJsonArray("nonDefaultDays")).willReturn(nonDefaultDays);
        given(payload.getBoolean("sendNotificationToParties", true)).willReturn(true);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope);

        verify(courtSchedulerServiceAdapter, never()).changeCourtRoomForMultidayHearing(any(), any());

        final ArgumentCaptor<Envelope> captor = forClass(Envelope.class);
        verify(sender, times(1)).send(captor.capture());
        final JsonObject sent = (JsonObject) captor.getValue().payload();
        assertThat(sent.getJsonArray("changedDays").size(), is(0));
        assertThat(sent.getJsonArray("nonDefaultDays").size(), is(1));
    }

    /**
     * SPRDT-1225: a REAL day whose courtScheduleId differs from the hearing day's CURRENT schedule
     * is a room change onto another session - it must be rebooked in courtscheduler (old session
     * pays back, new session deducted) and travel pre-booked in changedDays, keeping its REQUESTED
     * custom start time, while still being persisted in nonDefaultDays.
     */
    @Test
    void shouldRebookRealDayWhenCourtScheduleIdDiffersFromCurrentHearingDay() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID newRoomId = randomUUID();
        final UUID currentScheduleD2 = randomUUID();
        final UUID newScheduleD2 = randomUUID();
        final LocalDate d1 = LocalDate.parse("2026-07-14");
        final LocalDate d2 = LocalDate.parse("2026-07-15");
        final LocalDate d3 = LocalDate.parse("2026-07-16");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", d1.toString()).add("courtScheduleId", randomUUID().toString()))
                        .add(Json.createObjectBuilder().add("hearingDate", d2.toString()).add("courtScheduleId", currentScheduleD2.toString()))
                        .add(Json.createObjectBuilder().add("hearingDate", d3.toString()).add("courtScheduleId", randomUUID().toString())))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final JsonArray nonDefaultDays = Json.createArrayBuilder()
                .add(Json.createObjectBuilder()
                        .add("startTime", d2 + "T11:00:00Z")
                        .add("duration", 300)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", newRoomId.toString())
                        .add("courtScheduleId", newScheduleD2.toString())
                        .add("virtual", false))
                .build();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getJsonArray("nonDefaultDays")).willReturn(nonDefaultDays);
        given(payload.getBoolean("sendNotificationToParties", true)).willReturn(true);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        // The booked session's startTime (10:00) must NOT replace the real day's requested 11:00.
        given(courtSchedulerServiceAdapter.changeCourtRoomForMultidayHearing(eq(hearingId), any()))
                .willReturn(List.of(new ChangedDaySession(newScheduleD2, "confirmed-room-2", d2, d2 + "T10:00:00Z", 300, false)));

        listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope);

        final ArgumentCaptor<List<RequestedChangeDay>> daysCaptor = forClass(List.class);
        verify(courtSchedulerServiceAdapter).changeCourtRoomForMultidayHearing(eq(hearingId), daysCaptor.capture());
        assertThat(daysCaptor.getValue(), is(List.of(new RequestedChangeDay(d2, newScheduleD2, 300))));

        final ArgumentCaptor<Envelope> captor = forClass(Envelope.class);
        verify(sender, times(1)).send(captor.capture());
        final JsonObject sent = (JsonObject) captor.getValue().payload();

        // Pre-booked into changedDays: new schedule + session room + isDraft, REQUESTED start time.
        final JsonArray changedDays = sent.getJsonArray("changedDays");
        assertThat(changedDays.size(), is(1));
        final JsonObject d2Entry = changedDays.getJsonObject(0);
        assertThat(d2Entry.getString("hearingDate"), is(d2.toString()));
        assertThat(d2Entry.getString("startTime"), is(d2 + "T11:00:00Z"));
        assertThat(d2Entry.getInt("durationMinutes"), is(300));
        assertThat(d2Entry.getString("courtCentreId"), is(courtCentreId.toString()));
        assertThat(d2Entry.getString("courtRoomId"), is("confirmed-room-2"));
        assertThat(d2Entry.getString("courtScheduleId"), is(newScheduleD2.toString()));
        assertThat(d2Entry.getBoolean("isDraft"), is(false));

        // Still persisted as a nonDefaultDay carrying the new schedule.
        final JsonArray enrichedNonDefaultDays = sent.getJsonArray("nonDefaultDays");
        assertThat(enrichedNonDefaultDays.size(), is(1));
        assertThat(enrichedNonDefaultDays.getJsonObject(0).getString("courtScheduleId"), is(newScheduleD2.toString()));
        assertThat(enrichedNonDefaultDays.getJsonObject(0).getString("roomId"), is(newRoomId.toString()));
    }

    /** A real day echoing the hearing day's current schedule keeps the legacy no-booking behaviour. */
    @Test
    void shouldNotRebookRealDayWhenCourtScheduleIdMatchesCurrentHearingDay() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID newRoomId = randomUUID();
        final UUID currentScheduleD2 = randomUUID();
        final LocalDate d1 = LocalDate.parse("2026-07-14");
        final LocalDate d2 = LocalDate.parse("2026-07-15");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", d1.toString()).add("courtScheduleId", randomUUID().toString()))
                        .add(Json.createObjectBuilder().add("hearingDate", d2.toString()).add("courtScheduleId", currentScheduleD2.toString())))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final JsonArray nonDefaultDays = Json.createArrayBuilder()
                .add(Json.createObjectBuilder()
                        .add("startTime", d2 + "T11:00:00Z")
                        .add("duration", 300)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", newRoomId.toString())
                        .add("courtScheduleId", currentScheduleD2.toString())
                        .add("virtual", false))
                .build();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getJsonArray("nonDefaultDays")).willReturn(nonDefaultDays);
        given(payload.getBoolean("sendNotificationToParties", true)).willReturn(true);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope);

        verify(courtSchedulerServiceAdapter, never()).changeCourtRoomForMultidayHearing(any(), any());

        final ArgumentCaptor<Envelope> captor = forClass(Envelope.class);
        verify(sender, times(1)).send(captor.capture());
        final JsonObject sent = (JsonObject) captor.getValue().payload();
        assertThat(sent.getJsonArray("changedDays").size(), is(0));
        assertThat(sent.getJsonArray("nonDefaultDays").size(), is(1));
    }

    /**
     * SPRDT-1225 regression report: the UI omits courtScheduleId (and 'virtual') on a real day when
     * no bookable slot exists for the room/date - e.g. the day's own session is fully consumed. Such
     * a day must be accepted, persisted as-is WITHOUT a courtScheduleId (the aggregate's merge keeps
     * the stored day's existing schedule), and never sent to courtscheduler.
     */
    @Test
    void shouldAcceptRealDayWithoutCourtScheduleIdAndNeverBook() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID roomId = randomUUID();
        final LocalDate d1 = LocalDate.parse("2026-08-10");
        final LocalDate d2 = LocalDate.parse("2026-08-17");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", d1.toString()).add("courtScheduleId", randomUUID().toString()))
                        .add(Json.createObjectBuilder().add("hearingDate", d2.toString()).add("courtScheduleId", randomUUID().toString())))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        // Exact FE shape from the ccm34 repro: no courtScheduleId, no virtual, legacy integer courtRoomId.
        final JsonArray nonDefaultDays = Json.createArrayBuilder()
                .add(Json.createObjectBuilder()
                        .add("startTime", d2 + "T11:00:00Z")
                        .add("duration", 360)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", roomId.toString())
                        .add("courtRoomId", 235))
                .build();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getJsonArray("nonDefaultDays")).willReturn(nonDefaultDays);
        given(payload.getBoolean("sendNotificationToParties", true)).willReturn(true);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope);

        verify(courtSchedulerServiceAdapter, never()).changeCourtRoomForMultidayHearing(any(), any());

        final ArgumentCaptor<Envelope> captor = forClass(Envelope.class);
        verify(sender, times(1)).send(captor.capture());
        final JsonObject sent = (JsonObject) captor.getValue().payload();
        assertThat(sent.getJsonArray("changedDays").size(), is(0));

        final JsonArray enrichedNonDefaultDays = sent.getJsonArray("nonDefaultDays");
        assertThat(enrichedNonDefaultDays.size(), is(1));
        final JsonObject realDay = enrichedNonDefaultDays.getJsonObject(0);
        assertThat(realDay.getString("startTime"), is(d2 + "T11:00:00Z"));
        assertThat(realDay.getInt("durationMinutes"), is(360));
        assertThat(realDay.getString("courtCentreId"), is(courtCentreId.toString()));
        assertThat(realDay.getString("roomId"), is(roomId.toString()));
        assertThat(realDay.containsKey("courtScheduleId"), is(false));
        assertThat(realDay.containsKey("courtRoomId"), is(false));
    }

    /** A virtual day exists to be booked - without a courtScheduleId it is a 422 business error, not an NPE. */
    @Test
    void shouldRejectVirtualDayWithoutCourtScheduleId() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID roomId = randomUUID();
        final LocalDate d2 = LocalDate.parse("2026-07-15");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", "2026-07-14"))
                        .add(Json.createObjectBuilder().add("hearingDate", d2.toString())))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final JsonArray nonDefaultDays = Json.createArrayBuilder()
                .add(Json.createObjectBuilder()
                        .add("startTime", d2 + "T09:30:00Z")
                        .add("duration", 360)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", roomId.toString())
                        .add("virtual", true))
                .build();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getJsonArray("nonDefaultDays")).willReturn(nonDefaultDays);

        final ChangeCourtRoomForMultidayException thrown = assertThrows(ChangeCourtRoomForMultidayException.class,
                () -> listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope));

        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("MISSING_COURT_SCHEDULE_ID"));
        verify(courtSchedulerServiceAdapter, never()).changeCourtRoomForMultidayHearing(any(), any());
        verify(sender, never()).send(any());
    }

    @Test
    void shouldRejectChangeCourtRoomForMultidayHearingWhenHearingIdUnknown() {
        final UUID hearingId = randomUUID();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.empty());

        final ChangeCourtRoomForMultidayException thrown = assertThrows(ChangeCourtRoomForMultidayException.class,
                () -> listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope));

        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("HEARING_ID_NOT_FOUND"));
        verify(courtSchedulerServiceAdapter, never()).changeCourtRoomForMultidayHearing(any(), any());
        verify(sender, never()).send(any());
    }

    @Test
    void shouldRejectChangeCourtRoomForMultidayHearingWhenJurisdictionIsUnsupported() {
        final UUID hearingId = randomUUID();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", "2026-07-14"))
                        .add(Json.createObjectBuilder().add("hearingDate", "2026-07-15")))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final ChangeCourtRoomForMultidayException thrown = assertThrows(ChangeCourtRoomForMultidayException.class,
                () -> listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope));

        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("UNSUPPORTED_JURISDICTION"));
        verify(courtSchedulerServiceAdapter, never()).changeCourtRoomForMultidayHearing(any(), any());
        verify(sender, never()).send(any());
    }

    @Test
    void shouldChangeCourtRoomForMultidayMagistratesHearing() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID requestedCourtRoomId = randomUUID();
        final UUID targetCourtScheduleId = randomUUID();
        final LocalDate d1 = LocalDate.parse("2026-07-14");
        final LocalDate d2 = LocalDate.parse("2026-07-15");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "MAGISTRATES")
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", d1.toString()))
                        .add(Json.createObjectBuilder().add("hearingDate", d2.toString())))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final JsonArray nonDefaultDays = Json.createArrayBuilder()
                .add(Json.createObjectBuilder()
                        .add("startTime", d2 + "T10:00:00Z")
                        .add("duration", 360)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", requestedCourtRoomId.toString())
                        .add("courtScheduleId", targetCourtScheduleId.toString())
                        .add("virtual", true))
                .build();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getJsonArray("nonDefaultDays")).willReturn(nonDefaultDays);
        given(payload.getBoolean("sendNotificationToParties", true)).willReturn(true);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());
        given(courtSchedulerServiceAdapter.changeCourtRoomForMultidayHearing(eq(hearingId), any()))
                .willReturn(List.of(new ChangedDaySession(targetCourtScheduleId, "mags-room-2", d2, d2 + "T10:00:00Z", 360)));

        listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope);

        verify(courtSchedulerServiceAdapter).changeCourtRoomForMultidayHearing(eq(hearingId),
                eq(List.of(new RequestedChangeDay(d2, targetCourtScheduleId, 360))));
        final ArgumentCaptor<Envelope> captor = forClass(Envelope.class);
        verify(sender, times(1)).send(captor.capture());
        final JsonObject sent = (JsonObject) captor.getValue().payload();
        assertThat(sent.getString("hearingId"), is(hearingId.toString()));
        final JsonArray changedDays = sent.getJsonArray("changedDays");
        assertThat(changedDays.size(), is(1));
        assertThat(changedDays.getJsonObject(0).getString("courtRoomId"), is("mags-room-2"));
        assertThat(changedDays.getJsonObject(0).getString("courtScheduleId"), is(targetCourtScheduleId.toString()));
    }

    @Test
    void shouldRejectChangeCourtRoomForMultidayHearingWhenNotMultiday() {
        final UUID hearingId = randomUUID();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", "2026-07-14")))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final ChangeCourtRoomForMultidayException thrown = assertThrows(ChangeCourtRoomForMultidayException.class,
                () -> listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope));

        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("NOT_MULTIDAY_HEARING"));
        verify(courtSchedulerServiceAdapter, never()).changeCourtRoomForMultidayHearing(any(), any());
        verify(sender, never()).send(any());
    }

    @Test
    void shouldRejectChangeCourtRoomForMultidayHearingWhenDuplicateDayDates() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final UUID courtScheduleIdA = randomUUID();
        final UUID courtScheduleIdB = randomUUID();
        final LocalDate d2 = LocalDate.parse("2026-07-15");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", "2026-07-14"))
                        .add(Json.createObjectBuilder().add("hearingDate", d2.toString())))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final JsonArray nonDefaultDays = Json.createArrayBuilder()
                .add(Json.createObjectBuilder()
                        .add("startTime", d2 + "T09:30:00Z")
                        .add("duration", 360)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", courtRoomId.toString())
                        .add("courtScheduleId", courtScheduleIdA.toString())
                        .add("virtual", true))
                .add(Json.createObjectBuilder()
                        .add("startTime", d2 + "T14:00:00Z")
                        .add("duration", 360)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", courtRoomId.toString())
                        .add("courtScheduleId", courtScheduleIdB.toString())
                        .add("virtual", true))
                .build();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getJsonArray("nonDefaultDays")).willReturn(nonDefaultDays);

        final ChangeCourtRoomForMultidayException thrown = assertThrows(ChangeCourtRoomForMultidayException.class,
                () -> listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope));

        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("DUPLICATE_DAY_DATES"));
        verify(courtSchedulerServiceAdapter, never()).changeCourtRoomForMultidayHearing(any(), any());
        verify(sender, never()).send(any());
    }

    @Test
    void shouldPropagateAdapterExceptionAndNotSendWhenCourtschedulerRejectsChangeCourtRoom() {
        final UUID hearingId = randomUUID();
        final UUID courtCentreId = randomUUID();
        final UUID courtRoomId = randomUUID();
        final UUID courtScheduleId = randomUUID();
        final LocalDate d2 = LocalDate.parse("2026-07-15");

        final JsonObject hearing = Json.createObjectBuilder()
                .add("id", hearingId.toString())
                .add("jurisdictionType", "CROWN")
                .add("hearingDays", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder().add("hearingDate", "2026-07-14"))
                        .add(Json.createObjectBuilder().add("hearingDate", d2.toString())))
                .build();
        given(hearingLookupService.findHearing(hearingId, envelope)).willReturn(Optional.of(hearing));

        final JsonArray nonDefaultDays = Json.createArrayBuilder()
                .add(Json.createObjectBuilder()
                        .add("startTime", d2 + "T09:30:00Z")
                        .add("duration", 360)
                        .add("courtCentreId", courtCentreId.toString())
                        .add("roomId", courtRoomId.toString())
                        .add("courtScheduleId", courtScheduleId.toString())
                        .add("virtual", true))
                .build();

        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId")).willReturn(hearingId.toString());
        given(payload.getJsonArray("nonDefaultDays")).willReturn(nonDefaultDays);

        final JsonObject noSessionBody = Json.createObjectBuilder()
                .add("errorCode", "NO_SESSION_FOUND")
                .add("message", "No court-schedule session found")
                .build();
        given(courtSchedulerServiceAdapter.changeCourtRoomForMultidayHearing(any(), any()))
                .willThrow(new ChangeCourtRoomForMultidayException(422, noSessionBody, "no session"));

        final ChangeCourtRoomForMultidayException thrown = assertThrows(ChangeCourtRoomForMultidayException.class,
                () -> listingCommandApi.handleChangeCourtRoomForMultidayHearing(envelope));

        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("NO_SESSION_FOUND"));
        verify(sender, never()).send(any());
    }

    @Test
    public void shouldListCourtHearing() {

        //given
        uk.gov.justice.listing.commands.ListCourtHearing listCourtHearing1 = mock(uk.gov.justice.listing.commands.ListCourtHearing.class);
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, uk.gov.justice.listing.commands.ListCourtHearing.class)).willReturn(listCourtHearing1);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        HearingListingNeeds hearing = HearingListingNeeds.hearingListingNeeds()
                .withNonDefaultDays(List.of(
                        uk.gov.justice.core.courts.NonDefaultDay.nonDefaultDay().withCourtScheduleId("123").build()
                ))
                .withType(mock())
                .withCourtCentre(CourtCentre.courtCentre().withId(UUID.randomUUID()).build())
                .build();

        listingCommandApi.handleListCourtHearing(envelope);

        verify(sender).send(any());
    }


    @Test
    public void shouldIssueListNextHearingsEnrichedCommand() {

        final ListNextHearingsV2 listNextHearings = mock(ListNextHearingsV2.class);
        final UUID seedingHearingId = randomUUID();
        final String sittingDay = LocalDate.now().toString();
        final ArgumentCaptor<ListNextHearingsEnrichedV2> payloadCaptor = forClass(ListNextHearingsEnrichedV2.class);

        //given
        when(envelope.payloadAsJsonObject()).thenReturn(payload);
        when(envelope.metadata()).thenReturn(metadataWithRandomUUIDAndName().build());
        when(jsonObjectConverter.convert(payload, ListNextHearingsV2.class)).thenReturn(listNextHearings);
        when(listNextHearings.getSeedingHearing()).thenReturn(SeedingHearing.seedingHearing()
                .withSittingDay(sittingDay)
                .withSeedingHearingId(seedingHearingId)
                .withJurisdictionType(JurisdictionType.CROWN)
                .build());

        final JsonValue finalPayload = mock(JsonValue.class);
        when(objectToJsonValueConverter.convert(payloadCaptor.capture())).thenReturn(finalPayload);

        //when
        listingCommandApi.listNextHearings(envelope);

        //then
        final ListNextHearingsEnrichedV2 value = payloadCaptor.getValue();
        assertThat(value, notNullValue(ListNextHearingsEnrichedV2.class));
        assertThat(value.getListNextHearings(), notNullValue());
        final SeedingHearing seedingHearing = value.getSeedingHearing();
        assertThat(seedingHearing.getSeedingHearingId(), is(seedingHearingId));
        assertThat(seedingHearing.getSittingDay(), is(sittingDay));

    }

    @Test
    public void shouldPublishCourtList() {

        final ArgumentCaptor<JsonEnvelope> senderJsonEnvelopeCaptor = forClass(JsonEnvelope.class);

        listingCommandApi.handlePublishCourtList(envelope);

        verify(sender, times(1)).send(senderJsonEnvelopeCaptor.capture());
    }

    @Test
    public void shouldPublishCourtListForCrownCourtsForwardsAsExpected() {

        listingCommandApi.handlePublishCourtListForCrownCourts(envelope);

        verify(sender).send(envelope);
    }

    @Test
    public void shouldCourtListRequestExportAsExpected() {

        listingCommandApi.handleCourtListRequestExport(envelope);

        verify(sender).send(envelope);
    }

    @Test
    public void shouldListUnscheduledCourtHearingAsExcepted() {

        final ListUnscheduledCourtHearing listUnscheduledCourtHearing = mock(ListUnscheduledCourtHearing.class);
        final ArgumentCaptor<ListUnscheduledCourtHearingEnriched> payloadCaptor = forClass(ListUnscheduledCourtHearingEnriched.class);
        final UUID hearingId1 = randomUUID();
        final UUID hearingId2 = randomUUID();

        when(envelope.payloadAsJsonObject()).thenReturn(payload);
        when(envelope.metadata()).thenReturn(metadataWithRandomUUIDAndName().build());

        when(jsonObjectConverter.convert(payload, ListUnscheduledCourtHearing.class)).thenReturn(listUnscheduledCourtHearing);

        when(listUnscheduledCourtHearing.getHearings()).thenReturn(createUnscheduledListingNeeds(hearingId1, hearingId2));
        mockCourtCentres();

        final JsonValue finalPayload = mock(JsonValue.class);
        when(objectToJsonValueConverter.convert(payloadCaptor.capture())).thenReturn(finalPayload);

        // run
        listingCommandApi.handleListUnscheduledCourtHearing(envelope);

        // verify
        final ListUnscheduledCourtHearingEnriched value = payloadCaptor.getValue();
        assertThat(value, notNullValue(ListUnscheduledCourtHearingEnriched.class));
        assertThat(value.getCourtCentresDetails().size(), is(2));
        assertThat(value.getCourtCentresDetails().get(0).getDefaultDuration(), anyOf(is(10), is(20)));
        assertThat(value.getHearings().size(), is(2));
        assertThat(value.getHearings().get(0).getId(), is(hearingId1));
        assertThat(value.getHearings().get(1).getId(), is(hearingId2));

    }

    @Test
    public void shouldListUnscheduledNextHearings() {

        final ListUnscheduledNextHearings listUnscheduledNextHearings = mock(ListUnscheduledNextHearings.class);
        final ArgumentCaptor<ListUnscheduledNextHearingsEnriched> payloadCaptor = forClass(ListUnscheduledNextHearingsEnriched.class);
        final UUID seedHearingId = randomUUID();
        final UUID hearingId1 = randomUUID();
        final UUID hearingId2 = randomUUID();
        final String sittingDay = LocalDate.now().toString();

        when(envelope.payloadAsJsonObject()).thenReturn(payload);
        when(envelope.metadata()).thenReturn(metadataWithRandomUUIDAndName().build());

        when(jsonObjectConverter.convert(payload, ListUnscheduledNextHearings.class)).thenReturn(listUnscheduledNextHearings);

        when(listUnscheduledNextHearings.getHearings()).thenReturn(createUnscheduledListingNeeds(hearingId1, hearingId2));
        when(listUnscheduledNextHearings.getSeedingHearing()).thenReturn(SeedingHearing.seedingHearing()
                .withSeedingHearingId(seedHearingId)
                .withJurisdictionType(JurisdictionType.CROWN)
                .withSittingDay(sittingDay)
                .build());
        mockCourtCentres();

        final JsonValue finalPayload = mock(JsonValue.class);
        when(objectToJsonValueConverter.convert(payloadCaptor.capture())).thenReturn(finalPayload);

        // run
        listingCommandApi.handleListUnscheduledNextCourtHearings(envelope);

        // verify
        final ListUnscheduledNextHearingsEnriched value = payloadCaptor.getValue();
        assertThat(value, notNullValue(ListUnscheduledNextHearingsEnriched.class));
        assertThat(value.getCourtCentresDetails().size(), is(2));
        assertThat(value.getCourtCentresDetails().get(0).getDefaultDuration(), anyOf(is(10), is(20)));
        assertThat(value.getHearings().size(), is(2));
        assertThat(value.getHearings().get(0).getId(), is(hearingId1));
        assertThat(value.getHearings().get(1).getId(), is(hearingId2));
        final SeedingHearing seedingHearing = value.getSeedingHearing();
        assertThat(seedingHearing.getSeedingHearingId(), is(seedHearingId));
        assertThat(seedingHearing.getSittingDay(), is(sittingDay));

    }

    @Test
    public void shouldDeleteNextHearings() {

        final DeleteNextHearings deleteNextHearings = mock(DeleteNextHearings.class);
        final ArgumentCaptor<DefaultEnvelope> senderJsonEnvelopeCaptor = forClass(DefaultEnvelope.class);
        final UUID seedHearingId = randomUUID();
        final String sittingDay = LocalDate.now().toString();
        final JsonObject seedingHearing = JsonObjects.createObjectBuilder()
                .add("seedHearingId", seedHearingId.toString())
                .add("sittingDay", sittingDay)
                .add("jurisdictionType", "CROWN")
                .build();

        when(envelope.payloadAsJsonObject()).thenReturn(payload);
        when(payload.getJsonObject("seedingHearing")).thenReturn(seedingHearing);

        when(envelope.metadata()).thenReturn(metadataWithRandomUUIDAndName().build());

        // run
        listingCommandApi.handleDeleteNextHearings(envelope);

        // verify
        verify(sender).send(senderJsonEnvelopeCaptor.capture());
        final JsonObject jsonPayload = (JsonObject) senderJsonEnvelopeCaptor.getValue().payload();
        assertThat(jsonPayload.getJsonObject("seedingHearing"), is(seedingHearing));

    }


    @Test
    public void shouldCallNonDefaultDayDurationBuilder() {
        final JsonObject hearingSlotsResponse = givenPayload("/listing.command.hearingSlots.stub-data.json");

        final List<JudicialRole> judicialRoles = new ArrayList<>();
        ((JsonObject) hearingSlotsResponse
                .getJsonArray("hearingSlots").get(0))
                .getJsonArray("judiciaries")
                .stream()
                .map(JsonObject.class::cast)
                .forEach(judiciaryJsonObject ->
                        judicialRoles.add(JudicialRole.judicialRole()
                                .withIsBenchChairman(of(judiciaryJsonObject.getBoolean("benchChairman")))
                                .withIsDeputy(of(judiciaryJsonObject.getBoolean("deputy")))
                                .withJudicialId(UUID.fromString(judiciaryJsonObject.getString("judiciaryId")))
                                .withJudicialRoleType(
                                        JudicialRoleType.judicialRoleType()
                                                .withJudiciaryType(judiciaryJsonObject.getString("judiciaryType"))
                                                .build())
                                .build())
                );

        //given
        UUID hearingId = randomUUID();
        HearingType hearingType = HearingType.hearingType().withId(HEARING_TYPE.getId()).build();
        LocalDate startDate = LocalDate.now();
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, UpdateHearingForListing.class)).willReturn(updateHearingForListing);
        given(updateHearingForListing.getCourtRoomId()).willReturn(UUID.randomUUID());
        given(updateHearingForListing.getHearingId()).willReturn(hearingId);
        when(hearingEnrichmentOrchestrator.enrichUpdateHearingForListing(any(), any(), any()))
                .thenReturn(updateHearingForListing);
        mockCourtCentres();

        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        final ArgumentCaptor<Envelope> senderJsonEnvelopeCaptor = forClass(Envelope.class);

        listingCommandApi.handleUpdateHearingForListing(envelope);

        verify(sender).send(senderJsonEnvelopeCaptor.capture());
    }

    @Test
    public void shouldThrowBadRequestExceptionWhenJurisdictionTypeIsMagistratesCourtAndCourtRoomIdIsNull() {
        //given
        UUID hearingId = randomUUID();
        HearingType hearingType = HearingType.hearingType().withId(HEARING_TYPE.getId()).build();
        LocalDate startDate = LocalDate.now();
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, UpdateHearingForListing.class)).willReturn(updateHearingForListing);
        given(updateHearingForListing.getJurisdictionType()).willReturn(MAGISTRATES);
        given(updateHearingForListing.getJurisdictionType()).willReturn(MAGISTRATES);
        given(updateHearingForListing.getHearingId()).willReturn(hearingId);

        when(hearingEnrichmentOrchestrator.enrichUpdateHearingForListing(any(), any(), any()))
                .thenReturn(updateHearingForListing);
        mockCourtCentres();

        assertThrows(BadRequestException.class, () -> listingCommandApi.handleUpdateHearingForListing(envelope));
    }

    @Test
    void shouldPropagateCrownMultiDayExtensionException_andNotSendEvent_when422FromCourtscheduler() {
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, UpdateHearingForListing.class)).willReturn(updateHearingForListing);
        given(updateHearingForListing.getHearingId()).willReturn(randomUUID());
        mockCourtCentres();

        final JsonObject errorBody = JsonObjects.createObjectBuilder()
                .add("errorCode", "NO_AVAILABILITY")
                .add("unavailableDates", createArrayBuilder().add("2026-03-04").add("2026-03-05"))
                .build();
        final uk.gov.moj.cpp.listing.common.crownfallback.CrownMultiDayExtensionException domainFailure =
                new uk.gov.moj.cpp.listing.common.crownfallback.CrownMultiDayExtensionException(
                        422, errorBody, "extendMultiDayHearing returned 422");
        when(hearingEnrichmentOrchestrator.enrichUpdateHearingForListing(any(), any(), any()))
                .thenThrow(domainFailure);

        final uk.gov.moj.cpp.listing.common.crownfallback.CrownMultiDayExtensionException thrown =
                assertThrows(
                        uk.gov.moj.cpp.listing.common.crownfallback.CrownMultiDayExtensionException.class,
                        () -> listingCommandApi.handleUpdateHearingForListing(envelope));

        assertThat(thrown.getHttpStatus(), is(422));
        assertThat(thrown.getErrorCode(), is("NO_AVAILABILITY"));
        verify(sender, never()).send(any(JsonEnvelope.class));
        verify(sender, never()).send(any(Envelope.class));
    }

    @Test
    public void shouldExtendCourtHearing() {

        //given
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(payload.getString("hearingId", null))
                .willReturn(randomUUID().toString());
        given(jsonObjectConverter.convert(payload, ExtendHearingForHearing.class))
                .willReturn(extendHearingForHearing);

        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());

        final ArgumentCaptor<Envelope> senderJsonEnvelopeCaptor = forClass(Envelope.class);

        //when
        listingCommandApi.handleExtendHearingForHearing(envelope);

        //then
        verify(jsonObjectConverter, times(1)).convert(payload, ExtendHearingForHearing.class);
        verify(sender, times(1)).send(senderJsonEnvelopeCaptor.capture());
    }

    @Test
    public void shouldCreateListingNote() {
        final MetadataBuilder metadataBuilder = metadataWithRandomUUID("listing.command.create-listing-note");
        given(envelope.metadata()).willReturn(metadataBuilder.build());

        final ArgumentCaptor<JsonEnvelope> senderJsonEnvelopeCaptor =
                forClass(JsonEnvelope.class);
        listingCommandApi.handleCreateNote(envelope);
        verify(sender).send(senderJsonEnvelopeCaptor.capture());
        assertThat(senderJsonEnvelopeCaptor.getValue().metadata().name(), is("listing.command.create-listing-note"));
    }

    @Test
    public void shouldDeleteListingNote() {
        final JsonEnvelope command = mock(JsonEnvelope.class);
        final MetadataBuilder metadataBuilder = metadataWithRandomUUID("listing.command.handler.delete-listing-note");
        when(command.metadata()).thenReturn(metadataBuilder.build());
        final ArgumentCaptor<JsonEnvelope> senderJsonEnvelopeCaptor = forClass(JsonEnvelope.class);
        listingCommandApi.handleDeleteNote(command);

        verify(sender).send(senderJsonEnvelopeCaptor.capture());
        assertThat(senderJsonEnvelopeCaptor.getValue().metadata().name(), is("listing.command.handler.delete-listing-note"));
    }

    @Test
    public void shouldForwardMigrateCrownHearingsToCourtSchedulesToCommandHandler() {
        final JsonEnvelope command = mock(JsonEnvelope.class);
        final MetadataBuilder metadataBuilder = metadataWithRandomUUID("listing.migrate-crown-hearings-to-courtschedules");
        when(command.metadata()).thenReturn(metadataBuilder.build());
        final JsonObject payload = mock(JsonObject.class);
        when(command.payload()).thenReturn(payload);

        final ArgumentCaptor<Envelope> senderEnvelopeCaptor = forClass(Envelope.class);
        listingCommandApi.handleMigrateCrownHearingsToCourtSchedules(command);

        verify(sender).send(senderEnvelopeCaptor.capture());
        assertThat(senderEnvelopeCaptor.getValue().metadata().name(), is("listing.command.migrate-crown-hearings-to-courtschedules"));
        assertThat(senderEnvelopeCaptor.getValue().payload(), is(payload));
    }

    @Test
    public void shouldEditNote() {
        final JsonEnvelope command = mock(JsonEnvelope.class);
        final MetadataBuilder metadataBuilder = metadataWithRandomUUID("listing.command.handler.edit-listing-note");
        when(command.metadata()).thenReturn(metadataBuilder.build());
        final ArgumentCaptor<JsonEnvelope> senderJsonEnvelopeCaptor = forClass(JsonEnvelope.class);

        listingCommandApi.handleEditNote(command);

        verify(sender).send(senderJsonEnvelopeCaptor.capture());
        assertThat(senderJsonEnvelopeCaptor.getValue().metadata().name(), is("listing.command.handler.edit-listing-note"));

    }

    @Test
    public void shouldHandleMarkUnallocatedHearingAsDuplicate() {
        final Metadata mockMetadata = MetadataBuilderFactory.metadataWithRandomUUIDAndName().build();
        when(envelope.metadata()).thenReturn(mockMetadata);

        listingCommandApi.handleMarkUnallocatedHearingAsDuplicate(envelope);

        verify(sender).send(envelopeArgumentCaptor.capture());
        assertThat(envelopeArgumentCaptor.getValue().metadata().name(), is("listing.command.mark-unallocated-hearing-as-duplicate"));
    }

    @Test
    public void shouldUpdateRelatedHearing() {
        UpdateRelatedHearing updateRelatedHearing = UpdateRelatedHearing.updateRelatedHearing()
                .withSeedingHearing(SeedingHearing.seedingHearing()
                        .withSeedingHearingId(randomUUID())
                        .build())
                .withProsecutionCases(asList(ProsecutionCase.prosecutionCase()
                        .withId(randomUUID())
                        .build()))
                .build();
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, UpdateRelatedHearing.class)).willReturn(updateRelatedHearing);

        final Metadata mockMetadata = MetadataBuilderFactory.metadataWithRandomUUIDAndName().build();
        when(envelope.metadata()).thenReturn(mockMetadata);
        when(payload.getString(anyString())).thenReturn(randomUUID().toString());

        listingCommandApi.updateRelatedHearing(envelope);

        verify(sender).send(envelopeArgumentCaptor.capture());
        assertThat(envelopeArgumentCaptor.getValue().metadata().name(), is("listing.command.update-existing-hearing"));
    }

    @Test
    public void shouldUpdateHearingForListingFromHmi() {

        //given
        UUID hearingId = randomUUID();
        HearingType hearingType = HearingType.hearingType().withId(HEARING_TYPE.getId()).build();
        LocalDate startDate = LocalDate.now();
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, UpdateHearingForListing.class)).willReturn(updateHearingForListing);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());
        given(updateHearingForListing.getCourtRoomId()).willReturn(UUID.randomUUID());
        given(updateHearingForListing.getHearingId()).willReturn(hearingId);
        when(hearingEnrichmentOrchestrator.enrichUpdateHearingForListing(any(), any(), any()))
                .thenReturn(updateHearingForListing);
        given(courtCentreFactory.getCourtCentre(any(), any())).willReturn(CourtCentreDetails.courtCentreDetails().build());
        mockCourtCentres();

        final ArgumentCaptor<Envelope> senderJsonEnvelopeCaptor = forClass(Envelope.class);

        final JsonArray prosecutionCasesArray = createArrayBuilder().build();
        given(payload.getJsonArray("prosecutionCases")).willReturn(prosecutionCasesArray);

        //when
        listingCommandApi.handleUpdateHearingForListing(envelope);

        //then
        verify(sender, times(1)).send(senderJsonEnvelopeCaptor.capture());
        verify(jsonObjectConverter, never()).convert(any(), eq(ProsecutionCases.class));
    }

    @Test
    public void shouldHandleListingCommandDeleteHearing() {
        final Metadata mockMetadata = MetadataBuilderFactory.metadataWithRandomUUIDAndName().build();
        when(envelope.metadata()).thenReturn(mockMetadata);

        listingCommandApi.handleDeleteHearing(envelope);

        verify(sender).send(envelopeArgumentCaptor.capture());
        assertThat(envelopeArgumentCaptor.getValue().metadata().name(), is("listing.command.delete-hearing"));
    }

    @Test
    public void shouldHandleUpdateHearingAddCaseBdf() {
        final Metadata mockMetadata = MetadataBuilderFactory.metadataWithRandomUUIDAndName().build();
        when(envelope.metadata()).thenReturn(mockMetadata);

        listingCommandApi.handleUpdateHearingAddCaseBdf(envelope);

        verify(sender).send(envelopeArgumentCaptor.capture());
        assertThat(envelopeArgumentCaptor.getValue().metadata().name(), is("listing.command.update-hearing-add-case-bdf"));
    }

    @Test
    public void shouldHandleDeletePreviousHearingsAndCreateNextHearing() {
        final Metadata mockMetadata = MetadataBuilderFactory.metadataWithRandomUUIDAndName().build();
        when(envelope.metadata()).thenReturn(mockMetadata);

        listingCommandApi.handleDeletePreviousHearingsAndCreateNextHearing(envelope);

        verify(sender).send(envelopeArgumentCaptor.capture());
        assertThat(envelopeArgumentCaptor.getValue().metadata().name(), is("listing.command.delete-previous-hearings-and-create-next-hearing"));
    }

    private List<HearingUnscheduledListingNeeds> createUnscheduledListingNeeds(final UUID hearingId1, final UUID hearingId2) {
        return Arrays.asList(
                HearingUnscheduledListingNeeds.hearingUnscheduledListingNeeds()
                        .withCourtCentre(CourtCentre.courtCentre().withId(randomUUID()).build())
                        .withId(hearingId1)
                        .build(),
                HearingUnscheduledListingNeeds.hearingUnscheduledListingNeeds()
                        .withCourtCentre(CourtCentre.courtCentre().withId(randomUUID()).build())
                        .withId(hearingId2)
                        .build());
    }

    private void mockCourtCentres() {
        when(courtCentreFactory.getCourtCentre(any(), eq(envelope))).thenReturn(
                CourtCentreDetails.courtCentreDetails().withDefaultDuration(10).build(),
                CourtCentreDetails.courtCentreDetails().withDefaultDuration(20).build());
    }

    // ---------------------------------------------------------------------------------
    // LPT-2405 existing-hearing flow: the command carries no hearing type, so it is read
    // from the stored hearing before the shared gates are applied.
    // ---------------------------------------------------------------------------------

    private UpdateRelatedHearing updateRelatedHearingCommand() {
        return UpdateRelatedHearing.updateRelatedHearing()
                .withSeedingHearing(SeedingHearing.seedingHearing().withSeedingHearingId(randomUUID()).build())
                .withProsecutionCases(asList(ProsecutionCase.prosecutionCase().withId(randomUUID()).build()))
                .build();
    }

    private void givenAnUpdateRelatedHearingCommand() {
        given(envelope.payloadAsJsonObject()).willReturn(payload);
        given(jsonObjectConverter.convert(payload, UpdateRelatedHearing.class)).willReturn(updateRelatedHearingCommand());
        when(envelope.metadata()).thenReturn(MetadataBuilderFactory.metadataWithRandomUUIDAndName().build());
        when(payload.getString(anyString())).thenReturn(randomUUID().toString());
    }

    private UpdateExistingHearing captureSentCommand() {
        final ArgumentCaptor<UpdateExistingHearing> captor = ArgumentCaptor.forClass(UpdateExistingHearing.class);
        verify(objectToJsonValueConverter).convert(captor.capture());
        return captor.getValue();
    }

    @Test
    public void shouldInheritTierAndListTypeOntoAnExistingHearing() {
        givenAnUpdateRelatedHearingCommand();

        final JsonObject storedHearing = Json.createObjectBuilder()
                .add("type", Json.createObjectBuilder()
                        .add("id", randomUUID().toString())
                        .add("description", "Trial"))
                .add("jurisdictionType", "CROWN")
                .build();
        given(hearingLookupService.findHearing(any(), any())).willReturn(Optional.of(storedHearing));
        given(ptphDetailEnrichmentService.resolveForExistingHearing(any(), any(), any(), any()))
                .willReturn(Optional.of(new PtphDetail("TIER_3", "TYPE_1_FIXED", "Vulnerable witness")));

        listingCommandApi.updateRelatedHearing(envelope);

        final UpdateExistingHearing sent = captureSentCommand();
        assertThat(sent.getTier(), is("TIER_3"));
        assertThat(sent.getListType(), is("TYPE_1_FIXED"));
        assertThat(sent.getKeyReason(), is("Vulnerable witness"));
    }

    @Test
    public void shouldSendTheCommandWithoutPtphDetailWhenNothingIsInherited() {
        givenAnUpdateRelatedHearingCommand();

        final JsonObject storedHearing = Json.createObjectBuilder()
                .add("type", Json.createObjectBuilder().add("id", randomUUID().toString()))
                .add("jurisdictionType", "CROWN")
                .build();
        given(hearingLookupService.findHearing(any(), any())).willReturn(Optional.of(storedHearing));
        given(ptphDetailEnrichmentService.resolveForExistingHearing(any(), any(), any(), any()))
                .willReturn(Optional.empty());

        listingCommandApi.updateRelatedHearing(envelope);

        final UpdateExistingHearing sent = captureSentCommand();
        assertThat(sent.getTier(), is(nullValue()));
        assertThat(sent.getListType(), is(nullValue()));
        assertThat(sent.getKeyReason(), is(nullValue()));
    }

    /**
     * The hearing id comes from a result prompt, so it is not guaranteed to exist in listing.
     * The command must still be sent; only the inheritance is skipped.
     */
    @Test
    public void shouldNotAskForPtphDetailWhenTheExistingHearingIsNotFound() {
        givenAnUpdateRelatedHearingCommand();
        given(hearingLookupService.findHearing(any(), any())).willReturn(Optional.empty());

        listingCommandApi.updateRelatedHearing(envelope);

        verify(ptphDetailEnrichmentService, never()).resolveForExistingHearing(any(), any(), any(), any());
        assertThat(captureSentCommand().getTier(), is(nullValue()));
    }

    @Test
    public void shouldNotAskForPtphDetailWhenTheStoredHearingHasNoType() {
        givenAnUpdateRelatedHearingCommand();
        given(hearingLookupService.findHearing(any(), any()))
                .willReturn(Optional.of(Json.createObjectBuilder().add("jurisdictionType", "CROWN").build()));

        listingCommandApi.updateRelatedHearing(envelope);

        verify(ptphDetailEnrichmentService, never()).resolveForExistingHearing(any(), any(), any(), any());
        assertThat(captureSentCommand().getTier(), is(nullValue()));
    }

    /**
     * A stored hearing with no jurisdiction recorded must not blow up — it is passed through as
     * null and the Crown-trial gate rejects it.
     */
    @Test
    public void shouldTolerateAStoredHearingWithoutAJurisdictionType() {
        givenAnUpdateRelatedHearingCommand();
        given(hearingLookupService.findHearing(any(), any()))
                .willReturn(Optional.of(Json.createObjectBuilder()
                        .add("type", Json.createObjectBuilder().add("id", randomUUID().toString()))
                        .build()));
        given(ptphDetailEnrichmentService.resolveForExistingHearing(isNull(), any(), any(), any()))
                .willReturn(Optional.empty());

        listingCommandApi.updateRelatedHearing(envelope);

        verify(ptphDetailEnrichmentService).resolveForExistingHearing(isNull(), any(), any(), any());
        assertThat(captureSentCommand().getTier(), is(nullValue()));
    }

    @Test
    public void shouldCheckEveryHearingOfABatchForWeekCommencingSessionMisuseBeforeAnyHearingIsEnriched() {
        final JsonObject hearingsJsonObj = createReader(new StringReader(getPayload("listing.command.update-hearings-for-listing.json"))).readObject();
        final JsonArray hearingsJsonArr = hearingsJsonObj.getJsonArray("hearings");
        final JsonObjectToObjectConverter jsonConverter = new JsonObjectToObjectConverter(new ObjectMapperProducer().objectMapper());
        final UpdateHearingForListing hearing1 = jsonConverter.convert(hearingsJsonArr.getJsonObject(0), UpdateHearingForListing.class);
        final UpdateHearingForListing hearing2 = jsonConverter.convert(hearingsJsonArr.getJsonObject(1), UpdateHearingForListing.class);
        given(envelope.payloadAsJsonObject()).willReturn(hearingsJsonObj);
        given(jsonObjectConverter.convert(hearingsJsonArr.getJsonObject(0), UpdateHearingForListing.class)).willReturn(hearing1);
        given(jsonObjectConverter.convert(hearingsJsonArr.getJsonObject(1), UpdateHearingForListing.class)).willReturn(hearing2);
        lenient().doThrow(new BadRequestException("a week commencing session cannot be combined with another session"))
                .when(hearingEnrichmentOrchestrator).rejectWeekCommencingSessionMisuse(hearing2);

        assertThrows(BadRequestException.class, () -> listingCommandApi.handleUpdateHearingsForListing(envelope));

        verify(hearingEnrichmentOrchestrator).rejectWeekCommencingSessionMisuse(hearing1);
        verify(hearingEnrichmentOrchestrator).rejectWeekCommencingSessionMisuse(hearing2);
        verify(hearingEnrichmentOrchestrator, never()).enrichUpdateHearingForListing(any(UpdateHearingForListing.class), any(), any());
        verify(sender, never()).send(any());
    }

    @Test
    public void shouldNotRunTheBatchCheckWhenTheBatchHoldsOneHearing() {
        final JsonObject twoHearings = createReader(new StringReader(getPayload("listing.command.update-hearings-for-listing.json"))).readObject();
        final JsonObject onlyHearingJson = twoHearings.getJsonArray("hearings").getJsonObject(0);
        final JsonObject oneHearing = JsonObjects.createObjectBuilder().add("hearings", JsonObjects.createArrayBuilder().add(onlyHearingJson)).build();
        final JsonObjectToObjectConverter jsonConverter = new JsonObjectToObjectConverter(new ObjectMapperProducer().objectMapper());
        final UpdateHearingForListing hearing = jsonConverter.convert(onlyHearingJson, UpdateHearingForListing.class);
        final CourtCentreDetails courtCentreDetails = CourtCentreDetails.courtCentreDetails().withDefaultDuration(30).build();
        given(envelope.payloadAsJsonObject()).willReturn(oneHearing);
        given(envelope.metadata()).willReturn(metadataWithRandomUUIDAndName().build());
        given(jsonObjectConverter.convert(onlyHearingJson, UpdateHearingForListing.class)).willReturn(hearing);
        onlyHearingJson.getJsonArray("prosecutionCases").forEach(
                pc -> given(jsonObjectConverter.convert((JsonObject) pc, ProsecutionCases.class)).willReturn(jsonConverter.convert((JsonObject) pc, ProsecutionCases.class)));
        given(courtCentreFactory.getCourtCentreDetailsById(any(), eq(envelope))).willReturn(Map.of(hearing.getCourtCentreId(), courtCentreDetails));
        given(hearingEnrichmentOrchestrator.enrichUpdateHearingForListing(hearing, envelope, courtCentreDetails)).willReturn(hearing);
        given(objectToJsonValueConverter.convert(any(UpdateHearingForListingEnriched.class))).willReturn(JsonObjects.createObjectBuilder().add("test", "value").build());

        listingCommandApi.handleUpdateHearingsForListing(envelope);

        verify(hearingEnrichmentOrchestrator, never()).rejectWeekCommencingSessionMisuse(any(UpdateHearingForListing.class));
        verify(hearingEnrichmentOrchestrator).enrichUpdateHearingForListing(hearing, envelope, courtCentreDetails);
        verify(sender).send(any());
    }
}
