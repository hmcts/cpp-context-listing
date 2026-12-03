package uk.gov.moj.cpp.listing.query.api;

import static com.jayway.jsonpath.matchers.JsonPathMatchers.withJsonPath;
import static java.time.LocalDate.now;
import static java.util.Arrays.stream;
import static java.util.Objects.nonNull;
import static java.util.Optional.of;
import static java.util.UUID.fromString;
import static java.util.UUID.randomUUID;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toMap;
import static org.apache.commons.io.FileUtils.readLines;
import static org.apache.commons.lang3.RandomStringUtils.randomAlphabetic;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.core.IsEqual.equalTo;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom;
import static uk.gov.justice.services.messaging.JsonObjects.createArrayBuilder;
import static uk.gov.justice.services.messaging.JsonObjects.createObjectBuilder;
import static uk.gov.justice.services.messaging.JsonObjects.createReader;
import static uk.gov.justice.services.messaging.spi.DefaultJsonMetadata.metadataBuilder;
import static uk.gov.justice.services.test.utils.core.matchers.JsonEnvelopeMatcher.jsonEnvelope;
import static uk.gov.justice.services.test.utils.core.matchers.JsonEnvelopeMetadataMatcher.metadata;
import static uk.gov.justice.services.test.utils.core.matchers.JsonEnvelopePayloadMatcher.payloadIsJson;
import static uk.gov.moj.cpp.listing.domain.CourtListType.ALPHABETICAL;
import static uk.gov.moj.cpp.listing.domain.CourtListType.JUDGE;
import static uk.gov.moj.cpp.listing.domain.CourtListType.ONLINE_PUBLIC;
import static uk.gov.moj.cpp.listing.domain.CourtListType.PRISON;
import static uk.gov.moj.cpp.listing.domain.CourtListType.PUBLIC;
import static uk.gov.moj.cpp.listing.domain.CourtListType.USHERS_MAGISTRATE;

import uk.gov.justice.core.courts.CourtApplication;
import uk.gov.justice.core.courts.CourtApplicationType;
import uk.gov.justice.services.adapter.rest.exception.BadRequestException;
import uk.gov.justice.services.common.converter.JsonObjectToObjectConverter;
import uk.gov.justice.services.core.annotation.Handles;
import uk.gov.justice.services.core.requester.Requester;
import uk.gov.justice.services.messaging.Envelope;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.MetadataBuilder;
import uk.gov.justice.services.test.utils.core.enveloper.EnvelopeFactory;
import uk.gov.moj.cpp.listing.common.xhibit.ReferenceDataLoader;
import uk.gov.moj.cpp.listing.domain.CourtListType;
import uk.gov.moj.cpp.listing.domain.referencedata.OrganisationUnit;
import uk.gov.moj.cpp.listing.query.api.service.AlphabeticalCourtListService;
import uk.gov.moj.cpp.listing.query.api.service.ReferenceDataService;
import uk.gov.moj.cpp.listing.query.api.util.FileUtil;
import uk.gov.moj.cpp.listing.query.document.generator.JudgeListTemplateAssembler;
import uk.gov.moj.cpp.listing.common.NoteUUIDService.ListingNotesCollection;
import uk.gov.moj.cpp.listing.persistence.entity.Notes;
import uk.gov.moj.cpp.listing.query.document.generator.JudiciaryNameMapper;
import uk.gov.moj.cpp.listing.query.document.generator.StandardPublicCourtListTemplateAssembler;
import uk.gov.moj.cpp.listing.query.view.HearingQueryView;
import uk.gov.moj.cpp.listing.query.view.service.NotesService;
import uk.gov.moj.cpp.listing.query.view.service.ProgressionService;

import java.io.File;
import java.io.StringReader;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.json.JsonArray;
import javax.json.JsonArrayBuilder;
import javax.json.JsonObject;
import javax.json.JsonObjectBuilder;
import javax.json.JsonReader;
import javax.json.JsonValue;

import com.google.common.collect.ImmutableList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class HearingQueryApiTest {

    private static final String PATH_TO_RAML = "src/raml/listing-query-api.raml";
    private static final String NAME = "name:";
    private static final String LISTING_SEARCH = "listing.search";
    private static final String LISTING_SEARCH_HEARING = "listing.search.hearing";
    private static final String LISTING_UNSCHEDULED_SEARCH_HEARING = "listing.unscheduled.search.hearings";
    private static final String LISTING_ALLOCATED_AND_UNALLOCATED_HEARING = "listing.allocated.and.unallocated.hearings";
    private static final String LISTING_ANY_ALLOCATION_SEARCH_HEARINGS = "listing.any-allocation.search.hearings";
    private static final String LISTING_COTR_SEARCH_HEARING = "listing.cotr.search.hearings";
    private static final String LISTING_RANGE_SEARCH = "listing.range";
    private static final String LISTING_COURT_LIST_PUBLISH_STATUS = "listing.court.list.publish.status";
    private static final String HEARING_SLOTS = "listing.search.hearing.slots";
    private static final String LISTING_AVAILABLE_HEARING_SEARCH = "listing.available";
    private static final String LISTING_SEARCH_BY_PERSON_DEFENDANT = "listing.get.cases-by-person-defendant";
    private static final String LISTING_SEARCH_BY_ORGANISATION_DEFENDANT = "listing.get.cases-by-organisation-defendant";
    private static final String COURT_CENTRE_ID = "courtCentreId";
    private static final String COURT_ROOM_ID = "courtRoomId";
    private static final String LIST_ID = "listId";

    private static final List<String> METHODS_WHICH_ARE_NOT_MERELY_PASS_THROUGH = ImmutableList.of(
            "searchForHearingById",
            "searchHearingSlots",
            "searchUnscheduledHearings");
    public static final String LISTING_RANGE_SEARCH_HEARINGS_COURT_CALENDAR = "listing.range.search.hearings.court.calendar";

    private Map<String, String> apiMethodsToHandlerNames;

    @Mock
    private HearingQueryView hearingQueryView;

    @Mock
    private ReferenceDataLoader referenceDataLoader;

    @Mock
    private StandardPublicCourtListTemplateAssembler standardPublicCourtListAssembler;

    @Mock
    private AlphabeticalCourtListService alphabeticalCourtListService;

    @Mock
    private JudgeListTemplateAssembler judgeListTemplateAssembler;

    @Mock
    private ReferenceDataService referenceDataService;

    @InjectMocks
    private HearingQueryApi hearingQueryApi;

    @Mock
    Requester requester;

    @Mock
    private ProgressionService progressionService;

    @Mock
    private JsonObjectToObjectConverter jsonObjectToObjectConverter;

    @Mock
    private JudiciaryNameMapper judiciaryNameMapper;

    @Mock
    private NotesService notesService;

    @Captor
    private ArgumentCaptor<JsonEnvelope> requesterCaptor;


    @BeforeEach
    public void setup() {
        apiMethodsToHandlerNames = stream(HearingQueryApi.class.getMethods())
                .filter(method -> method.getAnnotation(Handles.class) != null)
                .collect(toMap(Method::getName, method -> method.getAnnotation(Handles.class).value()));
    }

    @Test
    public void ensureThatActionAndHandlerNamesMatchTheRaml() throws Exception {
        final List<String> ramlActionNames = readLines(new File(PATH_TO_RAML)).stream()
                .filter(action -> !action.isEmpty())
                .filter(line -> line.contains(NAME))
                .filter(line -> !line.contains(HEARING_SLOTS))
                .filter(line -> line.contains(LISTING_SEARCH)
                        || line.contains(LISTING_AVAILABLE_HEARING_SEARCH)
                        || line.contains(LISTING_RANGE_SEARCH)
                        || line.contains(LISTING_RANGE_SEARCH_HEARINGS_COURT_CALENDAR)
                        || line.contains(LISTING_COURT_LIST_PUBLISH_STATUS)
                        || line.contains(LISTING_SEARCH_HEARING)
                        || line.contains(LISTING_UNSCHEDULED_SEARCH_HEARING)
                        || line.contains(LISTING_ALLOCATED_AND_UNALLOCATED_HEARING)
                        || line.contains(LISTING_ANY_ALLOCATION_SEARCH_HEARINGS)
                        || line.contains(LISTING_COTR_SEARCH_HEARING)
                        || line.contains(LISTING_SEARCH_BY_PERSON_DEFENDANT)
                        || line.contains(LISTING_SEARCH_BY_ORGANISATION_DEFENDANT)
                )
                .map(line -> line.replaceAll(NAME, "").trim())
                .collect(toList());

        assertThat(apiMethodsToHandlerNames.values(), containsInAnyOrder(ramlActionNames.toArray()));
    }

    @Test
    public void searchForHearingByIdWhenIdIsNotPresent() {


        final JsonEnvelope proposedQuery = generateQuery(createObjectBuilder().build());

        final IllegalArgumentException illegalArgumentException = assertThrows(
                IllegalArgumentException.class,
                () -> hearingQueryApi.searchForHearingById(proposedQuery));

        assertThat(illegalArgumentException.getMessage(), is("Attempted to search for a Hearing without an ID."));
    }

    @Test
    public void searchForHearingByIdWhenIdIsNotValid() {
        final JsonEnvelope proposedQuery = generateQuery(
                createObjectBuilder()
                        .add("id", "849afced-85b")
                        .build());

        final BadRequestException badRequestException = assertThrows(
                BadRequestException.class,
                () -> hearingQueryApi.searchForHearingById(proposedQuery));

        assertThat(badRequestException.getMessage(), is("Please ensure that the id is a valid UUID."));
    }

    @Test
    public void searchForHearingByIdWhenIdIsValid() {

        final JsonEnvelope proposedQuery = generateQuery(
                createObjectBuilder()
                        .add("id", "d279360b-c42d-481a-8f54-9f7985bf2df1")
                        .build());

        final JsonEnvelope envelopeReturnedFromRequester = mock(JsonEnvelope.class);
        when(hearingQueryView.getHearingById(proposedQuery)).thenReturn(envelopeReturnedFromRequester);

        final JsonEnvelope returnedEnvelope = hearingQueryApi.searchForHearingById(proposedQuery);

        assertSame(returnedEnvelope, envelopeReturnedFromRequester);
    }

    @Test
    public void searchUnscheduledHearingsWithoutOucodeL2Code() {

        final JsonEnvelope proposedQuery = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.unscheduled.search.hearings"),
                createObjectBuilder()
                        .add("courtCentreId", "a7e61b9a-f1c2-427a-845a-abebcf9068c4")
                        .add("caseUrn", "caseUrnValue")
                        .add("typeOfList", "typeOfListValue")
                        .build());

        ArgumentCaptor<JsonEnvelope> envelopeArgumentCaptor = ArgumentCaptor.forClass(JsonEnvelope.class);
        final Envelope<JsonObject> results = mock(Envelope.class);
        when(hearingQueryView.searchUnscheduledHearings(envelopeArgumentCaptor.capture())).thenReturn(results);


        final Envelope<JsonObject> returnedEnvelope = hearingQueryApi.searchUnscheduledHearings(proposedQuery);

        assertSame(returnedEnvelope, results);
        assertThat(envelopeArgumentCaptor.getValue(), is(jsonEnvelope(
                metadata()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.unscheduled.search.hearings"),
                payloadIsJson(
                        allOf(
                                withJsonPath("$.caseUrn", equalTo("caseUrnValue")),
                                withJsonPath("$.typeOfList", equalTo("typeOfListValue")),
                                withJsonPath("$.courtCentreIds", equalTo("a7e61b9a-f1c2-427a-845a-abebcf9068c4"))
                        )
                ))
        ));
    }


    @Test
    public void searchUnscheduledHearingsWithOucodeL2Code() {

        final JsonEnvelope proposedQuery = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.unscheduled.search.hearings"),
                createObjectBuilder()
                        .add("oucodeL2Code", "OP565")
                        .add("caseUrn", "caseUrnValue")
                        .add("typeOfList", "typeOfListValue")
                        .build());

        when(referenceDataLoader.fetchOrganisationUnitsByOucodeL2Code(eq("OP565"))).thenReturn(
                Arrays.asList(
                        new OrganisationUnit(fromString("ab774cac-ffac-4bd8-8c94-4a422feb267c"), "OP565"),
                        new OrganisationUnit(fromString("c9f485a3-dda3-4909-8a34-d599ae3316a4"), "OP565"))
        );
        ArgumentCaptor<JsonEnvelope> envelopeArgumentCaptor = ArgumentCaptor.forClass(JsonEnvelope.class);
        final Envelope<JsonObject> results = mock(Envelope.class);
        when(hearingQueryView.searchUnscheduledHearings(envelopeArgumentCaptor.capture())).thenReturn(results);


        final Envelope<JsonObject> returnedEnvelope = hearingQueryApi.searchUnscheduledHearings(proposedQuery);

        assertSame(returnedEnvelope, results);
        assertThat(envelopeArgumentCaptor.getValue(), is(jsonEnvelope(
                metadata()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.unscheduled.search.hearings"),
                payloadIsJson(
                        allOf(
                                withJsonPath("$.caseUrn", equalTo("caseUrnValue")),
                                withJsonPath("$.typeOfList", equalTo("typeOfListValue")),
                                withJsonPath("$.courtCentreIds",
                                        equalTo("ab774cac-ffac-4bd8-8c94-4a422feb267c,c9f485a3-dda3-4909-8a34-d599ae3316a4"))
                        )
                ))
        ));
    }

    @Test
    public void shouldReturnPayloadWithTemplateNameWhenCallPayloadApi() {
        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.court.list.payload"),
                createObjectBuilder()
                        .add(COURT_CENTRE_ID, randomUUID().toString())
                        .add(COURT_ROOM_ID, randomUUID().toString())
                        .add(LIST_ID, PUBLIC.toString())
                        .build());

        final JsonEnvelope courtListContent = mock(JsonEnvelope.class);
        when(hearingQueryView.getCourtListContent(query)).thenReturn(courtListContent);
        when(standardPublicCourtListAssembler.assemble(any(JsonEnvelope.class), any(String.class), any(String.class), any(CourtListType.class), any(boolean.class), any(boolean.class))).thenReturn(Optional.of(createObjectBuilder().add("id", "id1").build()));
        when(referenceDataService.isHearingLanguageWelsh(any(JsonEnvelope.class), any(String.class))).thenReturn(Optional.empty());
        final JsonEnvelope returnedEnvelope = hearingQueryApi.searchHearingsForCourtListPayload(query);

        assertThat(returnedEnvelope.payloadAsJsonObject().getString("id"), is("id1"));
        assertThat(returnedEnvelope.payloadAsJsonObject().getString("templateName"), is("PublicCourtList"));
    }

    @Test
    public void shouldReturnPayloadWithTemplateNameWhenUshersMagistrateList() {
        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.court.list.payload"),
                createObjectBuilder()
                        .add(COURT_CENTRE_ID, randomUUID().toString())
                        .add(COURT_ROOM_ID, randomUUID().toString())
                        .add(LIST_ID, USHERS_MAGISTRATE.toString())
                        .build());

        when(standardPublicCourtListAssembler.assemble(any(), any(String.class), any(String.class), any(CourtListType.class), any(boolean.class), any(boolean.class))).thenReturn(Optional.of(createObjectBuilder().add("id", "id1").build()));
        final JsonEnvelope returnedEnvelope = hearingQueryApi.searchHearingsForCourtListPayload(query);

        assertThat(returnedEnvelope.payloadAsJsonObject().getString("id"), is("id1"));
        assertThat(returnedEnvelope.payloadAsJsonObject().getString("templateName"), is("UshersMagistrateList"));
    }

    @Test
    public void shouldRouteAlphabeticalToAlphabeticalServiceAndReturnCourtListTemplate() {
        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.court.list.payload"),
                createObjectBuilder()
                        .add(COURT_CENTRE_ID, randomUUID().toString())
                        .add(COURT_ROOM_ID, randomUUID().toString())
                        .add(LIST_ID, ALPHABETICAL.toString())
                        .build());

        final JsonEnvelope courtListContent = mock(JsonEnvelope.class);
        when(hearingQueryView.getCourtListContent(query)).thenReturn(courtListContent);
        when(alphabeticalCourtListService.buildAlphabeticalCourtListData(any(JsonEnvelope.class), any(String.class)))
                .thenReturn(Optional.of(createObjectBuilder().add("id", "id1").build()));
        when(referenceDataService.isHearingLanguageWelsh(any(JsonEnvelope.class), any(String.class))).thenReturn(Optional.empty());

        final JsonEnvelope returnedEnvelope = hearingQueryApi.searchHearingsForCourtListPayload(query);

        assertThat(returnedEnvelope.payloadAsJsonObject().getString("id"), is("id1"));
        assertThat(returnedEnvelope.payloadAsJsonObject().getString("templateName"), is("CourtList"));
        verify(alphabeticalCourtListService).buildAlphabeticalCourtListData(any(JsonEnvelope.class), any(String.class));
        verify(standardPublicCourtListAssembler, never()).assemble(any(), any(), any(), any(), anyBoolean(), anyBoolean());
    }

    @Test
    public void shouldRouteJudgeToJudgeAssemblerUsingJudgeRangeSearchAndReturnJudgeListTemplate() {
        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.court.list.payload"),
                createObjectBuilder()
                        .add(COURT_CENTRE_ID, randomUUID().toString())
                        .add(COURT_ROOM_ID, randomUUID().toString())
                        .add("startDate", "2026-06-03")
                        .add(LIST_ID, JUDGE.toString())
                        .build());

        final JsonEnvelope judgeContent = mock(JsonEnvelope.class);
        when(hearingQueryView.rangeSearchHearingsForJudge(query)).thenReturn(judgeContent);
        when(judgeListTemplateAssembler.assemble(any(JsonEnvelope.class), any(String.class), any(String.class), any(CourtListType.class), any(String.class)))
                .thenReturn(Optional.of(createObjectBuilder().add("id", "id1").build()));
        when(referenceDataService.isHearingLanguageWelsh(any(JsonEnvelope.class), any(String.class))).thenReturn(Optional.empty());

        final JsonEnvelope returnedEnvelope = hearingQueryApi.searchHearingsForCourtListPayload(query);

        assertThat(returnedEnvelope.payloadAsJsonObject().getString("id"), is("id1"));
        assertThat(returnedEnvelope.payloadAsJsonObject().getString("templateName"), is("JudgeList"));
        verify(hearingQueryView).rangeSearchHearingsForJudge(query);
        verify(hearingQueryView, never()).getCourtListContent(query);
        verify(judgeListTemplateAssembler).assemble(any(JsonEnvelope.class), any(String.class), any(String.class), any(CourtListType.class), any(String.class));
    }

    @Test
    public void shouldReturnPayloadWithTemplateNameWhenOnlinePublicCourtList() {
        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.court.list.payload"),
                createObjectBuilder()
                        .add(COURT_CENTRE_ID, randomUUID().toString())
                        .add(COURT_ROOM_ID, randomUUID().toString())
                        .add(LIST_ID, ONLINE_PUBLIC.toString())
                        .build());

        when(standardPublicCourtListAssembler.assemble(any(), any(String.class), any(String.class), any(CourtListType.class), any(boolean.class), any(boolean.class))).thenReturn(Optional.of(createObjectBuilder().add("id", "id1").build()));
        when(referenceDataService.isHearingLanguageWelsh(any(), any(String.class))).thenReturn(Optional.empty());
        final JsonEnvelope returnedEnvelope = hearingQueryApi.searchHearingsForCourtListPayload(query);

        assertThat(returnedEnvelope.payloadAsJsonObject().getString("id"), is("id1"));
        assertThat(returnedEnvelope.payloadAsJsonObject().getString("templateName"), is("OnlinePublicCourtList"));
    }

    @Test
    public void shouldReturnPayloadWithBilingualTemplateNameWhenCallPayloadApi() {
        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.court.list.payload"),
                createObjectBuilder()
                        .add(COURT_CENTRE_ID, randomUUID().toString())
                        .add(COURT_ROOM_ID, randomUUID().toString())
                        .add(LIST_ID, PUBLIC.toString())
                        .build());

        final JsonEnvelope queryResponse = mock(JsonEnvelope.class);
        when(hearingQueryView.getCourtListContent(query)).thenReturn(queryResponse);
        when(standardPublicCourtListAssembler.assemble(any(JsonEnvelope.class), any(String.class), any(String.class), any(CourtListType.class), any(boolean.class), any(boolean.class))).thenReturn(Optional.of(createObjectBuilder().add("id", "id1").build()));
        when(referenceDataService.isHearingLanguageWelsh(any(JsonEnvelope.class), any(String.class))).thenReturn(Optional.of(true));
        final JsonEnvelope returnedEnvelope = hearingQueryApi.searchHearingsForCourtListPayload(query);

        assertThat(returnedEnvelope.payloadAsJsonObject().getString("id"), is("id1"));
        assertThat(returnedEnvelope.payloadAsJsonObject().getString("templateName"), is("PublicCourtListEnglishWelsh"));
    }

    @Test
    public void shouldGetHearingCourtListForPrison() {
        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.court.list.payload"),
                createObjectBuilder()
                        .add(COURT_CENTRE_ID, randomUUID().toString())
                        .add(COURT_ROOM_ID, randomUUID().toString())
                        .add(LIST_ID, PRISON.toString())
                        .build());

        when(standardPublicCourtListAssembler.assemble(any(), any(), any(), any(), any(), any(boolean.class))).thenReturn(Optional.of(createObjectBuilder().add("id", "id1").build()));
        when(referenceDataService.isHearingLanguageWelsh(any(), any())).thenReturn(Optional.of(true));
        final JsonEnvelope returnedEnvelope = hearingQueryApi.searchHearingsForCourtListPayload(query);

        assertThat(returnedEnvelope.payloadAsJsonObject().getString("id"), is("id1"));
        assertThat(returnedEnvelope.payloadAsJsonObject().getString("templateName"), is("PrisonCourtList"));
    }

    @Test
    public void shouldGetEmptyResponseWhenCourtListTypeIsEmpty() {
        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.court.list.payload"),
                createObjectBuilder()
                        .add(COURT_CENTRE_ID, randomUUID().toString())
                        .add(COURT_ROOM_ID, randomUUID().toString())
                        .add(LIST_ID, "")
                        .build());
        
        final JsonEnvelope returnedEnvelope = hearingQueryApi.searchHearingsForCourtListPayload(query);

        assertThat(returnedEnvelope.payloadAsJsonObject().size(), is(0));
    }


    @Test
    public void shouldGetCasesByPersonDefendantWithIsCivilAndIsGroupMemberFlagTRUE() {
        assertGetCasesByPersonDefendant(true, true);
    }

    @Test
    public void shouldGetCasesByPersonDefendantWithIsCivilAndIsGroupMemberFlagFALSE() {
        assertGetCasesByPersonDefendant(false, false);
    }

    @Test
    public void shouldGetCasesByPersonDefendantWithoutIsCivilAndIsGroupMemberFlag() {
        assertGetCasesByPersonDefendant(null, null);
    }

    @Test
    public void shouldGetCasesByPersonDefendantWithIsCivilAndIsGroupMemberFlagFALSEAndDobAbsent() {
        assertGetCasesByPersonDefendantWithoutDob(false, false);
    }


    @Test
    public void shouldGetCasesByPersonDefendant() {
        final JsonEnvelope envelope = EnvelopeFactory.createEnvelope("listing.get.cases-by-person-defendant", createObjectBuilder()
                .add("firstName", randomAlphabetic(5))
                .add("lastName", randomAlphabetic(5))
                .add("dateOfBirth", now().toString())
                .add("hearingDate", now().toString())
                .build());

        final MetadataBuilder metadataBuilder = metadataBuilder()
                .withId(randomUUID())
                .withName("defence.query.get-case-by-person-defendant");

        final Envelope responseEnvelope = Envelope.envelopeFrom(metadataBuilder.build(), createObjectBuilder().add("caseIds", createArrayBuilder().add(randomUUID().toString()).build())
                .add("defendants", createArrayBuilder().add(randomUUID().toString()).build()).build());
        when(requester.request(any(), any())).thenReturn(responseEnvelope);

        hearingQueryApi.getCasesByPersonDefendantAndHearingDate(envelope);

        verify(hearingQueryView).getCasesByDefendantAndHearingDate(any(), any(), any(), any());
    }

    @Test
    public void shouldGetCasesByOrganisationDefendant() {
        final JsonEnvelope envelope = EnvelopeFactory.createEnvelope("listing.get.cases-by-organisation-defendant", createObjectBuilder()
                .add("organisationName", randomAlphabetic(5))
                .add("hearingDate", now().toString())
                .build());

        final MetadataBuilder metadataBuilder = metadataBuilder()
                .withId(randomUUID())
                .withName("defence.query.get-case-by-organisation-defendant");

        final Envelope responseEnvelope = Envelope.envelopeFrom(metadataBuilder.build(), createObjectBuilder().add("caseIds", createArrayBuilder().add(randomUUID().toString()).build())
                .add("defendants", createArrayBuilder().add(randomUUID().toString()).build()).build());
        when(requester.request(any(), any())).thenReturn(responseEnvelope);

        hearingQueryApi.getCasesByOrganisationDefendantAndHearingDate(envelope);

        verify(hearingQueryView).getCasesByDefendantAndHearingDate(any(), any(), any(), any());
    }

    private void assertGetCasesByPersonDefendant(final Boolean isCivil, final Boolean isGroupMember) {
        JsonObjectBuilder jsonObjectBuilder = createObjectBuilder()
                .add("firstName", randomAlphabetic(5))
                .add("lastName", randomAlphabetic(5))
                .add("dateOfBirth", now().toString())
                .add("hearingDate", now().toString());

        if (nonNull(isCivil)) {
            jsonObjectBuilder.add("isCivil", isCivil);
        }
        if (nonNull(isGroupMember)) {
            jsonObjectBuilder.add("isGroupMember", isGroupMember);
        }
        final JsonEnvelope envelope = EnvelopeFactory.createEnvelope("listing.get.cases-by-person-defendant", jsonObjectBuilder.build());

        final MetadataBuilder metadataBuilder = metadataBuilder()
                .withId(randomUUID())
                .withName("defence.query.get-case-by-person-defendant");

        final Envelope responseEnvelope = Envelope.envelopeFrom(metadataBuilder.build(), createObjectBuilder().add("caseIds", createArrayBuilder().add(randomUUID().toString()).build())
                .add("defendants", createArrayBuilder().add(randomUUID().toString()).build()).build());
        when(requester.request(any(), any())).thenReturn(responseEnvelope);
        hearingQueryApi.getCasesByPersonDefendantAndHearingDate(envelope);

        verify(requester).request(requesterCaptor.capture(), any());

        final JsonObject jsonObject = requesterCaptor.getValue().payloadAsJsonObject();

        if (nonNull(isCivil)) {
            assertThat(jsonObject.getBoolean("isCivil"), is(isCivil));
        } else {
            assertThat(jsonObject.containsKey("isCivil"), is(false));
        }
        if (nonNull(isGroupMember)) {
            assertThat(jsonObject.getBoolean("isGroupMember"), is(isGroupMember));
        } else {
            assertThat(jsonObject.containsKey("isGroupMember"), is(false));
        }
    }

    private void assertGetCasesByPersonDefendantWithoutDob(final Boolean isCivil, final Boolean isGroupMember) {
        JsonObjectBuilder jsonObjectBuilder = createObjectBuilder()
                .add("firstName", randomAlphabetic(5))
                .add("lastName", randomAlphabetic(5))
                .add("hearingDate", now().toString());

        if (nonNull(isCivil)) {
            jsonObjectBuilder.add("isCivil", isCivil);
        }
        if (nonNull(isGroupMember)) {
            jsonObjectBuilder.add("isGroupMember", isGroupMember);
        }
        final JsonEnvelope envelope = EnvelopeFactory.createEnvelope("listing.get.cases-by-person-defendant", jsonObjectBuilder.build());

        final MetadataBuilder metadataBuilder = metadataBuilder()
                .withId(randomUUID())
                .withName("defence.query.get-case-by-person-defendant");

        final Envelope responseEnvelope = Envelope.envelopeFrom(metadataBuilder.build(), createObjectBuilder().add("caseIds", createArrayBuilder().add(randomUUID().toString()).build())
                .add("defendants", createArrayBuilder().add(randomUUID().toString()).build()).build());
        when(requester.request(any(), any())).thenReturn(responseEnvelope);
        hearingQueryApi.getCasesByPersonDefendantAndHearingDate(envelope);

        verify(requester).request(requesterCaptor.capture(), any());

        final JsonObject jsonObject = requesterCaptor.getValue().payloadAsJsonObject();

        if (nonNull(isCivil)) {
            assertThat(jsonObject.getBoolean("isCivil"), is(isCivil));
        } else {
            assertThat(jsonObject.containsKey("isCivil"), is(false));
        }
        if (nonNull(isGroupMember)) {
            assertThat(jsonObject.getBoolean("isGroupMember"), is(isGroupMember));
        } else {
            assertThat(jsonObject.containsKey("isGroupMember"), is(false));
        }
    }

    private JsonEnvelope generateQuery(JsonValue jsonValue) {
        return envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("_"), jsonValue);

    }

    @Test
    public void shouldGetCasesByOrganisationDefendantWithIsCivilAndIsGroupMemberFlagTRUE() {
        assertGetCasesByOrganisationDefendant(true, true);
    }

    @Test
    public void shouldGetCasesByOrganisationDefendantWithIsCivilAndIsGroupMemberFlagFALSE() {
        assertGetCasesByOrganisationDefendant(false, false);
    }

    @Test
    public void shouldGetCasesByOrganisationDefendantWithoutIsCivilAndIsGroupMemberFlag() {
        assertGetCasesByOrganisationDefendant(null, null);
    }

    private void assertGetCasesByOrganisationDefendant(final Boolean isCivil, final Boolean isGroupMember) {
        JsonObjectBuilder jsonObjectBuilder = createObjectBuilder()
                .add("organisationName", randomAlphabetic(5))
                .add("hearingDate", now().toString());

        if (nonNull(isCivil)) {
            jsonObjectBuilder.add("isCivil", isCivil);
        }
        if (nonNull(isGroupMember)) {
            jsonObjectBuilder.add("isGroupMember", isGroupMember);
        }

        final JsonEnvelope envelope = EnvelopeFactory.createEnvelope("listing.get.cases-by-organisation-defendant", jsonObjectBuilder.build());
        final MetadataBuilder metadataBuilder = metadataBuilder()
                .withId(randomUUID())
                .withName("defence.query.get-case-by-organisation-defendant");

        final Envelope responseEnvelope = Envelope.envelopeFrom(metadataBuilder.build(), createObjectBuilder().add("caseIds", createArrayBuilder().add(randomUUID().toString()).build())
                .add("defendants", createArrayBuilder().add(randomUUID().toString()).build()).build());
        when(requester.request(any(), any())).thenReturn(responseEnvelope);
        hearingQueryApi.getCasesByOrganisationDefendantAndHearingDate(envelope);
        verify(hearingQueryView).getCasesByDefendantAndHearingDate(any(), any(), any(), any());
        verify(requester).request(requesterCaptor.capture(), any());

        final JsonObject jsonObject = requesterCaptor.getValue().payloadAsJsonObject();

        if (nonNull(isCivil)) {
            assertThat(jsonObject.getBoolean("isCivil"), is(isCivil));
        } else {
            assertThat(jsonObject.containsKey("isCivil"), is(false));
        }
        if (nonNull(isCivil)) {
            assertThat(jsonObject.getBoolean("isGroupMember"), is(isGroupMember));
        } else {
            assertThat(jsonObject.containsKey("isGroupMember"), is(false));
        }
    }


    @Test
    public void shouldEnrichHearingsWithApplicationTypeCode() {
        final UUID applicationId1 = fromString("7ab2ed6a-bf9a-4539-848b-48012032c97c");
        final UUID applicationId2 = fromString("170fec9f-b8a3-4e64-92ce-ed051cfd405e");
        final String applicationTypeCode = "TYPE_CODE";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.hearings"),
                createObjectBuilder().build());

        final JsonEnvelope viewResponse = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.hearings"), returnAsJsonObject("listing.search.hearings-enriched.json")
                );

        when(hearingQueryView.searchHearings(query)).thenReturn(viewResponse);

        final JsonObject appDetails = createObjectBuilder()
                .add("courtApplication", createObjectBuilder().build())
                .build();

        when(progressionService.getApplicationDetails(viewResponse, applicationId1)).thenReturn(of(appDetails));
        when(progressionService.getApplicationDetails(viewResponse, applicationId2)).thenReturn(of(appDetails));

        final CourtApplication courtApplication = mock(CourtApplication.class);
        final CourtApplicationType type = mock(CourtApplicationType.class);
        when(type.getCode()).thenReturn(applicationTypeCode);
        when(courtApplication.getType()).thenReturn(type);
        when(jsonObjectToObjectConverter.convert(any(JsonObject.class), eq(CourtApplication.class))).thenReturn(courtApplication);

        final JsonEnvelope result = hearingQueryApi.searchHearings(query);

        final JsonObject expectedPayload = returnAsJsonObject("expected/listing.search.hearings-enriched.json");
        assertThat(result.payloadAsJsonObject(), equalTo(expectedPayload));

    }

    @Test
    public void shouldNotEnrichHearingsWithApplicationTypeCodeWhenNoApplicationOnHearing() {

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.hearings"),
                createObjectBuilder().build());

        final JsonEnvelope viewResponse = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.hearings"), returnAsJsonObject("listing.search.hearings-enriched-no-application.json")
        );

        when(hearingQueryView.searchHearings(query)).thenReturn(viewResponse);

        final JsonEnvelope result = hearingQueryApi.searchHearings(query);

        final JsonObject expectedPayload = returnAsJsonObject("expected/listing.search.hearings-enriched-no-application.json");
        assertThat(result.payloadAsJsonObject(), equalTo(expectedPayload));

    }

    @Test
    public void shouldNotEnrichHearingsWithApplicationTypeCodeWhenNoHearing() {

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.hearings"),
                createObjectBuilder().build());

        final JsonEnvelope viewResponse = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.hearings"), returnAsJsonObject("listing.search.hearings-enriched-no-hearing.json")
        );

        when(hearingQueryView.searchHearings(query)).thenReturn(viewResponse);

        final JsonEnvelope result = hearingQueryApi.searchHearings(query);

        final JsonObject expectedPayload = returnAsJsonObject("expected/listing.search.hearings-enriched-no-hearing.json");
        assertThat(result.payloadAsJsonObject(), equalTo(expectedPayload));

    }


    @Test
    public void shouldEnrichCourtCalendarHearingsWithApplicationTypeCode() {
        final UUID applicationId1 = fromString("b731f138-5ee3-4601-8cba-2b9b5f58c855");
        final UUID applicationId2 = fromString("9ddaff06-36f0-4c17-add9-82e84571f0fe");
        final String applicationTypeCode = "TYPE_CODE";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.range.search.hearings.court.calendar"),
                createObjectBuilder().build());

        final JsonEnvelope viewResponse = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.range.search.hearings.court.calendar"), returnAsJsonObject("listing.search.hearings.court.calendar.json")
        );

        when(hearingQueryView.rangeSearchHearingsForCourtCalendar(query)).thenReturn(viewResponse);

        final JsonObject appDetails = createObjectBuilder()
                .add("courtApplication", createObjectBuilder().build())
                .build();

        when(progressionService.getApplicationDetails(viewResponse, applicationId1)).thenReturn(of(appDetails));
        when(progressionService.getApplicationDetails(viewResponse, applicationId2)).thenReturn(of(appDetails));

        final CourtApplication courtApplication = mock(CourtApplication.class);
        final CourtApplicationType type = mock(CourtApplicationType.class);
        when(type.getCode()).thenReturn(applicationTypeCode);
        when(courtApplication.getType()).thenReturn(type);
        when(jsonObjectToObjectConverter.convert(any(JsonObject.class), eq(CourtApplication.class))).thenReturn(courtApplication);

        final JsonEnvelope result = hearingQueryApi.rangeSearchHearingsForCourtCalendar(query);

        final JsonObject expectedPayload = returnAsJsonObject("expected/listing.search.hearings.court.calendar.json");
        assertThat(result.payloadAsJsonObject(), equalTo(expectedPayload));
    }

    @Test
    public void shouldNotEnrichCourtCalendarHearingsWithApplicationTypeCodeWhenNoApplicationOnHearing() {

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.hearings"),
                createObjectBuilder().build());

        final JsonEnvelope viewResponse = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.hearings"), returnAsJsonObject("listing.search.hearings.court.calendar-no-application.json")
        );

        when(hearingQueryView.searchHearings(query)).thenReturn(viewResponse);

        final JsonEnvelope result = hearingQueryApi.searchHearings(query);

        final JsonObject expectedPayload = returnAsJsonObject("expected/listing.search.hearings.court.calendar-no-application.json");
        assertThat(result.payloadAsJsonObject(), equalTo(expectedPayload));

    }

    @Test
    public void shouldNotEnrichCourtCalendarHearingsWithApplicationTypeCodeWhenNoHearing() {

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.hearings"),
                createObjectBuilder().build());

        final JsonEnvelope viewResponse = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.hearings"), returnAsJsonObject("listing.search.hearings.court.calendar-no-hearing.json")
        );

        when(hearingQueryView.searchHearings(query)).thenReturn(viewResponse);

        final JsonEnvelope result = hearingQueryApi.searchHearings(query);

        final JsonObject expectedPayload = returnAsJsonObject("expected/listing.search.hearings.court.calendar-no-hearing.json");
        assertThat(result.payloadAsJsonObject(), equalTo(expectedPayload));

    }

    @Test
    public void shouldGetDailyListWithoutEndDate() {
        final String courtCentreId = randomUUID().toString();
        final String startDate = "2026-05-07";
        final String publishCourtListType = "FINAL";
        final String courtCentreName = "Test Crown Court";
        final String welshCourtCentreName = "Llys y Goron Test";
        final String address1 = "The Queen Elizabeth II Law Courts";
        final String address2 = "Derby Square, Liverpool L2 1XA";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.daily.list.payload"),
                createObjectBuilder()
                        .add("courtCentreId", courtCentreId)
                        .add("startDate", startDate)
                        .add("publishCourtListType", publishCourtListType)
                        .build());

        final JsonObject crestCourtSite = createObjectBuilder()
                .add("crestCourtSiteId", "415")
                .add("crestCourtSiteName", "Kingston Crown Court")
                .add("courtType", "CROWN")
                .build();
        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", crestCourtSite)
                                .add("sittings", createArrayBuilder().build())
                                .build())
                        .build())
                .build();

        final JsonEnvelope courtListResponse = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.courtlist"),
                courtListPayload);

        final JsonObject courtCentrePayload = createObjectBuilder()
                .add("oucodeL3Name", courtCentreName)
                .add("oucodeL3WelshName", welshCourtCentreName)
                .add("address1", address1)
                .add("address2", address2)
                .add("isWelsh", false)
                .build();
        final JsonEnvelope courtCentreEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"),
                courtCentrePayload);

        final ArgumentCaptor<JsonEnvelope> captor = ArgumentCaptor.forClass(JsonEnvelope.class);
        when(hearingQueryView.retrieveCourtList(captor.capture())).thenReturn(courtListResponse);
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(false));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(courtCentreEnvelope);

        final JsonEnvelope result = hearingQueryApi.getDailyList(query);

        final JsonObject forwardedPayload = captor.getValue().payloadAsJsonObject();
        assertThat(captor.getValue().metadata().name(), is("listing.courtlist"));
        assertThat(forwardedPayload.getString("courtCentreId"), is(courtCentreId));
        assertThat(forwardedPayload.getString("startDate"), is(startDate));
        assertThat(forwardedPayload.getString("publishCourtListType"), is(publishCourtListType));
        assertThat(forwardedPayload.containsKey("endDate"), is(false));

        final JsonObject resultPayload = result.payloadAsJsonObject();
        assertThat(result.metadata().name(), is("listing.search.daily.list.payload"));
        assertThat(resultPayload.getString("courtCentreId"), is(courtCentreId));
        assertThat(resultPayload.getString("sittingDate"), is(startDate));
        assertThat(resultPayload.getString("publishedAt"), is(now().toString()));
        assertThat(resultPayload.getString("documentType"), is(publishCourtListType));
        assertThat(resultPayload.getBoolean("isWelsh"), is(false));
        assertThat(resultPayload.getString("courtCentreName"), is(courtCentreName));
        assertThat(resultPayload.getString("welshCourtCentreName"), is(welshCourtCentreName));

        final JsonObject enrichedSite = resultPayload.getJsonArray("courtLists").getJsonObject(0).getJsonObject("crestCourtSite");
        assertThat(enrichedSite.getString("courtCentreAddress1"), is(address1));
        assertThat(enrichedSite.getString("courtCentreAddress2"), is(address2));
    }

    @Test
    void shouldGetDailyListWithJudiciaryName() {
        final String courtCentreId = randomUUID().toString();
        final String startDate = "2026-05-07";
        final String publishCourtListType = "FINAL";
        final String judicialId = randomUUID().toString();
        final String judiciaryName = "His Honour Judge Williams";
        final String welshJudiciaryName = "Ei Anrhydedd Barnwr Williams";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.daily.list.payload"),
                createObjectBuilder()
                        .add("courtCentreId", courtCentreId)
                        .add("startDate", startDate)
                        .add("publishCourtListType", publishCourtListType)
                        .build());

        final JsonObject judiciaryEntry = createObjectBuilder()
                .add("judicialId", judicialId)
                .add("isBenchChairman", true)
                .build();

        final JsonObject sitting = createObjectBuilder()
                .add("sittingDate", startDate)
                .add("judiciary", createArrayBuilder().add(judiciaryEntry).build())
                .build();

        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", createObjectBuilder()
                                        .add("crestCourtSiteId", "415")
                                        .add("crestCourtSiteName", "Kingston Crown Court")
                                        .add("courtType", "CROWN")
                                        .build())
                                .add("sittings", createArrayBuilder().add(sitting).build())
                                .build())
                        .build())
                .build();

        final JsonEnvelope courtListResponse = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.courtlist"),
                courtListPayload);

        final JsonObject courtCentreEnvelopePayload = createObjectBuilder().add("isWelsh", false).build();
        final JsonEnvelope courtCentreEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"),
                courtCentreEnvelopePayload);

        final JsonObject judiciaryReferenceData = createObjectBuilder()
                .add("judiciaries", createArrayBuilder()
                        .add(createObjectBuilder().add("id", judicialId).add("surname", "Williams").build())
                        .build())
                .build();
        final JsonEnvelope judiciaryReferenceDataEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.judiciaries"),
                judiciaryReferenceData);

        when(hearingQueryView.retrieveCourtList(any(JsonEnvelope.class))).thenReturn(courtListResponse);
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(false));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(courtCentreEnvelope);
        when(referenceDataService.getJudiciariesByIdList(eq(List.of(fromString(judicialId))), any(JsonEnvelope.class))).thenReturn(judiciaryReferenceDataEnvelope);
        when(judiciaryNameMapper.getName(any(JsonObject.class))).thenReturn(judiciaryName);
        when(judiciaryNameMapper.getWelshName(any(JsonObject.class))).thenReturn(welshJudiciaryName);

        final JsonObject resultPayload = hearingQueryApi.getDailyList(query).payloadAsJsonObject();

        final JsonObject enrichedJudiciary = resultPayload.getJsonArray("courtLists").getJsonObject(0)
                .getJsonArray("sittings").getJsonObject(0)
                .getJsonArray("judiciary").getJsonObject(0);

        assertThat(enrichedJudiciary.getString("judicialId"), is(judicialId));
        assertThat(enrichedJudiciary.getString("judiciaryName"), is(judiciaryName));
        assertThat(enrichedJudiciary.getString("welshJudiciaryName"), is(welshJudiciaryName));
    }

    @Test
    void shouldKeepHearingsAndDefendantsWithoutOffences() {
        final String courtCentreId = randomUUID().toString();
        final String startDate = "2026-05-07";
        final String publishCourtListType = "FINAL";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.daily.list.payload"),
                createObjectBuilder()
                        .add("courtCentreId", courtCentreId)
                        .add("startDate", startDate)
                        .add("publishCourtListType", publishCourtListType)
                        .build());

        final JsonObject offence = createObjectBuilder()
                .add("offenceCode", "TH68001")
                .build();

        final JsonObject defendantWithOffence = createObjectBuilder()
                .add("defendantId", randomUUID().toString())
                .add("offences", createArrayBuilder().add(offence).build())
                .build();

        final JsonObject defendantWithoutOffence = createObjectBuilder()
                .add("defendantId", randomUUID().toString())
                .add("offences", createArrayBuilder().build())
                .build();

        final JsonObject hearingWithoutOffence = createObjectBuilder()
                .add("startTime", "2026-05-07T10:00:00")
                .add("defendants", createArrayBuilder().add(defendantWithoutOffence).build())
                .build();

        final JsonObject hearingWithOffence = createObjectBuilder()
                .add("startTime", "2026-05-07T11:00:00")
                .add("defendants", createArrayBuilder().add(defendantWithOffence).build())
                .build();

        final JsonObject hearingWithMixedDefendants = createObjectBuilder()
                .add("startTime", "2026-05-07T12:00:00")
                .add("defendants", createArrayBuilder().add(defendantWithOffence).add(defendantWithoutOffence).build())
                .build();

        final JsonObject sitting = createObjectBuilder()
                .add("sittingDate", startDate)
                .add("judiciary", createArrayBuilder().build())
                .add("hearings", createArrayBuilder()
                        .add(hearingWithoutOffence)
                        .add(hearingWithOffence)
                        .add(hearingWithMixedDefendants)
                        .build())
                .build();

        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", createObjectBuilder()
                                        .add("crestCourtSiteId", "415")
                                        .add("crestCourtSiteName", "Kingston Crown Court")
                                        .add("courtType", "CROWN")
                                        .build())
                                .add("sittings", createArrayBuilder().add(sitting).build())
                                .build())
                        .build())
                .build();

        final JsonEnvelope courtListResponse = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.courtlist"),
                courtListPayload);

        final JsonObject courtCentreEnvelopePayload = createObjectBuilder().add("isWelsh", false).build();
        final JsonEnvelope courtCentreEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"),
                courtCentreEnvelopePayload);

        when(hearingQueryView.retrieveCourtList(any(JsonEnvelope.class))).thenReturn(courtListResponse);
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(false));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(courtCentreEnvelope);

        final JsonObject resultPayload = hearingQueryApi.getDailyList(query).payloadAsJsonObject();

        final JsonArray remainingHearings = resultPayload.getJsonArray("courtLists").getJsonObject(0)
                .getJsonArray("sittings").getJsonObject(0)
                .getJsonArray("hearings");

        assertThat(remainingHearings.size(), is(3));
        assertThat(remainingHearings.getJsonObject(0).getString("startTime"), is("2026-05-07T10:00:00"));
        assertThat(remainingHearings.getJsonObject(1).getString("startTime"), is("2026-05-07T11:00:00"));
        assertThat(remainingHearings.getJsonObject(2).getString("startTime"), is("2026-05-07T12:00:00"));

        final JsonArray hearingWithoutOffenceDefendants = remainingHearings.getJsonObject(0).getJsonArray("defendants");
        assertThat(hearingWithoutOffenceDefendants.size(), is(1));
        assertThat(hearingWithoutOffenceDefendants.getJsonObject(0), is(defendantWithoutOffence));

        final JsonArray mixedHearingDefendants = remainingHearings.getJsonObject(2).getJsonArray("defendants");
        assertThat(mixedHearingDefendants.size(), is(2));
        assertThat(mixedHearingDefendants.getJsonObject(0), is(defendantWithOffence));
        assertThat(mixedHearingDefendants.getJsonObject(1), is(defendantWithoutOffence));
    }

    @Test
    void shouldGetDailyListWithProsecutorOrganisationName() {
        final String courtCentreId = randomUUID().toString();
        final String startDate = "2026-05-07";
        final String publishCourtListType = "FINAL";
        final String prosecutorId = randomUUID().toString();
        final String organisationName = "Cardiff and Vale LDU";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.daily.list.payload"),
                createObjectBuilder()
                        .add("courtCentreId", courtCentreId)
                        .add("startDate", startDate)
                        .add("publishCourtListType", publishCourtListType)
                        .build());

        final JsonObject hearing = createObjectBuilder()
                .add("startTime", "2026-05-07T10:00:00")
                .add("prosecutor", createObjectBuilder()
                        .add("prosecutorId", prosecutorId)
                        .add("prosecutorCode", "CPS-EM")
                        .build())
                .build();

        final JsonObject sitting = createObjectBuilder()
                .add("sittingDate", startDate)
                .add("judiciary", createArrayBuilder().build())
                .add("hearings", createArrayBuilder().add(hearing).build())
                .build();

        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", createObjectBuilder()
                                        .add("crestCourtSiteId", "415")
                                        .add("crestCourtSiteName", "Kingston Crown Court")
                                        .add("courtType", "CROWN")
                                        .build())
                                .add("sittings", createArrayBuilder().add(sitting).build())
                                .build())
                        .build())
                .build();

        final JsonEnvelope courtListResponse = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.courtlist"),
                courtListPayload);

        final JsonObject courtCentreEnvelopePayload = createObjectBuilder().add("isWelsh", false).build();
        final JsonEnvelope courtCentreEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"),
                courtCentreEnvelopePayload);

        final JsonObject prosecutorReferenceData = createObjectBuilder()
                .add("id", prosecutorId)
                .add("fullName", organisationName)
                .build();
        final JsonEnvelope prosecutorReferenceDataEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.prosecutor"),
                prosecutorReferenceData);

        when(hearingQueryView.retrieveCourtList(any(JsonEnvelope.class))).thenReturn(courtListResponse);
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(false));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(courtCentreEnvelope);
        when(referenceDataService.getProsecutorById(eq(prosecutorId), any(JsonEnvelope.class))).thenReturn(prosecutorReferenceDataEnvelope);

        final JsonObject resultPayload = hearingQueryApi.getDailyList(query).payloadAsJsonObject();

        final JsonObject enrichedHearing = resultPayload.getJsonArray("courtLists").getJsonObject(0)
                .getJsonArray("sittings").getJsonObject(0)
                .getJsonArray("hearings").getJsonObject(0);

        final JsonObject enrichedProsecutor = enrichedHearing.getJsonObject("prosecutor");
        assertThat(enrichedProsecutor.getString("organisationName"), is(organisationName));
        assertThat(enrichedProsecutor.containsKey("prosecutorId"), is(false));
    }

    @Test
    void shouldGetDailyListWithProsecutorOrganisationNameFromCaseIdentifierAuthorityIdWhenProsecutorMissing() {
        final String courtCentreId = randomUUID().toString();
        final String startDate = "2026-05-07";
        final String publishCourtListType = "FINAL";
        final String authorityId = randomUUID().toString();
        final String organisationName = "Crown Prosecution Service";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(randomUUID())
                        .withName("listing.search.daily.list.payload"),
                createObjectBuilder()
                        .add("courtCentreId", courtCentreId)
                        .add("startDate", startDate)
                        .add("publishCourtListType", publishCourtListType)
                        .build());

        final JsonObject hearing = createObjectBuilder()
                .add("startTime", "2026-05-07T10:00:00")
                .add("caseIdentifier", createObjectBuilder()
                        .add("authorityId", authorityId)
                        .add("authorityCode", "CPS002")
                        .add("caseReference", "T20260002")
                        .build())
                .build();

        final JsonObject sitting = createObjectBuilder()
                .add("sittingDate", startDate)
                .add("judiciary", createArrayBuilder().build())
                .add("hearings", createArrayBuilder().add(hearing).build())
                .build();

        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", createObjectBuilder()
                                        .add("crestCourtSiteId", "415")
                                        .add("crestCourtSiteName", "Kingston Crown Court")
                                        .add("courtType", "CROWN")
                                        .build())
                                .add("sittings", createArrayBuilder().add(sitting).build())
                                .build())
                        .build())
                .build();

        final JsonEnvelope courtListResponse = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.courtlist"),
                courtListPayload);

        final JsonObject courtCentreEnvelopePayload = createObjectBuilder().add("isWelsh", false).build();
        final JsonEnvelope courtCentreEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"),
                courtCentreEnvelopePayload);

        final JsonObject prosecutorReferenceData = createObjectBuilder()
                .add("id", authorityId)
                .add("fullName", organisationName)
                .build();
        final JsonEnvelope prosecutorReferenceDataEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.prosecutor"),
                prosecutorReferenceData);

        when(hearingQueryView.retrieveCourtList(any(JsonEnvelope.class))).thenReturn(courtListResponse);
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(false));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(courtCentreEnvelope);
        when(referenceDataService.getProsecutorById(eq(authorityId), any(JsonEnvelope.class))).thenReturn(prosecutorReferenceDataEnvelope);

        final JsonObject resultPayload = hearingQueryApi.getDailyList(query).payloadAsJsonObject();

        final JsonObject enrichedHearing = resultPayload.getJsonArray("courtLists").getJsonObject(0)
                .getJsonArray("sittings").getJsonObject(0)
                .getJsonArray("hearings").getJsonObject(0);

        final JsonObject enrichedProsecutor = enrichedHearing.getJsonObject("prosecutor");
        assertThat(enrichedProsecutor.getString("organisationName"), is(organisationName));
    }

    @Test
    void shouldGetDailyListWithEndDate() {
        final String courtCentreId = randomUUID().toString();
        final String startDate = "2026-05-07";
        final String endDate = "2026-05-09";
        final String publishCourtListType = "DRAFT";
        final String courtCentreName = "Test Crown Court";
        final String address1 = "The Queen Elizabeth II Law Courts";
        final String address2 = "Derby Square, Liverpool L2 1XA";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.daily.list.payload"),
                createObjectBuilder()
                        .add("courtCentreId", courtCentreId)
                        .add("startDate", startDate)
                        .add("publishCourtListType", publishCourtListType)
                        .add("endDate", endDate)
                        .build());

        final JsonObject crestCourtSite = createObjectBuilder()
                .add("crestCourtSiteId", "415")
                .add("crestCourtSiteName", "Kingston Crown Court")
                .add("courtType", "CROWN")
                .build();
        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", crestCourtSite)
                                .add("sittings", createArrayBuilder().build())
                                .build())
                        .build())
                .build();

        final JsonEnvelope courtListResponse = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.courtlist"),
                courtListPayload);

        final JsonObject courtCentrePayload = createObjectBuilder()
                .add("oucodeL3Name", courtCentreName)
                .add("address1", address1)
                .add("address2", address2)
                .add("isWelsh", false)
                .build();
        final JsonEnvelope courtCentreEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"),
                courtCentrePayload);

        final ArgumentCaptor<JsonEnvelope> captor = ArgumentCaptor.forClass(JsonEnvelope.class);
        when(hearingQueryView.retrieveCourtList(captor.capture())).thenReturn(courtListResponse);
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(false));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(courtCentreEnvelope);

        final JsonEnvelope result = hearingQueryApi.getDailyList(query);

        final JsonObject forwardedPayload = captor.getValue().payloadAsJsonObject();
        assertThat(captor.getValue().metadata().name(), is("listing.courtlist"));
        assertThat(forwardedPayload.getString("courtCentreId"), is(courtCentreId));
        assertThat(forwardedPayload.getString("startDate"), is(startDate));
        assertThat(forwardedPayload.getString("publishCourtListType"), is(publishCourtListType));
        assertThat(forwardedPayload.getString("endDate"), is(endDate));

        final JsonObject resultPayload = result.payloadAsJsonObject();
        assertThat(result.metadata().name(), is("listing.search.daily.list.payload"));
        assertThat(resultPayload.getString("courtCentreId"), is(courtCentreId));
        assertThat(resultPayload.getString("sittingDate"), is(startDate));
        assertThat(resultPayload.getString("publishedAt"), is(now().toString()));
        assertThat(resultPayload.getString("documentType"), is(publishCourtListType));
        assertThat(resultPayload.getBoolean("isWelsh"), is(false));
        assertThat(resultPayload.getString("courtCentreName"), is(courtCentreName));

        final JsonObject enrichedSite = resultPayload.getJsonArray("courtLists").getJsonObject(0).getJsonObject("crestCourtSite");
        assertThat(enrichedSite.getString("courtCentreAddress1"), is(address1));
        assertThat(enrichedSite.getString("courtCentreAddress2"), is(address2));
    }

    @Test
    void shouldGetWeekCommencingListWithBothDates() {
        final String courtCentreId = randomUUID().toString();
        final String weekCommencingStartDate = "2026-05-04";
        final String weekCommencingEndDate = "2026-05-08";
        final String publishCourtListType = "WARN";
        final String courtCentreName = "Test Crown Court";
        final String welshCourtCentreName = "Llys y Goron Test";
        final String address1 = "The Queen Elizabeth II Law Courts";
        final String address2 = "Derby Square, Liverpool L2 1XA";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.daily.list.payload"),
                createObjectBuilder()
                        .add("courtCentreId", courtCentreId)
                        .add("weekCommencingStartDate", weekCommencingStartDate)
                        .add("weekCommencingEndDate", weekCommencingEndDate)
                        .add("publishCourtListType", publishCourtListType)
                        .build());

        final JsonObject crestCourtSite = createObjectBuilder()
                .add("crestCourtSiteId", "415")
                .add("crestCourtSiteName", "Kingston Crown Court")
                .add("courtType", "CROWN")
                .build();
        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", crestCourtSite)
                                .add("sittings", createArrayBuilder().build())
                                .build())
                        .build())
                .build();

        final JsonEnvelope courtListResponse = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.courtlist"),
                courtListPayload);

        final JsonObject courtCentrePayload = createObjectBuilder()
                .add("oucodeL3Name", courtCentreName)
                .add("oucodeL3WelshName", welshCourtCentreName)
                .add("address1", address1)
                .add("address2", address2)
                .add("isWelsh", false)
                .build();
        final JsonEnvelope courtCentreEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"),
                courtCentrePayload);

        final ArgumentCaptor<JsonEnvelope> captor = ArgumentCaptor.forClass(JsonEnvelope.class);
        when(hearingQueryView.retrieveCourtList(captor.capture())).thenReturn(courtListResponse);
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(false));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(courtCentreEnvelope);

        final JsonEnvelope result = hearingQueryApi.getDailyList(query);

        final JsonObject forwardedPayload = captor.getValue().payloadAsJsonObject();
        assertThat(captor.getValue().metadata().name(), is("listing.courtlist"));
        assertThat(forwardedPayload.getString("courtCentreId"), is(courtCentreId));
        assertThat(forwardedPayload.getString("startDate"), is(weekCommencingStartDate));
        assertThat(forwardedPayload.getString("endDate"), is(weekCommencingEndDate));
        assertThat(forwardedPayload.getString("publishCourtListType"), is(publishCourtListType));

        final JsonObject resultPayload = result.payloadAsJsonObject();
        assertThat(result.metadata().name(), is("listing.search.daily.list.payload"));
        assertThat(resultPayload.getString("courtCentreId"), is(courtCentreId));
        assertThat(resultPayload.getString("weekCommencingStartDate"), is(weekCommencingStartDate));
        assertThat(resultPayload.getString("weekCommencingEndDate"), is(weekCommencingEndDate));
        assertThat(resultPayload.getString("publishedAt"), is(now().toString()));
        assertThat(resultPayload.getString("documentType"), is(publishCourtListType));
        assertThat(resultPayload.getBoolean("isWelsh"), is(false));
        assertThat(resultPayload.getString("courtCentreName"), is(courtCentreName));
        assertThat(resultPayload.getString("welshCourtCentreName"), is(welshCourtCentreName));

        final JsonObject enrichedSite = resultPayload.getJsonArray("courtLists").getJsonObject(0).getJsonObject("crestCourtSite");
        assertThat(enrichedSite.getString("courtCentreAddress1"), is(address1));
        assertThat(enrichedSite.getString("courtCentreAddress2"), is(address2));
    }

    @Test
    void shouldGetWeekCommencingListWithoutEndDate() {
        final String courtCentreId = randomUUID().toString();
        final String weekCommencingStartDate = "2026-05-04";
        final String publishCourtListType = "FIRM";
        final String courtCentreName = "Test Crown Court";
        final String address1 = "The Queen Elizabeth II Law Courts";
        final String address2 = "Derby Square, Liverpool L2 1XA";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.daily.list.payload"),
                createObjectBuilder()
                        .add("courtCentreId", courtCentreId)
                        .add("weekCommencingStartDate", weekCommencingStartDate)
                        .add("publishCourtListType", publishCourtListType)
                        .build());

        final JsonObject crestCourtSite = createObjectBuilder()
                .add("crestCourtSiteId", "415")
                .add("crestCourtSiteName", "Kingston Crown Court")
                .add("courtType", "CROWN")
                .build();
        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", crestCourtSite)
                                .add("sittings", createArrayBuilder().build())
                                .build())
                        .build())
                .build();

        final JsonEnvelope courtListResponse = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.courtlist"),
                courtListPayload);

        final JsonObject courtCentrePayload = createObjectBuilder()
                .add("oucodeL3Name", courtCentreName)
                .add("address1", address1)
                .add("address2", address2)
                .add("isWelsh", false)
                .build();
        final JsonEnvelope courtCentreEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"),
                courtCentrePayload);

        final ArgumentCaptor<JsonEnvelope> captor = ArgumentCaptor.forClass(JsonEnvelope.class);
        when(hearingQueryView.retrieveCourtList(captor.capture())).thenReturn(courtListResponse);
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(false));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(courtCentreEnvelope);

        final JsonEnvelope result = hearingQueryApi.getDailyList(query);

        final JsonObject forwardedPayload = captor.getValue().payloadAsJsonObject();
        assertThat(forwardedPayload.getString("startDate"), is(weekCommencingStartDate));
        assertThat(forwardedPayload.containsKey("endDate"), is(false));

        final JsonObject resultPayload = result.payloadAsJsonObject();
        assertThat(result.metadata().name(), is("listing.search.daily.list.payload"));
        assertThat(resultPayload.getString("weekCommencingStartDate"), is(weekCommencingStartDate));
        assertThat(resultPayload.containsKey("weekCommencingEndDate"), is(false));
        assertThat(resultPayload.getString("documentType"), is(publishCourtListType));
        assertThat(resultPayload.getString("courtCentreName"), is(courtCentreName));

        final JsonObject enrichedSite = resultPayload.getJsonArray("courtLists").getJsonObject(0).getJsonObject("crestCourtSite");
        assertThat(enrichedSite.getString("courtCentreAddress1"), is(address1));
        assertThat(enrichedSite.getString("courtCentreAddress2"), is(address2));
    }

    @Test
    void shouldGetDailyListWithWelshAddresses() {
        final String courtCentreId = randomUUID().toString();
        final String welshAddress1 = "Llys y Goron Caerdydd";
        final String welshAddress2 = "2 Stryd y Parc, Caerdydd CF10 1ET";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.search.daily.list.payload"),
                createObjectBuilder()
                        .add("courtCentreId", courtCentreId)
                        .add("startDate", "2026-06-09")
                        .add("publishCourtListType", "FINAL")
                        .build());

        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", createObjectBuilder()
                                        .add("crestCourtSiteId", "100")
                                        .add("crestCourtSiteName", "Cardiff Crown Court")
                                        .add("courtType", "CROWN")
                                        .build())
                                .build())
                        .build())
                .build();

        final JsonEnvelope courtCentreEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"),
                createObjectBuilder()
                        .add("oucodeL3Name", "Cardiff Crown Court")
                        .add("address1", "Cardiff Crown Court")
                        .add("welshAddress1", welshAddress1)
                        .add("welshAddress2", welshAddress2)
                        .add("isWelsh", true)
                        .build());

        when(hearingQueryView.retrieveCourtList(any(JsonEnvelope.class))).thenReturn(
                envelopeFrom(metadataBuilder().withId(randomUUID()).withName("listing.courtlist"), courtListPayload));
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(true));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(courtCentreEnvelope);

        final JsonEnvelope result = hearingQueryApi.getDailyList(query);
        final JsonObject enrichedSite = result.payloadAsJsonObject()
                .getJsonArray("courtLists").getJsonObject(0).getJsonObject("crestCourtSite");

        assertThat(enrichedSite.getString("welshCourtCentreAddress1"), is(welshAddress1));
        assertThat(enrichedSite.getString("welshCourtCentreAddress2"), is(welshAddress2));
        assertThat(result.payloadAsJsonObject().getBoolean("isWelsh"), is(true));
    }

    @Test
    void shouldGetDailyListWhenCourtCentreNameIsAbsent() {
        final String courtCentreId = randomUUID().toString();

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.search.daily.list.payload"),
                createObjectBuilder()
                        .add("courtCentreId", courtCentreId)
                        .add("startDate", "2026-06-09")
                        .add("publishCourtListType", "DRAFT")
                        .build());

        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", createObjectBuilder()
                                        .add("crestCourtSiteId", "100")
                                        .add("crestCourtSiteName", "Test Crown Court")
                                        .add("courtType", "CROWN")
                                        .build())
                                .build())
                        .build())
                .build();

        final JsonEnvelope courtCentreEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"),
                createObjectBuilder().add("isWelsh", false).build());

        when(hearingQueryView.retrieveCourtList(any(JsonEnvelope.class))).thenReturn(
                envelopeFrom(metadataBuilder().withId(randomUUID()).withName("listing.courtlist"), courtListPayload));
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(false));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(courtCentreEnvelope);

        final JsonObject resultPayload = hearingQueryApi.getDailyList(query).payloadAsJsonObject();

        assertThat(resultPayload.containsKey("courtCentreName"), is(false));
        assertThat(resultPayload.containsKey("welshCourtCentreName"), is(false));
    }

    @Test
    void shouldGetDailyListWhenAllAddressFieldsAbsent() {
        final String courtCentreId = randomUUID().toString();

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.search.daily.list.payload"),
                createObjectBuilder()
                        .add("courtCentreId", courtCentreId)
                        .add("startDate", "2026-06-09")
                        .add("publishCourtListType", "DRAFT")
                        .build());

        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", createObjectBuilder()
                                        .add("crestCourtSiteId", "100")
                                        .add("crestCourtSiteName", "Test Crown Court")
                                        .add("courtType", "CROWN")
                                        .build())
                                .build())
                        .build())
                .build();

        final JsonEnvelope courtCentreEnvelope = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"),
                createObjectBuilder().add("oucodeL3Name", "Test Crown Court").add("isWelsh", false).build());

        when(hearingQueryView.retrieveCourtList(any(JsonEnvelope.class))).thenReturn(
                envelopeFrom(metadataBuilder().withId(randomUUID()).withName("listing.courtlist"), courtListPayload));
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(false));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(courtCentreEnvelope);

        final JsonObject enrichedSite = hearingQueryApi.getDailyList(query).payloadAsJsonObject()
                .getJsonArray("courtLists").getJsonObject(0).getJsonObject("crestCourtSite");

        assertThat(enrichedSite.containsKey("courtCentreAddress1"), is(false));
        assertThat(enrichedSite.containsKey("courtCentreAddress2"), is(false));
        assertThat(enrichedSite.containsKey("welshCourtCentreAddress1"), is(false));
        assertThat(enrichedSite.containsKey("welshCourtCentreAddress2"), is(false));
    }

    @Test
    void shouldReturnEmptyResponseWhenAssemblerReturnsEmpty() {
        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.court.list.payload"),
                createObjectBuilder()
                        .add(COURT_CENTRE_ID, randomUUID().toString())
                        .add(COURT_ROOM_ID, randomUUID().toString())
                        .add(LIST_ID, PUBLIC.toString())
                        .build());

        when(hearingQueryView.getCourtListContent(query)).thenReturn(mock(JsonEnvelope.class));
        when(standardPublicCourtListAssembler.assemble(any(JsonEnvelope.class), any(String.class), any(String.class),
                any(CourtListType.class), any(boolean.class), any(boolean.class))).thenReturn(Optional.empty());

        final JsonEnvelope returnedEnvelope = hearingQueryApi.searchHearingsForCourtListPayload(query);

        assertThat(returnedEnvelope.payloadAsJsonObject().size(), is(0));
    }

    @Test
    void shouldReturnWelshTemplateForOnlinePublicCourtListWhenWelsh() {
        final JsonEnvelope query = envelopeFrom(
                metadataBuilder()
                        .withId(fromString("6d4ced64-b058-4bd4-a652-98d8230b92a5"))
                        .withName("listing.search.court.list.payload"),
                createObjectBuilder()
                        .add(COURT_CENTRE_ID, randomUUID().toString())
                        .add(COURT_ROOM_ID, randomUUID().toString())
                        .add(LIST_ID, ONLINE_PUBLIC.toString())
                        .build());

        when(standardPublicCourtListAssembler.assemble(any(), any(String.class), any(String.class),
                any(CourtListType.class), any(boolean.class), any(boolean.class)))
                .thenReturn(Optional.of(createObjectBuilder().add("id", "id1").build()));
        when(referenceDataService.isHearingLanguageWelsh(any(), any(String.class))).thenReturn(Optional.of(true));

        final JsonEnvelope returnedEnvelope = hearingQueryApi.searchHearingsForCourtListPayload(query);

        assertThat(returnedEnvelope.payloadAsJsonObject().getString("templateName"), is("OnlinePublicCourtListEnglishWelsh"));
    }

    @Test
    void shouldNotEnrichApplicationWhenDetailsNotFound() {
        final String applicationId = "7ab2ed6a-bf9a-4539-848b-48012032c97c";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.search.hearings"),
                createObjectBuilder().build());

        final JsonEnvelope viewResponse = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.search.hearings"),
                createObjectBuilder()
                        .add("hearings", createArrayBuilder()
                                .add(createObjectBuilder()
                                        .add("id", randomUUID().toString())
                                        .add("courtApplications", createArrayBuilder()
                                                .add(createObjectBuilder().add("id", applicationId).build())
                                                .build())
                                        .build())
                                .build())
                        .build());

        when(hearingQueryView.searchHearings(query)).thenReturn(viewResponse);
        when(progressionService.getApplicationDetails(any(JsonEnvelope.class), eq(fromString(applicationId))))
                .thenReturn(Optional.empty());

        final JsonEnvelope result = hearingQueryApi.searchHearings(query);

        final JsonObject resultApplication = result.payloadAsJsonObject()
                .getJsonArray("hearings").getJsonObject(0)
                .getJsonArray("courtApplications").getJsonObject(0);
        assertThat(resultApplication.containsKey("applicationTypeCode"), is(false));
    }

    @Test
    void shouldNotEnrichApplicationWhenFetchThrowsException() {
        final String applicationId = "170fec9f-b8a3-4e64-92ce-ed051cfd405e";

        final JsonEnvelope query = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.search.hearings"),
                createObjectBuilder().build());

        final JsonEnvelope viewResponse = envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.search.hearings"),
                createObjectBuilder()
                        .add("hearings", createArrayBuilder()
                                .add(createObjectBuilder()
                                        .add("id", randomUUID().toString())
                                        .add("courtApplications", createArrayBuilder()
                                                .add(createObjectBuilder().add("id", applicationId).build())
                                                .build())
                                        .build())
                                .build())
                        .build());

        when(hearingQueryView.searchHearings(query)).thenReturn(viewResponse);
        when(progressionService.getApplicationDetails(any(JsonEnvelope.class), eq(fromString(applicationId))))
                .thenThrow(new RuntimeException("Service unavailable"));

        final JsonEnvelope result = hearingQueryApi.searchHearings(query);

        final JsonObject resultApplication = result.payloadAsJsonObject()
                .getJsonArray("hearings").getJsonObject(0)
                .getJsonArray("courtApplications").getJsonObject(0);
        assertThat(resultApplication.containsKey("applicationTypeCode"), is(false));
    }

    @Test
    void shouldAddJudiciaryNamePartsFromReferenceData() {
        final String judicialId = randomUUID().toString();
        final JsonObject judge = createObjectBuilder()
                .add("id", judicialId)
                .add("titleJudicialPrefix", "His Honour Judge")
                .add("titlePrefix", "Mr")
                .add("forenames", "Mark J")
                .add("surname", "Williams")
                .add("titleSuffix", "KC")
                .add("titleJudiciaryPrefixWelsh", "Ei Anrhydedd Barnwr")
                .add("titlePrefixWelsh", "Mr Cymraeg")
                .add("titleSuffixWelsh", "CB")
                .build();

        final JsonObject enrichedJudiciary = dailyListWithOneJudge(judicialId, judge, createObjectBuilder().build())
                .getJsonArray("courtLists").getJsonObject(0)
                .getJsonArray("sittings").getJsonObject(0)
                .getJsonArray("judiciary").getJsonObject(0);

        assertThat(enrichedJudiciary.getString("judiciaryTitle"), is("His Honour Judge"));
        assertThat(enrichedJudiciary.getString("judiciaryForenames"), is("Mark J"));
        assertThat(enrichedJudiciary.getString("judiciarySurname"), is("Williams"));
        assertThat(enrichedJudiciary.getString("judiciaryTitleSuffix"), is("KC"));
        assertThat(enrichedJudiciary.getString("welshJudiciaryTitle"), is("Ei Anrhydedd Barnwr"));
        assertThat(enrichedJudiciary.getString("welshJudiciaryTitleSuffix"), is("CB"));
    }

    @Test
    void shouldFallBackToTitlePrefixAndOmitBlankJudiciaryNameParts() {
        final String judicialId = randomUUID().toString();
        final JsonObject judge = createObjectBuilder()
                .add("id", judicialId)
                .add("titleJudicialPrefix", "")
                .add("titlePrefix", "Mr")
                .add("surname", "Williams")
                .add("titleSuffix", "")
                .build();

        final JsonObject enrichedJudiciary = dailyListWithOneJudge(judicialId, judge, createObjectBuilder().build())
                .getJsonArray("courtLists").getJsonObject(0)
                .getJsonArray("sittings").getJsonObject(0)
                .getJsonArray("judiciary").getJsonObject(0);

        assertThat(enrichedJudiciary.getString("judiciaryTitle"), is("Mr"));
        assertThat(enrichedJudiciary.getString("judiciarySurname"), is("Williams"));
        assertThat(enrichedJudiciary.containsKey("judiciaryForenames"), is(false));
        assertThat(enrichedJudiciary.containsKey("judiciaryTitleSuffix"), is(false));
        assertThat(enrichedJudiciary.containsKey("welshJudiciaryTitle"), is(false));
        assertThat(enrichedJudiciary.containsKey("welshJudiciaryTitleSuffix"), is(false));
    }

    @Test
    void shouldAddCourtCentreAddressLinesThreeToFivePostcodeAndWelshEquivalents() {
        final String judicialId = randomUUID().toString();
        final JsonObject courtCentre = createObjectBuilder()
                .add("address3", "Address three")
                .add("address4", "Address four")
                .add("address5", "Address five")
                .add("postcode", "CF10 1ET")
                .add("welshAddress3", "Cyfeiriad tri")
                .add("welshAddress4", "Cyfeiriad pedwar")
                .add("welshAddress5", "Cyfeiriad pump")
                .build();

        final JsonObject site = dailyListWithOneJudge(judicialId, createObjectBuilder().add("id", judicialId).build(), courtCentre)
                .getJsonArray("courtLists").getJsonObject(0).getJsonObject("crestCourtSite");

        assertThat(site.getString("courtCentreAddress3"), is("Address three"));
        assertThat(site.getString("courtCentreAddress4"), is("Address four"));
        assertThat(site.getString("courtCentreAddress5"), is("Address five"));
        assertThat(site.getString("courtCentrePostcode"), is("CF10 1ET"));
        assertThat(site.getString("welshCourtCentreAddress3"), is("Cyfeiriad tri"));
        assertThat(site.getString("welshCourtCentreAddress4"), is("Cyfeiriad pedwar"));
        assertThat(site.getString("welshCourtCentreAddress5"), is("Cyfeiriad pump"));
    }

    @Test
    void shouldOmitCourtCentreAddressDetailsThatReferenceDataDoesNotHold() {
        final String judicialId = randomUUID().toString();
        final JsonObject courtCentre = createObjectBuilder().add("address3", "").add("postcode", "CF10 1ET").build();

        final JsonObject site = dailyListWithOneJudge(judicialId, createObjectBuilder().add("id", judicialId).build(), courtCentre)
                .getJsonArray("courtLists").getJsonObject(0).getJsonObject("crestCourtSite");

        assertThat(site.getString("courtCentrePostcode"), is("CF10 1ET"));
        assertThat(site.containsKey("courtCentreAddress3"), is(false));
        assertThat(site.containsKey("courtCentreAddress4"), is(false));
        assertThat(site.containsKey("welshCourtCentreAddress3"), is(false));
    }

    @Test
    void shouldAddSittingNoteForTheSittingsCourtRoomAndDate() {
        final String courtCentreId = randomUUID().toString();
        final UUID roomWithNote = randomUUID();
        final UUID roomWithoutNote = randomUUID();
        final String sittingDate = "2026-05-07";

        final JsonObject payload = dailyListWithSittings(courtCentreId, List.of(
                sittingFor(roomWithNote, sittingDate), sittingFor(roomWithoutNote, sittingDate)),
                createObjectBuilder().build());
        when(notesService.findNotes(any(List.class))).thenReturn(List.of(
                new Notes(randomUUID(), roomWithNote, LocalDate.parse(sittingDate), "Court 1 sits late"),
                new Notes(randomUUID(), roomWithoutNote, LocalDate.parse(sittingDate), "")));

        final JsonObject result = hearingQueryApi.getCrownList(dailyListQuery(courtCentreId, "2026-05-07")).payloadAsJsonObject();

        final JsonArray sittings = result.getJsonArray("courtLists").getJsonObject(0).getJsonArray("sittings");
        assertThat(sittings.getJsonObject(0).getString("sittingNote"), is("Court 1 sits late"));
        assertThat(sittings.getJsonObject(1).containsKey("sittingNote"), is(false));

        final ArgumentCaptor<List<ListingNotesCollection>> keys = ArgumentCaptor.forClass(List.class);
        verify(notesService).findNotes(keys.capture());
        assertThat(keys.getValue().size(), is(2));
        assertThat(payload.containsKey("courtLists"), is(true));
    }

    @Test
    void shouldNotLookUpSittingNotesWhenNoSittingHasACourtRoom() {
        final String courtCentreId = randomUUID().toString();
        dailyListWithSittings(courtCentreId, List.of(createObjectBuilder().add("sittingDate", "2026-05-07").build()), createObjectBuilder().build());

        final JsonObject result = hearingQueryApi.getCrownList(dailyListQuery(courtCentreId, "2026-05-07")).payloadAsJsonObject();

        verify(notesService, never()).findNotes(any(List.class));
        assertThat(result.getJsonArray("courtLists").getJsonObject(0).getJsonArray("sittings").getJsonObject(0).containsKey("sittingNote"), is(false));
    }

    @Test
    void shouldSkipANoteWithNoCourtRoomOrDateInsteadOfFailingTheWholeList() {
        final String courtCentreId = randomUUID().toString();
        final UUID room = randomUUID();
        final String sittingDate = "2026-05-07";
        dailyListWithSittings(courtCentreId, List.of(sittingFor(room, sittingDate)), createObjectBuilder().build());
        when(notesService.findNotes(any(List.class))).thenReturn(List.of(
                new Notes(randomUUID(), null, LocalDate.parse(sittingDate), "No room"),
                new Notes(randomUUID(), room, null, "No date"),
                new Notes(randomUUID(), room, LocalDate.parse(sittingDate), "Kept")));

        final JsonObject sitting = hearingQueryApi.getCrownList(dailyListQuery(courtCentreId, sittingDate)).payloadAsJsonObject()
                .getJsonArray("courtLists").getJsonObject(0).getJsonArray("sittings").getJsonObject(0);

        assertThat(sitting.getString("sittingNote"), is("Kept"));
    }

    @Test
    void shouldLeaveOutOnlyTheNoteOfASittingWithAnUnreadableDateOrCourtRoom() {
        final String courtCentreId = randomUUID().toString();
        final UUID room = randomUUID();
        final String sittingDate = "2026-05-07";
        dailyListWithSittings(courtCentreId, List.of(
                sittingFor(room, sittingDate),
                sittingFor(room, "2026-05-07T10:00:00Z"),
                createObjectBuilder().add("courtRoomId", "not-a-uuid").add("sittingDate", sittingDate).build()),
                createObjectBuilder().build());
        when(notesService.findNotes(any(List.class))).thenReturn(List.of(new Notes(randomUUID(), room, LocalDate.parse(sittingDate), "Kept")));

        final JsonArray sittings = hearingQueryApi.getCrownList(dailyListQuery(courtCentreId, sittingDate)).payloadAsJsonObject()
                .getJsonArray("courtLists").getJsonObject(0).getJsonArray("sittings");

        assertThat(sittings.getJsonObject(0).getString("sittingNote"), is("Kept"));
        assertThat(sittings.getJsonObject(1).containsKey("sittingNote"), is(false));
        assertThat(sittings.getJsonObject(2).containsKey("sittingNote"), is(false));
        final ArgumentCaptor<List<ListingNotesCollection>> keys = ArgumentCaptor.forClass(List.class);
        verify(notesService).findNotes(keys.capture());
        assertThat(keys.getValue().size(), is(1));
    }

    @Test
    void shouldLeaveAJudiciaryEntryWithNoJudicialIdAsItIsInsteadOfFailing() {
        final String courtCentreId = randomUUID().toString();
        final String judicialId = randomUUID().toString();
        final JsonObject sitting = createObjectBuilder()
                .add("sittingDate", "2026-05-07")
                .add("judiciary", createArrayBuilder()
                        .add(createObjectBuilder().add("judicialId", judicialId))
                        .add(createObjectBuilder().add("isBenchChairman", false)))
                .build();
        dailyListWithSittings(courtCentreId, List.of(sitting), createObjectBuilder().build());
        when(referenceDataService.getJudiciariesByIdList(eq(List.of(fromString(judicialId))), any(JsonEnvelope.class))).thenReturn(envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.judiciaries"),
                createObjectBuilder().add("judiciaries", createArrayBuilder().add(createObjectBuilder().add("id", judicialId).add("surname", "Williams"))).build()));

        final JsonArray judiciary = hearingQueryApi.getDailyList(dailyListQuery(courtCentreId, "2026-05-07")).payloadAsJsonObject()
                .getJsonArray("courtLists").getJsonObject(0).getJsonArray("sittings").getJsonObject(0).getJsonArray("judiciary");

        assertThat(judiciary.size(), is(2));
        assertThat(judiciary.getJsonObject(1).containsKey("judicialId"), is(false));
        assertThat(judiciary.getJsonObject(1).containsKey("judiciaryName"), is(false));
    }

    private JsonObject sittingFor(final UUID courtRoomId, final String sittingDate) {
        return createObjectBuilder().add("courtRoomId", courtRoomId.toString()).add("sittingDate", sittingDate).build();
    }

    private JsonEnvelope dailyListQuery(final String courtCentreId, final String startDate) {
        return envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.search.daily.list.payload"),
                createObjectBuilder().add("courtCentreId", courtCentreId).add("startDate", startDate).add("publishCourtListType", "FINAL").build());
    }

    /**
     * Stubs the court list, court centre reference data and (optionally) judiciary reference data, and returns the
     * court list payload that the query layer would have returned, for the given sittings.
     */
    private JsonObject dailyListWithSittings(final String courtCentreId, final List<JsonObject> sittings, final JsonObject courtCentre) {
        final JsonArrayBuilder sittingsBuilder = createArrayBuilder();
        sittings.forEach(sittingsBuilder::add);
        final JsonObject courtListPayload = createObjectBuilder()
                .add("courtCentreId", courtCentreId)
                .add("courtLists", createArrayBuilder()
                        .add(createObjectBuilder()
                                .add("crestCourtSite", createObjectBuilder()
                                        .add("crestCourtSiteId", "415")
                                        .add("crestCourtSiteName", "Kingston Crown Court")
                                        .add("courtType", "CROWN")
                                        .build())
                                .add("sittings", sittingsBuilder.build())
                                .build())
                        .build())
                .build();
        when(hearingQueryView.retrieveCourtList(any(JsonEnvelope.class))).thenReturn(envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("listing.courtlist"), courtListPayload));
        when(referenceDataService.isHearingLanguageWelsh(any(), eq(courtCentreId))).thenReturn(Optional.of(false));
        when(referenceDataService.getCourtCentreById(any(UUID.class), any(JsonEnvelope.class))).thenReturn(envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.courtroom"), courtCentre));
        return courtListPayload;
    }

    private JsonObject dailyListWithOneJudge(final String judicialId, final JsonObject judge, final JsonObject courtCentre) {
        final String courtCentreId = randomUUID().toString();
        final JsonObject sitting = createObjectBuilder()
                .add("sittingDate", "2026-05-07")
                .add("judiciary", createArrayBuilder().add(createObjectBuilder().add("judicialId", judicialId).build()).build())
                .build();
        dailyListWithSittings(courtCentreId, List.of(sitting), courtCentre);
        when(referenceDataService.getJudiciariesByIdList(eq(List.of(fromString(judicialId))), any(JsonEnvelope.class))).thenReturn(envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.judiciaries"),
                createObjectBuilder().add("judiciaries", createArrayBuilder().add(judge).build()).build()));
        return hearingQueryApi.getCrownList(dailyListQuery(courtCentreId, "2026-05-07")).payloadAsJsonObject();
    }

    @Test
    void shouldReturnLinkedCasesAndTheOtherAdditionalDataOnlyInTheCrownListPayload() {
        final String courtCentreId = randomUUID().toString();
        final String judicialId = randomUUID().toString();
        final UUID courtRoomId = randomUUID();
        final String sittingDate = "2026-05-07";
        stubCourtListWithEveryAdditionalItem(courtCentreId, judicialId, courtRoomId, sittingDate);
        when(notesService.findNotes(any(List.class))).thenReturn(List.of(new Notes(randomUUID(), courtRoomId, LocalDate.parse(sittingDate), "Court 1 sits late")));

        final JsonEnvelope result = hearingQueryApi.getCrownList(dailyListQuery(courtCentreId, sittingDate));

        assertThat(result.metadata().name(), is("listing.search.crown.list.payload"));
        final JsonObject courtList = result.payloadAsJsonObject().getJsonArray("courtLists").getJsonObject(0);
        final JsonObject sitting = courtList.getJsonArray("sittings").getJsonObject(0);
        assertThat(sitting.getString("sittingNote"), is("Court 1 sits late"));
        assertThat(sitting.getJsonArray("judiciary").getJsonObject(0).getString("judiciarySurname"), is("Williams"));
        assertThat(courtList.getJsonObject("crestCourtSite").getString("courtCentrePostcode"), is("CF10 1ET"));
        assertThat(sitting.getJsonArray("hearings").getJsonObject(0).getJsonArray("linkedCases").getJsonObject(0).getString("caseUrn"), is("LINKEDURN001"));
    }

    @Test
    void shouldLeaveTheDailyListPayloadWithoutAnyOfTheAdditionalData() {
        final String courtCentreId = randomUUID().toString();
        final String judicialId = randomUUID().toString();
        final UUID courtRoomId = randomUUID();
        final String sittingDate = "2026-05-07";
        stubCourtListWithEveryAdditionalItem(courtCentreId, judicialId, courtRoomId, sittingDate);

        final JsonEnvelope result = hearingQueryApi.getDailyList(dailyListQuery(courtCentreId, sittingDate));

        assertThat(result.metadata().name(), is("listing.search.daily.list.payload"));
        final JsonObject courtList = result.payloadAsJsonObject().getJsonArray("courtLists").getJsonObject(0);
        final JsonObject sitting = courtList.getJsonArray("sittings").getJsonObject(0);
        final JsonObject judiciary = sitting.getJsonArray("judiciary").getJsonObject(0);
        final JsonObject hearing = sitting.getJsonArray("hearings").getJsonObject(0);
        final JsonObject site = courtList.getJsonObject("crestCourtSite");
        assertThat(sitting.containsKey("sittingNote"), is(false));
        assertThat(hearing.containsKey("linkedCases"), is(false));
        assertThat(hearing.getString("applicationReference"), is("APP1"));
        Arrays.asList("judiciaryTitle", "judiciaryForenames", "judiciarySurname", "judiciaryTitleSuffix", "welshJudiciaryTitle", "welshJudiciaryTitleSuffix")
                .forEach(key -> assertThat(key, judiciary.containsKey(key), is(false)));
        Arrays.asList("courtCentreAddress3", "courtCentreAddress4", "courtCentreAddress5", "courtCentrePostcode", "welshCourtCentreAddress3", "welshCourtCentreAddress4", "welshCourtCentreAddress5")
                .forEach(key -> assertThat(key, site.containsKey(key), is(false)));
        assertThat(site.getString("courtCentreAddress1"), is("Address one"));
        verify(notesService, never()).findNotes(any(List.class));
    }

    /**
     * A court list whose single sitting has a judge, a court room and a hearing with linked cases, and reference data
     * that holds every additional item, so a test can see which of them each endpoint returns.
     */
    private void stubCourtListWithEveryAdditionalItem(final String courtCentreId, final String judicialId, final UUID courtRoomId, final String sittingDate) {
        final JsonObject hearing = createObjectBuilder()
                .add("applicationReference", "APP1")
                .add("linkedCases", createArrayBuilder().add(createObjectBuilder().add("caseId", randomUUID().toString()).add("caseUrn", "LINKEDURN001")))
                .build();
        final JsonObject sitting = createObjectBuilder()
                .add("courtRoomId", courtRoomId.toString())
                .add("sittingDate", sittingDate)
                .add("judiciary", createArrayBuilder().add(createObjectBuilder().add("judicialId", judicialId)))
                .add("hearings", createArrayBuilder().add(hearing))
                .build();
        final JsonObject courtCentre = createObjectBuilder()
                .add("address1", "Address one")
                .add("address3", "Address three")
                .add("postcode", "CF10 1ET")
                .add("welshAddress3", "Cyfeiriad tri")
                .build();
        dailyListWithSittings(courtCentreId, List.of(sitting), courtCentre);
        when(referenceDataService.getJudiciariesByIdList(eq(List.of(fromString(judicialId))), any(JsonEnvelope.class))).thenReturn(envelopeFrom(
                metadataBuilder().withId(randomUUID()).withName("referencedata.query.judiciaries"),
                createObjectBuilder().add("judiciaries", createArrayBuilder().add(createObjectBuilder()
                        .add("id", judicialId).add("surname", "Williams").add("forenames", "Mark J").add("titleJudicialPrefix", "His Honour Judge"))).build()));
    }

    private JsonObject returnAsJsonObject(final String expectedJsonPath) {
        final String payload = FileUtil.getPayload(expectedJsonPath);
        try (JsonReader jsonReader = createReader(new StringReader(payload))) {
            return jsonReader.readObject();
        }
    }

}
