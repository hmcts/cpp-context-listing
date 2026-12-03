package uk.gov.moj.cpp.listing.event.processor.xhibit;

import static java.time.ZonedDateTime.parse;
import static java.util.UUID.randomUUID;
import static uk.gov.justice.services.messaging.JsonObjects.createObjectBuilder;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.justice.services.messaging.Envelope.metadataBuilder;
import static uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom;
import static uk.gov.moj.cpp.listing.event.utils.FileUtil.givenPayload;

import uk.gov.justice.services.common.converter.JsonObjectToObjectConverter;
import uk.gov.justice.services.common.converter.ObjectToJsonObjectConverter;
import uk.gov.justice.services.common.util.UtcClock;
import uk.gov.justice.services.core.sender.Sender;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.Metadata;
import uk.gov.justice.services.test.utils.framework.api.JsonObjectConvertersFactory;
import uk.gov.moj.cpp.listing.domain.xhibit.PublishCourtListType;
import uk.gov.moj.cpp.listing.event.processor.util.HearingObjectsListingToCoreConverter;
import uk.gov.moj.cpp.listing.event.processor.xhibit.courtlist.PublishCourtListRequestParameters;
import uk.gov.moj.cpp.listing.query.view.service.ProgressionService;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.UUID;

import javax.json.JsonObject;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class PublishCourtListCommandSenderTest {

    @Mock
    Sender sender;

    @Spy
    private UtcClock utcClock = new UtcClock();

    @Spy
    private ObjectToJsonObjectConverter objectToJsonObjectConverter = new JsonObjectConvertersFactory().objectToJsonObjectConverter();

    @Spy
    private HearingObjectsListingToCoreConverter hearingObjectsListingToCoreConverter = new HearingObjectsListingToCoreConverter();

    @Spy
    private JsonObjectToObjectConverter jsonObjectConverter = new JsonObjectConvertersFactory().jsonObjectToObjectConverter();

    @InjectMocks
    PublishCourtListCommandSender publishCourtListCommandSender;

    @Captor
    private ArgumentCaptor<JsonEnvelope> envelopeArgumentCaptor;

    @Mock
    ProgressionService progressionService;

    @Test
    public void shouldSendPublicMessageWithTheDailyListXML_WhenRequestIsForDRAFT() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final String mockFileContent = "FILE_CONTENT";
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.DRAFT,
                requestedTime,
                true
        );
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.DRAFT.name())
                .add("startDate", startDate.toString())
                .add("requestedTime", requestedTime.toString())
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);

        publishCourtListCommandSender.publishPublicMessageWithDailyList(tEnvelope, parameters, mockFileContent);

        verify(sender).send(envelopeArgumentCaptor.capture());

        final JsonEnvelope value = envelopeArgumentCaptor.getValue();

        assertThat(value.metadata().name(), is("public.listing.court-daily-list"));

        final JsonObject jsonObject = value.payloadAsJsonObject();

        assertThat(jsonObject.getString("courtCentreId"), is(courtCentreId.toString()));
        assertThat(jsonObject.getString("dailyListDocument"), is(mockFileContent));
    }


    @Test
    public void shouldSendPublicMessageWithTheDailyListXML_WhenRequestIsForFINAL() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final String mockFileContent = "FILE_CONTENT";
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.FINAL,
                requestedTime,
                true
        );
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.FINAL.name())
                .add("startDate", startDate.toString())
                .add("requestedTime", requestedTime.toString())
                .add("sendNotificationToParties", true)
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);

        publishCourtListCommandSender.publishPublicMessageWithDailyList(tEnvelope, parameters, mockFileContent);

        verify(sender).send(envelopeArgumentCaptor.capture());

        final JsonEnvelope value = this.envelopeArgumentCaptor.getValue();

        assertThat(value.metadata().name(), is("public.listing.court-daily-list"));

        final JsonObject jsonObject = value.payloadAsJsonObject();

        assertThat(jsonObject.getString("courtCentreId"), is(courtCentreId.toString()));
        assertThat(jsonObject.getString("dailyListDocument"), is(mockFileContent));
    }


    @Test
    public void shouldNotSendPublicMessageXML_WhenRequestIsForOthers() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final String mockFileContent = "FILE_CONTENT";
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.WARN,
                requestedTime,
                true
        );
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.WARN.name())
                .add("startDate", startDate.toString())
                .add("requestedTime", requestedTime.toString())
                .add("sendNotificationToParties", true)
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);

        publishCourtListCommandSender.publishPublicMessageWithDailyList(tEnvelope, parameters, mockFileContent);

        verify(sender, never()).send(envelopeArgumentCaptor.capture());
    }

    @Test
    public void shouldMapDefendantsWithinCourtListJsonToCoreDefendants() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final JsonObject courtListJson = givenPayload("/test-data/listing.event.court-list-export-requested-warn-courtListJson.json");
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final Boolean sendNotificationToParties = true;
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.FIRM,
                requestedTime,
                sendNotificationToParties
        );
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.FIRM.name())
                .add("startDate", startDate.toString())
                .add("requestedTime", requestedTime.toString())
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);

        final Optional<JsonObject> jsonObject = Optional.of(createObjectBuilder().add("caseId", randomUUID().toString()).build());

        when(progressionService.caseExistsByCaseUrn(any(JsonEnvelope.class), any(String.class))).thenReturn(jsonObject);

        publishCourtListCommandSender.publishPublicMessageForCourtList(tEnvelope, parameters, courtListJson);

        verify(sender, times(1)).send(envelopeArgumentCaptor.capture());
        JsonEnvelope jsonEnvelope = envelopeArgumentCaptor.getValue();
        assertThat(jsonEnvelope.metadata().name(), is("public.listing.court-list-published"));
        JsonObject payload = jsonEnvelope.payloadAsJsonObject();
        assertThat(payload, notNullValue());
        verifyCourtListPublicEventDetails(payload, courtCentreId.toString(), startDate.toString(), PublishCourtListType.FIRM.toString(), 4);


    }

    @Test
    public void shouldPublishApplicationHearingWithoutDefendants() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final JsonObject courtListJson = givenPayload("/test-data/listing.event.court-list-export-requested-warn-courtListJson-applicationDefendantWithProsecutionCaseId.json");
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.FIRM,
                requestedTime,
                true
        );
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.FIRM.name())
                .add("startDate", startDate.toString())
                .add("requestedTime", requestedTime.toString())
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);

        publishCourtListCommandSender.publishPublicMessageForCourtList(tEnvelope, parameters, courtListJson);

        verify(sender, times(1)).send(envelopeArgumentCaptor.capture());
        final JsonObject payload = envelopeArgumentCaptor.getValue().payloadAsJsonObject();
        final JsonObject applicationHearing = payload.getJsonArray("courtLists").getJsonObject(0)
                .getJsonArray("hearings").getJsonObject(0);

        assertThat(applicationHearing.containsKey("defendants"), is(false));
        assertThat(applicationHearing.getString("startTime"), is(notNullValue()));
        verify(progressionService, never()).caseExistsByCaseUrn(any(JsonEnvelope.class), any(String.class));
    }

    @Test
    public void shouldPreferProsecutionCaseIdOnDefendantJson_OverCaseIdentifierLookup() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final JsonObject courtListJson = givenPayload("/test-data/listing.event.court-list-export-requested-warn-courtListJson-defendantProsecutionCaseIdTakesPrecedence.json");
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.FIRM,
                requestedTime,
                true
        );
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.FIRM.name())
                .add("startDate", startDate.toString())
                .add("requestedTime", requestedTime.toString())
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);

        final Optional<JsonObject> lookedUpCaseId = Optional.of(createObjectBuilder().add("caseId", "af31eb0f-bcf5-4a8f-822d-18e7a2e0ee03").build());
        when(progressionService.caseExistsByCaseUrn(any(JsonEnvelope.class), any(String.class))).thenReturn(lookedUpCaseId);

        publishCourtListCommandSender.publishPublicMessageForCourtList(tEnvelope, parameters, courtListJson);

        verify(sender, times(1)).send(envelopeArgumentCaptor.capture());
        final JsonObject payload = envelopeArgumentCaptor.getValue().payloadAsJsonObject();
        final JsonObject defendant = payload.getJsonArray("courtLists").getJsonObject(0)
                .getJsonArray("hearings").getJsonObject(0)
                .getJsonArray("defendants").getJsonObject(0);

        assertThat(defendant.getString("prosecutionCaseId"), is("72b9df0f-4c81-4b17-ad3e-cea90833a882"));
    }

    @Test
    public void shouldMapDefendantsWithinCourtListJson_MultipleDefendants() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final JsonObject courtListJson = givenPayload("/test-data/listing.event.court-list-export-requested-warn-courtListJson-multiple.json");
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.FIRM,
                requestedTime,
                Boolean.TRUE
        );
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.FIRM.name())
                .add("startDate", startDate.toString())
                .add("requestedTime", requestedTime.toString())
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);

        final Optional<JsonObject> jsonObject = Optional.of(createObjectBuilder().add("caseId", randomUUID().toString()).build());

        when(progressionService.caseExistsByCaseUrn(any(JsonEnvelope.class), any(String.class))).thenReturn(jsonObject);

        publishCourtListCommandSender.publishPublicMessageForCourtList(tEnvelope, parameters, courtListJson);

        verify(sender, times(1)).send(envelopeArgumentCaptor.capture());
        JsonEnvelope jsonEnvelope = envelopeArgumentCaptor.getValue();
        assertThat(jsonEnvelope.metadata().name(), is("public.listing.court-list-published"));
        JsonObject payload = jsonEnvelope.payloadAsJsonObject();
        assertThat(payload, notNullValue());
        verifyCourtListPublicEventDetails(payload, courtCentreId.toString(), startDate.toString(), PublishCourtListType.FIRM.toString(), 6);

    }

    @Test
    public void shouldNotSendPublicEvent_WhenHearingNoPresentInCourtListJson() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final JsonObject courtListJson = givenPayload("/test-data/listing.event.court-list-export-requested-warn-courtListJson-no-hearings.json");
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.FIRM,
                requestedTime,
                Boolean.TRUE
        );
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.FIRM.name())
                .add("startDate", startDate.toString())
                .add("requestedTime", requestedTime.toString())
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);

        final Optional<JsonObject> jsonObject = Optional.of(createObjectBuilder().add("caseId", randomUUID().toString()).build());

        publishCourtListCommandSender.publishPublicMessageForCourtList(tEnvelope, parameters, courtListJson);

        verify(sender, times(0)).send(envelopeArgumentCaptor.capture());
    }

    @Test
    public void shouldNotSendPublicEvent_WhenCourtListsNotPresentInCourtListJson() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final JsonObject courtListJson = givenPayload("/test-data/listing.event.court-list-export-requested-warn-empty-courtListJson.json");
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.FIRM,
                requestedTime,
                Boolean.TRUE
        );
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.FIRM.name())
                .add("startDate", startDate.toString())
                .add("requestedTime", requestedTime.toString())
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);

        final Optional<JsonObject> jsonObject = Optional.of(createObjectBuilder().add("caseId", randomUUID().toString()).build());

        publishCourtListCommandSender.publishPublicMessageForCourtList(tEnvelope, parameters, courtListJson);

        verify(sender, times(0)).send(envelopeArgumentCaptor.capture());
    }

    @Test
    public void shouldMapDefendantsWithinCourtListJson_MultipleDefendants_ExtraDataInHearings() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final JsonObject courtListJson = givenPayload("/test-data/listing.event.court-list-export-requested-warn-courtListJson-extraHearingData.json");
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.FIRM,
                requestedTime,
                Boolean.TRUE
        );
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.FIRM.name())
                .add("startDate", startDate.toString())
                .add("requestedTime", requestedTime.toString())
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);

        final Optional<JsonObject> jsonObject = Optional.of(createObjectBuilder().add("caseId", randomUUID().toString()).build());

        when(progressionService.caseExistsByCaseUrn(any(JsonEnvelope.class), any(String.class))).thenReturn(jsonObject);

        publishCourtListCommandSender.publishPublicMessageForCourtList(tEnvelope, parameters, courtListJson);

        verify(sender, times(1)).send(envelopeArgumentCaptor.capture());
        JsonEnvelope jsonEnvelope = envelopeArgumentCaptor.getValue();
        assertThat(jsonEnvelope.metadata().name(), is("public.listing.court-list-published"));
        JsonObject payload = jsonEnvelope.payloadAsJsonObject();
        assertThat(payload, notNullValue());
        assertThat(payload.containsKey("extraData1"), Matchers.is(false));
        assertThat(payload.containsValue("extraData1"), Matchers.is(false));
        verifyCourtListPublicEventDetails(payload, courtCentreId.toString(), startDate.toString(), PublishCourtListType.FIRM.toString(), 1);

    }

    /**
     * The unpublished court list carries each case hearing's linkedCases (for the Crown list payload). The public
     * court-list-published event has no such field, so the hearing must still convert and the field be left out.
     */
    @Test
    public void shouldPublishTheCourtListAndLeaveOutLinkedCasesWhenAHearingCarriesThem() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final JsonObject courtListJson = givenPayload("/test-data/listing.event.court-list-export-requested-warn-courtListJson-linkedCases.json");
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.FIRM,
                requestedTime,
                Boolean.TRUE
        );
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .build());

        when(progressionService.caseExistsByCaseUrn(any(JsonEnvelope.class), any(String.class)))
                .thenReturn(Optional.of(createObjectBuilder().add("caseId", randomUUID().toString()).build()));

        publishCourtListCommandSender.publishPublicMessageForCourtList(tEnvelope, parameters, courtListJson);

        verify(sender, times(1)).send(envelopeArgumentCaptor.capture());
        final JsonEnvelope jsonEnvelope = envelopeArgumentCaptor.getValue();
        assertThat(jsonEnvelope.metadata().name(), is("public.listing.court-list-published"));
        final JsonObject payload = jsonEnvelope.payloadAsJsonObject();
        assertThat(payload.toString().contains("linkedCases"), Matchers.is(false));
        verifyCourtListPublicEventDetails(payload, courtCentreId.toString(), startDate.toString(), PublishCourtListType.FIRM.toString(), 1);
    }

    @Test
    public void shouldMapDefendantsWithinCourtListJson_MultipleDefendants_WithApplicationHearing() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final JsonObject courtListJson = givenPayload("/test-data/listing.event.court-list-export-requested-warn-courtListJson-applicationHearingData.json");
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(5),
                PublishCourtListType.FIRM,
                requestedTime,
                Boolean.TRUE
        );
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.FIRM.name())
                .add("startDate", startDate.toString())
                .add("requestedTime", requestedTime.toString())
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);

        final Optional<JsonObject> jsonObject = Optional.of(createObjectBuilder().add("caseId", randomUUID().toString()).build());

        when(progressionService.caseExistsByCaseUrn(any(JsonEnvelope.class), any(String.class))).thenReturn(jsonObject);

        publishCourtListCommandSender.publishPublicMessageForCourtList(tEnvelope, parameters, courtListJson);

        verify(sender, times(1)).send(envelopeArgumentCaptor.capture());
        JsonEnvelope jsonEnvelope = envelopeArgumentCaptor.getValue();
        assertThat(jsonEnvelope.metadata().name(), is("public.listing.court-list-published"));
        JsonObject payload = jsonEnvelope.payloadAsJsonObject();
        assertThat(payload, notNullValue());
        assertThat(payload.containsKey("extraData1"), Matchers.is(false));
        assertThat(payload.containsValue("extraData1"), Matchers.is(false));
        verifyCourtListPublicEventDetails(payload, courtCentreId.toString(), startDate.toString(), PublishCourtListType.FIRM.toString(), 1);

    }

    @Test
    public void shouldSendEndDateInRequestExportCourtListIfItExists() {

        final UUID courtCentreId = randomUUID();
        final UUID courtListId = randomUUID();
        final LocalDate startDate = LocalDate.now();
        final String mockFileContent = "FILE_CONTENT";
        final ZonedDateTime requestedTime = parse("2018-01-02T13:04:05+00:00[UTC]");
        final PublishCourtListRequestParameters parameters = new PublishCourtListRequestParameters(
                courtListId,
                courtCentreId,
                startDate,
                startDate.plusDays(3),
                PublishCourtListType.FINAL,
                requestedTime,
                true
        );
        final LocalDate endDate = startDate.plusDays(3);
        final JsonObject courtListExportRequested = createObjectBuilder()
                .add("courtCentreId", courtCentreId.toString())
                .add("courtListId", courtListId.toString())
                .add("publishCourtListType", PublishCourtListType.FINAL.name())
                .add("startDate", startDate.toString())
                .add("endDate", endDate.toString())
                .add("requestedTime", requestedTime.toString())
                .add("sendNotificationToParties", true)
                .build();
        final Metadata metadata = metadataBuilder()
                .withId(randomUUID())
                .withStreamId(courtListId)
                .withName("DUMMY")
                .withUserId(randomUUID().toString()).build();
        final JsonEnvelope tEnvelope = envelopeFrom(metadata, courtListExportRequested);
        final JsonObject courtListJson = givenPayload("/test-data/listing.event.court-list-export-requested-warn-courtListJson-multiple.json");

        publishCourtListCommandSender.requestExportCourtList(parameters, courtListJson, tEnvelope);

        verify(sender).send(envelopeArgumentCaptor.capture());

        final JsonEnvelope value = this.envelopeArgumentCaptor.getValue();


        final JsonObject jsonObject = value.payloadAsJsonObject();

        assertThat(jsonObject.getString("endDate"), is(endDate.toString()));
    }

    private void verifyCourtListPublicEventDetails(final JsonObject payload, final String courtCentreId, final String startDate, final String publishCourtListType, final int courtListSize){
            assertThat(payload.getString("courtCentreId",null), notNullValue());
            assertThat(payload.getString("courtCentreId",null), is(courtCentreId));
            assertThat(payload.getString("startDate",null), notNullValue());
            assertThat(payload.getString("startDate",null), is(startDate));
            assertThat(payload.getString("publishCourtListType",null), notNullValue());
            assertThat(payload.getString("publishCourtListType",null), is(publishCourtListType));
            assertThat(payload.getJsonArray("courtLists"), Matchers.hasSize(courtListSize));
            payload.getJsonArray("courtLists").getValuesAs(JsonObject.class).stream()
                .forEach(listItem -> assertThat(listItem.getString("sittingDate"), Matchers.anyOf(is("2023-02-20"), is("2023-02-21"))));
    }
}