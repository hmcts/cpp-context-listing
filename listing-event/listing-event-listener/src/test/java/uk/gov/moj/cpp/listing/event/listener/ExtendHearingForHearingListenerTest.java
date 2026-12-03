package uk.gov.moj.cpp.listing.event.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.justice.listing.events.*;
import uk.gov.justice.services.common.converter.JsonObjectToObjectConverter;
import uk.gov.justice.services.common.converter.jackson.ObjectMapperProducer;
import uk.gov.justice.services.messaging.Envelope;
import uk.gov.justice.services.test.utils.framework.api.JsonObjectConvertersFactory;
import uk.gov.moj.cpp.listing.event.service.HearingSearchSyncService;
import uk.gov.moj.cpp.listing.persistence.repository.HearingRepository;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static java.util.UUID.randomUUID;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;
import static uk.gov.moj.cpp.listing.event.listener.utils.HearingUtils.*;

import jakarta.json.JsonObject;

@ExtendWith(MockitoExtension.class)
public class ExtendHearingForHearingListenerTest {
    @Spy
    private OffenceComparator manageOffence;
    @Mock
    private HearingRepository hearingRepository;
    @Mock
    private HearingSearchSyncService hearingSearchSyncService;
    @Mock
    private uk.gov.moj.cpp.listing.persistence.entity.Hearing hearingEntity;
    @Mock
    private JsonNode jsonNode;
    @Mock
    private HearingDeleted hearingDeleted;
    @Mock
    private HearingPartiallyUpdated hearingPartiallyUpdated;
    @InjectMocks
    private ExtendHearingForHearingListener extendHearingForHearingListener;
    @Mock
    private uk.gov.moj.cpp.listing.persistence.entity.Hearing hearing;
    @Mock
    ObjectNode properties;

    private static final String LISTED_CASES_FIELD = "listedCases";
    private static final String DEFENCE_COUNSELS = "defenceCounsels";

    @Spy
    private ObjectMapper mapper = new ObjectMapperProducer().objectMapper();

    @Spy
    private JsonObjectToObjectConverter jsonObjectConverter = new JsonObjectConvertersFactory().jsonObjectToObjectConverter();

    @Test
    public void shouldAddedCasesForHearing() throws IOException {

        final UUID caseId1 = randomUUID();
        final UUID caseId2 = randomUUID();
        final UUID caseId3 = randomUUID();
        final UUID defId1 = randomUUID();
        final UUID defId2 = randomUUID();
        final UUID defId3 = randomUUID();
        final UUID defId4 = randomUUID();
        final UUID offId1 = randomUUID();
        final UUID offId2 = randomUUID();
        final UUID offId3 = randomUUID();
        final UUID offId4 = randomUUID();
        final UUID offId5 = randomUUID();
        final UUID offId6 = randomUUID();

        final Envelope<AddedCasesForHearing> envelope = (Envelope<AddedCasesForHearing>) mock(Envelope.class);

        final List<ListedCase> listedCasesToAdd = createListedCasesToAdd(caseId2, caseId3, defId2, defId3, defId4, offId4, offId5, offId6);

        final AddedCasesForHearing addedCasesForHearing = AddedCasesForHearing.addedCasesForHearing()
                .withHearingId(UUID.randomUUID())
                .withUnAllocatedListedCases(listedCasesToAdd)
                .build();

        final ObjectMapper objectMapper = new ObjectMapper();
        final List<uk.gov.justice.listing.events.ListedCase> testCases = createListedCases(caseId1, caseId2, defId1, defId2, offId1, offId2, offId3);
        final String testCasesString = mapper.writeValueAsString(testCases);
        final JsonNode testCasesProperties = objectMapper.readTree(testCasesString);

        given(envelope.payload()).willReturn(addedCasesForHearing);
        given(hearingRepository.findBy(any((UUID.class)))).willReturn(hearing);
        given(hearing.getProperties()).willReturn(properties);
        given(properties.get(LISTED_CASES_FIELD)).willReturn(testCasesProperties);

        final ArgumentCaptor<ArrayNode> objectNodeCaptor =
                ArgumentCaptor.forClass(ArrayNode.class);

        extendHearingForHearingListener.hearingAddedCasesForHearing(envelope);
        verify(properties).replace(any(), objectNodeCaptor.capture());
        verify(hearingRepository).save(any(uk.gov.moj.cpp.listing.persistence.entity.Hearing.class));
    }

    @Test
    public void shouldHandleCasesAddedToHearing() throws IOException {

        final UUID caseId1 = randomUUID();
        final UUID caseId2 = randomUUID();
        final UUID caseId3 = randomUUID();
        final UUID defId1 = randomUUID();
        final UUID defId2 = randomUUID();
        final UUID defId3 = randomUUID();
        final UUID defId4 = randomUUID();
        final UUID offId1 = randomUUID();
        final UUID offId2 = randomUUID();
        final UUID offId3 = randomUUID();
        final UUID offId4 = randomUUID();
        final UUID offId5 = randomUUID();
        final UUID offId6 = randomUUID();

        final Envelope<CasesAddedToHearing> envelope = (Envelope<CasesAddedToHearing>) mock(Envelope.class);

        final List<ListedCase> listedCasesToAdd = createListedCasesToAdd(caseId2, caseId3, defId2, defId3, defId4, offId4, offId5, offId6);

        final CasesAddedToHearing casesAddedToHearing = CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(UUID.randomUUID())
                .withUnAllocatedListedCases(listedCasesToAdd)
                .build();

        final ObjectMapper objectMapper = new ObjectMapper();
        final List<uk.gov.justice.listing.events.ListedCase> testCases = createListedCases(caseId1, caseId2, defId1, defId2, offId1, offId2, offId3);
        final String testCasesString = mapper.writeValueAsString(testCases);
        final JsonNode testCasesProperties = objectMapper.readTree(testCasesString);

        given(envelope.payload()).willReturn(casesAddedToHearing);
        given(hearingRepository.findBy(any((UUID.class)))).willReturn(hearing);
        given(hearing.getProperties()).willReturn(properties);
        given(properties.get(LISTED_CASES_FIELD)).willReturn(testCasesProperties);

        final ArgumentCaptor<ArrayNode> objectNodeCaptor =
                ArgumentCaptor.forClass(ArrayNode.class);

        extendHearingForHearingListener.handleCasesAddedToHearingEvent(envelope);
        verify(properties).replace(any(), objectNodeCaptor.capture());
        verify(hearingRepository).save(any(uk.gov.moj.cpp.listing.persistence.entity.Hearing.class));
    }

    @Test
    public void shouldHandleDuplicateCasesAddedToHearing() throws IOException {

        final UUID caseId1 = randomUUID();
        final UUID caseId2 = randomUUID();
        final UUID caseId3 = randomUUID();
        final UUID defId1 = randomUUID();
        final UUID defId2 = randomUUID();
        final UUID defId3 = randomUUID();
        final UUID defId4 = randomUUID();
        final UUID offId1 = randomUUID();
        final UUID offId2 = randomUUID();
        final UUID offId3 = randomUUID();
        final UUID offId4 = randomUUID();
        final UUID offId5 = randomUUID();
        final UUID offId6 = randomUUID();

        final Envelope<CasesAddedToHearing> envelope = (Envelope<CasesAddedToHearing>) mock(Envelope.class);

        final List<ListedCase> listedCasesToAdd = createListedCasesToAdd(caseId2, caseId3, defId2, defId3, defId4, offId4, offId5, offId6);
        listedCasesToAdd.addAll(createListedCasesToAdd(caseId2, caseId3, defId2, defId3, defId4, offId4, offId5, offId6));
        final CasesAddedToHearing casesAddedToHearing = CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(UUID.randomUUID())
                .withUnAllocatedListedCases(listedCasesToAdd)
                .build();

        final ObjectMapper objectMapper = new ObjectMapper();
        final List<uk.gov.justice.listing.events.ListedCase> testCases = createListedCases(caseId1, caseId2, defId1, defId2, offId1, offId2, offId3);
        testCases.addAll(createListedCases(caseId1, caseId2, defId1, defId2, offId1, offId2, offId3));
        final String testCasesString = mapper.writeValueAsString(testCases);
        final JsonNode testCasesProperties = objectMapper.readTree(testCasesString);

        given(envelope.payload()).willReturn(casesAddedToHearing);
        given(hearingRepository.findBy(any((UUID.class)))).willReturn(hearing);
        given(hearing.getProperties()).willReturn(properties);
        given(properties.get(LISTED_CASES_FIELD)).willReturn(testCasesProperties);

        final ArgumentCaptor<ArrayNode> objectNodeCaptor =
                ArgumentCaptor.forClass(ArrayNode.class);


        extendHearingForHearingListener.handleCasesAddedToHearingEvent(envelope);
        verify(properties).replace(any(), objectNodeCaptor.capture());
        verify(hearingRepository).save(any(uk.gov.moj.cpp.listing.persistence.entity.Hearing.class));

        assertThat(objectNodeCaptor.getValue().size(), Matchers.is(3));

    }

    @Test
    public void shouldHearingBeDeleted() {
        final Envelope<HearingDeleted> envelope = (Envelope<HearingDeleted>) mock(Envelope.class);

        hearingDeleted = HearingDeleted.hearingDeleted()
                .withHearingIdToBeDeleted(HEARING_ID)
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingDeleted.getHearingIdToBeDeleted()).build();

        given(envelope.payload()).willReturn(hearingDeleted);

        doReturn(hearingEntity).when(hearingRepository).findBy(hearingDeleted.getHearingIdToBeDeleted());

        extendHearingForHearingListener.hearingDeleted(envelope);

        verify(hearingRepository).findBy(hearingDeleted.getHearingIdToBeDeleted());
        verify(hearingRepository).remove(hearingEntity);
    }

    @Test
    public void shouldHearingBeDeletedWhenThereIsNoHearing() {
        final Envelope<HearingDeleted> envelope = (Envelope<HearingDeleted>) mock(Envelope.class);

        hearingDeleted = HearingDeleted.hearingDeleted()
                .withHearingIdToBeDeleted(HEARING_ID)
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingDeleted.getHearingIdToBeDeleted()).build();

        given(envelope.payload()).willReturn(hearingDeleted);

        doReturn(null).when(hearingRepository).findBy(hearingDeleted.getHearingIdToBeDeleted());

        extendHearingForHearingListener.hearingDeleted(envelope);

        verify(hearingRepository).findBy(hearingDeleted.getHearingIdToBeDeleted());
        verify(hearingRepository, never()).remove(any());
    }


    @Test
    public void shouldHearingBeUpdatedPartially() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        final JsonNode hearingObj = buildHearingEntity();

        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCases())
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingObj).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);

        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());
        verify(hearingRepository).save(hearingEntity);
    }

    @Test
    public void shouldHearingBeUpdatedPartiallyForUnallocatedHearings() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        final JsonNode hearingObj = buildHearingEntity();

        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCases())
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingObj).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);

        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());
        verify(hearingRepository).save(hearingEntity);
    }

    @Test
    public void shouldHearingBeUpdatedPartiallyByCases() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        final JsonNode hearingObj = buildHearingEntity();

        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCases())
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingObj).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);

        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        verify(hearingRepository).save(hearingEntity);
    }


    @Test
    public void shouldHearingBeUpdatedPartiallyByOffences() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        final JsonNode hearingObj = buildHearingEntity();

        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCases())
                .withSplitHearing("unallocated")
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingObj).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);

        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());
        verify(hearingRepository).save(hearingEntity);
    }

    @Test
    public void shouldHearingWithDefenceCounselsBeUpdatedPartially() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        final JsonNode hearingEntityProperties = buildHearingEntityProperties();

        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCases())
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingEntityProperties).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);


        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());
        verify(hearingRepository).save(hearingEntity);

        assertThat(hearingEntity.getProperties().get(DEFENCE_COUNSELS).toString().contains(DEF_ID1.toString()), Matchers.is(false));
        assertThat(hearingEntity.getProperties().get(DEFENCE_COUNSELS).toString().contains(DEF_ID2.toString()), Matchers.is(true));
    }

    @Test
    public void shouldPartiallyUpdateUnallocatedHearingForFirstOffenceSplitInMultipleOffences() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        final JsonNode hearingEntityProperties = buildHearingEntityWithSingleDefMultiOffenceProperties();

        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCases())
                .withSplitHearing("unallocated")
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingEntityProperties).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);

        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());
        verify(hearingRepository).save(hearingEntity);

        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID1.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID2.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID3.toString()));
    }

    @Test
    public void shouldPartiallyUpdateUnallocatedHearingForFirstCaseInMultiCasesDefendantsOffences() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        final JsonNode hearingObj = buildHearingEntity();

        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCases())
                .withSplitHearing("unallocated")
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingObj).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);

        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());
        verify(hearingRepository).save(hearingEntity);

        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(CASE_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID1.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(CASE_ID2.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID2.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID2.toString()));
    }

    @Test
    public void shouldPartiallyUpdateUnalloactedHearinForSecondCaseInMultiCasesDefendantsOffences() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        final JsonNode hearingObj = buildHearingEntity();

        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCase2())
                .withSplitHearing("unallocated")
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingObj).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);

        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());
        verify(hearingRepository).save(hearingEntity);

        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(CASE_ID1.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID1.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(CASE_ID2.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID2.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID2.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID3.toString()));

    }

    @Test
    public void shouldPartiallyUpdateUnalloactedHearinForMultiCasesDefendantsOffences() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        final JsonNode hearingObj = buildHearingEntity();

        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCaseForMultiple())
                .withSplitHearing("unallocated")
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingObj).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);

        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());
        verify(hearingRepository).save(hearingEntity);

        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(CASE_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(CASE_ID2.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID2.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID2.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID3.toString()));

    }

    @Test
    public void shouldPartiallyUpdateUnalloactedHearinForCasesMultiDefendantsOffences() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        JsonObject incomingHearingJsonObject;



        final JsonNode hearingObj = buildHearingEntityForMultiDefendants();


        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCaseForMultipleDefendants())
                .withSplitHearing("unallocated")
                .build();


        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingObj).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);

        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());
        verify(hearingRepository).save(hearingEntity);

        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(CASE_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID2.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID2.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID3.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID4.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID3.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID5.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID6.toString()));

    }

    @Test
    public void shouldPartiallUpdateUnallocatedHearingWithSecondOffenceInMultipleOffences() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        final JsonNode hearingEntityProperties = buildHearingEntityWithSingleDefMultiOffenceProperties();

        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCases(OFF_ID2))
                .withSplitHearing("unallocated")
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingEntityProperties).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);

        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());
        verify(hearingRepository).save(hearingEntity);

        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID1.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID2.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID3.toString()));
    }

    @Test
    public void shouldPartiallyUpdateUnallocatedHearingForFirstOffenceInMultiOffenceSplit() throws IOException {
        final Envelope<HearingPartiallyUpdated> envelope = (Envelope<HearingPartiallyUpdated>) mock(Envelope.class);
        final JsonNode hearingEntityProperties = buildHearingEntityWithSingleDefMultiOffenceProperties();

        hearingPartiallyUpdated = HearingPartiallyUpdated.hearingPartiallyUpdated()
                .withHearingIdToBeUpdated(HEARING_ID)
                .withProsecutionCases(buildEventProsecutionCases())
                .withSplitHearing("unallocated")
                .build();

        hearingEntity = uk.gov.moj.cpp.listing.persistence.entity.Hearing.builder()
                .withId(hearingPartiallyUpdated.getHearingIdToBeUpdated())
                .withProperties(hearingEntityProperties).build();

        given(envelope.payload()).willReturn(hearingPartiallyUpdated);


        doReturn(hearingEntity).when(hearingRepository).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());

        extendHearingForHearingListener.hearingPartiallyUpdated(envelope);

        verify(hearingRepository, times(2)).findBy(hearingPartiallyUpdated.getHearingIdToBeUpdated());
        verify(hearingRepository).save(hearingEntity);

        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(DEF_ID1.toString()));
        assertTrue(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID1.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID2.toString()));
        assertFalse(hearingEntity.getProperties().get("listedCases").toString().contains(OFF_ID3.toString()));
    }

    private List<ListedCase> createListedCaseWithADefendantAndThreeOffencesToAdd(final UUID caseId, final UUID defendantId,
                                                                                 final UUID offId1, final int listingNumber1,
                                                                                 final UUID offId2, final int listingNumber2,
                                                                                 final UUID offId3, final int listingNumber3) {
        final List<ListedCase> listedCasesToAdd = new ArrayList<>();
        listedCasesToAdd.add(ListedCase.listedCase().withId(caseId)
                .withDefendants(Arrays.asList(Defendant.defendant().withId(defendantId)
                        .withOffences(Arrays.asList(
                                Offence.offence().withId(offId1).withListingNumber(listingNumber1).build(),
                                Offence.offence().withId(offId2).withListingNumber(listingNumber2).build(),
                                Offence.offence().withId(offId3).withListingNumber(listingNumber3).build()
                        ))
                        .build()))
                .build());

        return listedCasesToAdd;
    }

    private List<ListedCase> createListedCaseWithADefendantAndFourOffencesToAdd(final UUID caseId, final UUID defendantId,
                                                                                final UUID offId1, final int listingNumber1,
                                                                                final UUID offId2, final int listingNumber2,
                                                                                final UUID offId3, final int listingNumber3,
                                                                                final UUID offId4, final int listingNumber4) {
        final List<ListedCase> listedCasesToAdd = new ArrayList<>();
        listedCasesToAdd.add(ListedCase.listedCase().withId(caseId)
                .withDefendants(Arrays.asList(Defendant.defendant().withId(defendantId)
                        .withOffences(Arrays.asList(
                                Offence.offence().withId(offId1).withListingNumber(listingNumber1).build(),
                                Offence.offence().withId(offId2).withListingNumber(listingNumber2).build(),
                                Offence.offence().withId(offId3).withListingNumber(listingNumber3).build(),
                                Offence.offence().withId(offId4).withListingNumber(listingNumber4).withShadowListed(true).build()
                        ))
                        .build()))
                .build());

        return listedCasesToAdd;
    }

    private List<ListedCase> createListedCasesToAdd(final UUID caseId2, final UUID caseId3, final UUID defId2, final UUID defId3, final UUID defId4, final UUID offId4, final UUID offId5, final UUID offId6) {
        final List<ListedCase> listedCasesToAdd = new ArrayList<>();
        listedCasesToAdd.add(ListedCase.listedCase().withId(caseId3)
                .withDefendants(Arrays.asList(Defendant.defendant().withId(defId3)
                        .withOffences(Arrays.asList(Offence.offence().withId(offId4).build()))
                        .build()))
                .build());
        listedCasesToAdd.add(ListedCase.listedCase().withId(caseId2)
                .withDefendants(Arrays.asList(Defendant.defendant().withId(defId2)
                                .withOffences(Arrays.asList(Offence.offence().withId(offId5).build()))
                                .build(),
                        Defendant.defendant().withId(defId4)
                                .withOffences(Arrays.asList(Offence.offence().withId(offId6).build()))
                                .build()))
                .build());
        return listedCasesToAdd;
    }

    // ---------------------------------------------------------------------------------
    // LPT-2405: the existing hearing's row already exists, so the inherited tier / list type
    // are patched into properties here rather than arriving on a hearing-listed event.
    // ---------------------------------------------------------------------------------

    @Test
    public void shouldPatchInheritedPtphDetailIntoHearingProperties() {
        final UUID hearingId = randomUUID();
        final Envelope<CasesAddedToHearing> envelope = (Envelope<CasesAddedToHearing>) mock(Envelope.class);

        final CasesAddedToHearing casesAddedToHearing = CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(List.of())
                .withTier("TIER_3")
                .withListType("TYPE_1_FIXED")
                .withKeyReason("Vulnerable witness")
                .build();

        given(envelope.payload()).willReturn(casesAddedToHearing);
        given(hearingRepository.findBy(hearingId)).willReturn(hearing);
        given(hearing.getProperties()).willReturn(properties);

        extendHearingForHearingListener.handleCasesAddedToHearingEvent(envelope);

        verify(properties).put("tier", "TIER_3");
        verify(properties).put("listType", "TYPE_1_FIXED");
        verify(properties).put("keyReason", "Vulnerable witness");
        verify(hearingRepository).save(any(uk.gov.moj.cpp.listing.persistence.entity.Hearing.class));
    }

    /**
     * Nothing inherited — the row must not be touched at all, so an unrelated cases-added
     * event cannot clear values that are already there.
     */
    @Test
    public void shouldNotTouchPropertiesWhenNothingIsInherited() {
        final UUID hearingId = randomUUID();
        final Envelope<CasesAddedToHearing> envelope = (Envelope<CasesAddedToHearing>) mock(Envelope.class);

        final CasesAddedToHearing casesAddedToHearing = CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(List.of())
                .build();

        given(envelope.payload()).willReturn(casesAddedToHearing);

        extendHearingForHearingListener.handleCasesAddedToHearingEvent(envelope);

        verify(properties, never()).put(eq("tier"), anyString());
        verify(properties, never()).put(eq("listType"), anyString());
        verify(properties, never()).remove(anyString());
    }

    /**
     * A null value clears the field rather than leaving a stale one behind: the three values
     * are replaced as a set, exactly as on the create path.
     */
    @Test
    public void shouldClearAKeyReasonThatNoLongerApplies() {
        final UUID hearingId = randomUUID();
        final Envelope<CasesAddedToHearing> envelope = (Envelope<CasesAddedToHearing>) mock(Envelope.class);

        final CasesAddedToHearing casesAddedToHearing = CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(List.of())
                .withTier("TIER_5")
                .withListType("TYPE_2_FLEXIBLE")
                .build();

        given(envelope.payload()).willReturn(casesAddedToHearing);
        given(hearingRepository.findBy(hearingId)).willReturn(hearing);
        given(hearing.getProperties()).willReturn(properties);

        extendHearingForHearingListener.handleCasesAddedToHearingEvent(envelope);

        verify(properties).put("tier", "TIER_5");
        verify(properties).put("listType", "TYPE_2_FLEXIBLE");
        verify(properties).remove("keyReason");
    }

    /**
     * The hearing id came from a result prompt, so the row may genuinely be absent. That must
     * warn rather than blow up the listener, which would otherwise DLQ the event.
     */
    @Test
    public void shouldWarnRatherThanFailWhenTheHearingIsMissingFromTheViewStore() {
        final UUID hearingId = randomUUID();
        final Envelope<CasesAddedToHearing> envelope = (Envelope<CasesAddedToHearing>) mock(Envelope.class);

        given(envelope.payload()).willReturn(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(hearingId)
                .withUnAllocatedListedCases(List.of())
                .withTier("TIER_3")
                .withListType("TYPE_1_FIXED")
                .build());
        given(hearingRepository.findBy(hearingId)).willReturn(null);

        extendHearingForHearingListener.handleCasesAddedToHearingEvent(envelope);

        verify(hearingRepository, never()).save(any(uk.gov.moj.cpp.listing.persistence.entity.Hearing.class));
    }

    /**
     * Real-life trigger: offences 1 and 3 are adjourned to a new hearing, then offence 2 is
     * adjourned into that same (now existing) hearing. The court list prints offences in stored
     * order, so offence 2 must not land after offence 3.
     */
    @Test
    public void shouldPlaceAnOffenceAddedForAnExistingDefendantInOrderIndexOrder() throws IOException {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offence1 = randomUUID();
        final UUID offence2 = randomUUID();
        final UUID offence3 = randomUUID();

        givenStoredListedCase(listedCaseWithOffences(caseId, defendantId, offenceWithOrderIndex(offence1, 1), offenceWithOrderIndex(offence3, 3)));

        handleCasesAddedToHearing(listedCaseWithOffences(caseId, defendantId, offenceWithOrderIndex(offence2, 2)));

        assertThat(savedOffenceIdsOfFirstDefendant(), Matchers.contains(offence1.toString(), offence2.toString(), offence3.toString()));
    }

    /**
     * An offence already on the hearing that arrives again (e.g. re-adjourned into the same
     * hearing) must keep its position rather than moving to the end.
     */
    @Test
    public void shouldKeepAnExistingOffenceInPlaceWhenItIsAddedToTheHearingAgain() throws IOException {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offence1 = randomUUID();
        final UUID offence2 = randomUUID();
        final UUID offence3 = randomUUID();

        givenStoredListedCase(listedCaseWithOffences(caseId, defendantId,
                offenceWithOrderIndex(offence1, 1), offenceWithOrderIndex(offence2, 2), offenceWithOrderIndex(offence3, 3)));

        handleCasesAddedToHearing(listedCaseWithOffences(caseId, defendantId, offenceWithOrderIndex(offence1, 1)));

        assertThat(savedOffenceIdsOfFirstDefendant(), Matchers.contains(offence1.toString(), offence2.toString(), offence3.toString()));
    }

    /**
     * Production incident: every offence already on the hearing was resulted into it again (next
     * hearing = existing hearing) from another hearing. Progression sent them in its own drifted
     * order and, via CourtToEventConverter, without orderIndex/count. The stored order changed to
     * match the incoming array, so the court list stopped matching the UI.
     */
    @Test
    public void shouldKeepTheStoredOrderWhenAllOffencesAreResultedIntoTheExistingHearingAgainInADifferentOrder() throws IOException {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceIndex1 = randomUUID();
        final UUID offenceIndex4 = randomUUID();
        final UUID offenceIndex7 = randomUUID();

        givenStoredListedCase(listedCaseWithOffences(caseId, defendantId,
                offenceWithOrderIndex(offenceIndex1, 1), offenceWithOrderIndex(offenceIndex4, 4), offenceWithOrderIndex(offenceIndex7, 7)));

        handleCasesAddedToHearing(listedCaseWithOffences(caseId, defendantId,
                offenceWithoutOrdering(offenceIndex4), offenceWithoutOrdering(offenceIndex7), offenceWithoutOrdering(offenceIndex1)));

        assertThat(savedOffenceIdsOfFirstDefendant(), Matchers.contains(offenceIndex1.toString(), offenceIndex4.toString(), offenceIndex7.toString()));
    }

    /**
     * Same incident: the incoming offences carry no orderIndex, and the stored offences were
     * replaced by them, so the hearing lost the one field the court list could sort by.
     */
    @Test
    public void shouldKeepTheStoredOrderIndexWhenAnIncomingOffenceHasNone() throws IOException {
        final UUID caseId = randomUUID();
        final UUID defendantId = randomUUID();
        final UUID offenceId = randomUUID();

        givenStoredListedCase(listedCaseWithOffences(caseId, defendantId, offenceWithOrderIndex(offenceId, 4)));

        handleCasesAddedToHearing(listedCaseWithOffences(caseId, defendantId, offenceWithoutOrdering(offenceId)));

        final ArgumentCaptor<ArrayNode> savedListedCases = ArgumentCaptor.forClass(ArrayNode.class);
        verify(properties).replace(eq(LISTED_CASES_FIELD), savedListedCases.capture());
        final JsonNode savedOffence = savedListedCases.getValue().get(0).get("defendants").get(0).get("offences").get(0);
        assertThat(savedOffence.path("orderIndex").asInt(-1), Matchers.is(4));
    }

    private static Offence offenceWithoutOrdering(final UUID offenceId) {
        return Offence.offence()
                .withId(offenceId)
                .build();
    }

    private void givenStoredListedCase(final ListedCase storedListedCase) throws IOException {
        final JsonNode storedListedCases = new ObjectMapper().readTree(mapper.writeValueAsString(List.of(storedListedCase)));
        given(hearingRepository.findBy(any(UUID.class))).willReturn(hearing);
        given(hearing.getProperties()).willReturn(properties);
        given(properties.get(LISTED_CASES_FIELD)).willReturn(storedListedCases);
    }

    private void handleCasesAddedToHearing(final ListedCase incomingListedCase) {
        final Envelope<CasesAddedToHearing> envelope = (Envelope<CasesAddedToHearing>) mock(Envelope.class);
        given(envelope.payload()).willReturn(CasesAddedToHearing.casesAddedToHearing()
                .withHearingId(randomUUID())
                .withUnAllocatedListedCases(new ArrayList<>(List.of(incomingListedCase)))
                .build());

        extendHearingForHearingListener.handleCasesAddedToHearingEvent(envelope);
    }

    private List<String> savedOffenceIdsOfFirstDefendant() {
        final ArgumentCaptor<ArrayNode> savedListedCases = ArgumentCaptor.forClass(ArrayNode.class);
        verify(properties).replace(eq(LISTED_CASES_FIELD), savedListedCases.capture());
        final List<String> offenceIds = new ArrayList<>();
        savedListedCases.getValue().get(0).get("defendants").get(0).get("offences")
                .forEach(offence -> offenceIds.add(offence.get("id").asText()));
        return offenceIds;
    }

    private static ListedCase listedCaseWithOffences(final UUID caseId, final UUID defendantId, final Offence... offences) {
        return ListedCase.listedCase()
                .withId(caseId)
                .withDefendants(new ArrayList<>(List.of(Defendant.defendant()
                        .withId(defendantId)
                        .withOffences(new ArrayList<>(Arrays.asList(offences)))
                        .build())))
                .build();
    }

    private static Offence offenceWithOrderIndex(final UUID offenceId, final int orderIndex) {
        return Offence.offence()
                .withId(offenceId)
                .withOrderIndex(orderIndex)
                .withCount(0)
                .build();
    }
}
