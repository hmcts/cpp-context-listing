package uk.gov.moj.cpp.listing.command.api.service;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import uk.gov.justice.core.courts.JurisdictionType;
import uk.gov.justice.listing.commands.HearingDay;
import uk.gov.justice.listing.commands.UpdateHearingForListing;
import uk.gov.justice.listing.courts.SelectedCourtCentre;
import uk.gov.justice.services.common.converter.JsonObjectToObjectConverter;
import uk.gov.justice.services.common.converter.ObjectToJsonObjectConverter;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.JsonObjects;
import uk.gov.moj.cpp.listing.command.api.courtcentre.CourtCentreFactory;
import uk.gov.moj.cpp.listing.command.api.util.SlotsToJsonStringConverter;
import uk.gov.moj.cpp.listing.common.crownfallback.CrownFallbackResult;
import uk.gov.moj.cpp.listing.common.crownfallback.CrownFallbackSource;
import uk.gov.moj.cpp.listing.common.service.CourtSchedulerServiceAdapter;
import uk.gov.moj.cpp.listing.common.service.HearingSlotsService;
import uk.gov.moj.cpp.listing.domain.CourtSchedule;
import uk.gov.moj.cpp.listing.domain.ListUpdateHearing;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import javax.json.JsonObject;
import javax.ws.rs.core.Response;

import org.apache.http.HttpStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CrownUpdateOntoDraftSessionTest {

    private static final LocalDate HEARING_DATE = LocalDate.of(2026, 12, 2);

    @InjectMocks
    private CourtScheduleEnrichmentService service;
    @Mock
    private HearingSlotsService hearingSlotsService;
    @Mock
    private ObjectToJsonObjectConverter objectToJsonObjectConverter;
    @Mock
    private JsonObjectToObjectConverter jsonObjectConverter;
    @Mock
    private SlotsToJsonStringConverter slotsToJsonStringConverter;
    @Mock
    private CourtSchedulerServiceAdapter courtSchedulerServiceAdapter;
    @Mock
    private CourtCentreFactory courtCentreFactory;
    @Mock
    private HearingLookupService hearingLookupService;

    private final UUID hearingId = UUID.randomUUID();
    private final UUID courtCentreId = UUID.randomUUID();
    private final UUID selectedCourtCentreId = UUID.randomUUID();
    private final UUID courtRoomId = UUID.randomUUID();
    private final UUID courtScheduleId = UUID.randomUUID();

    @Test
    void shouldRemoveTheHearingLevelCourtRoomWhenTheNamedSessionIsDraft() {
        givenSessionFetched(true);
        givenListedInSession();

        final UpdateHearingForListing result = service.enrichCrownCourtScheduleFirst(updateNamingTheRoom(courtScheduleId));

        assertThat(result.getHearingDays().get(0).getIsDraft(), is(true));
        assertThat(result.getHearingDays().get(0).getCourtScheduleId(), is(courtScheduleId));
        assertThat(result.getCourtRoomId(), is(nullValue()));
        assertThat(result.getSelectedCourtCentre(), is(nullValue()));
        assertThat(result.getCourtCentreId(), is(selectedCourtCentreId));
    }

    @Test
    void shouldRemoveTheHearingLevelCourtRoomWhenTheSearchBooksADraftSession() {
        givenSearchAndBookReturns(true);

        final UpdateHearingForListing result = service.enrichCrownCourtScheduleFirst(
                updateNamingTheRoom(null), CrownFallbackSource.UPDATE_HEARING_FOR_LISTING);

        assertThat(result.getHearingDays().get(0).getIsDraft(), is(true));
        assertThat(result.getHearingDays().get(0).getCourtScheduleId(), is(courtScheduleId));
        assertThat(result.getCourtRoomId(), is(nullValue()));
        assertThat(result.getSelectedCourtCentre(), is(nullValue()));
        assertThat(result.getCourtCentreId(), is(selectedCourtCentreId));
    }

    @Test
    void shouldKeepTheHearingLevelCourtRoomWhenTheNamedSessionIsFinal() {
        givenSessionFetched(false);
        givenListedInSession();

        final UpdateHearingForListing result = service.enrichCrownCourtScheduleFirst(updateNamingTheRoom(courtScheduleId));

        assertThat(result.getHearingDays().get(0).getIsDraft(), is(false));
        assertThat(result.getCourtRoomId(), is(courtRoomId));
        assertThat(result.getSelectedCourtCentre().getCourtRoomId(), is(courtRoomId));
    }

    @Test
    void shouldKeepTheHearingLevelCourtRoomWhenTheSearchBooksAFinalSession() {
        givenSearchAndBookReturns(false);

        final UpdateHearingForListing result = service.enrichCrownCourtScheduleFirst(
                updateNamingTheRoom(null), CrownFallbackSource.UPDATE_HEARING_FOR_LISTING);

        assertThat(result.getHearingDays().get(0).getIsDraft(), is(false));
        assertThat(result.getCourtRoomId(), is(courtRoomId));
        assertThat(result.getSelectedCourtCentre().getCourtRoomId(), is(courtRoomId));
    }

    @Test
    void shouldKeepTheHearingLevelCourtRoomWhenTheSessionCannotBeLookedUp() {
        final Response failed = mock(Response.class);
        when(failed.getStatus()).thenReturn(HttpStatus.SC_INTERNAL_SERVER_ERROR);
        when(hearingSlotsService.getCourtSchedulesById(anyMap())).thenReturn(failed);

        final UpdateHearingForListing result = service.enrichWithCourtSchedules(updateNamingTheRoom(courtScheduleId), mock(JsonEnvelope.class));

        assertThat(result.getHearingDays().get(0).getIsDraft(), is(true));
        assertThat(result.getCourtRoomId(), is(courtRoomId));
        assertThat(result.getSelectedCourtCentre().getCourtRoomId(), is(courtRoomId));
    }

    private UpdateHearingForListing updateNamingTheRoom(final UUID sessionId) {
        return UpdateHearingForListing.updateHearingForListing()
                .withHearingId(hearingId)
                .withJurisdictionType(JurisdictionType.CROWN)
                .withStartDate(HEARING_DATE)
                .withEndDate(HEARING_DATE)
                .withCourtCentreId(courtCentreId)
                .withCourtRoomId(courtRoomId)
                .withSelectedCourtCentre(SelectedCourtCentre.selectedCourtCentre()
                        .withId(selectedCourtCentreId)
                        .withCourtRoomId(courtRoomId)
                        .build())
                .withHearingDays(List.of(HearingDay.hearingDay()
                        .withCourtScheduleId(sessionId)
                        .withCourtCentreId(courtCentreId)
                        .withCourtRoomId(courtRoomId)
                        .withHearingDate(HEARING_DATE)
                        .withDurationMinutes(20)
                        .build()))
                .build();
    }

    private void givenSessionFetched(final boolean draft) {
        final CourtSchedule session = new CourtSchedule();
        session.setCourtScheduleId(courtScheduleId.toString());
        session.setCourtRoomId(courtRoomId.toString());
        session.setCourtHouseId(courtCentreId.toString());
        session.setSessionDate(HEARING_DATE);
        session.setDraft(draft);
        session.setHearingStartTime(HEARING_DATE + "T10:30:00Z");

        final JsonObject fetched = JsonObjects.createObjectBuilder()
                .add("courtSchedules", JsonObjects.createArrayBuilder()
                        .add(JsonObjects.createObjectBuilder()
                                .add("courtScheduleId", courtScheduleId.toString())
                                .add("isDraft", draft)))
                .build();
        final Response response = mock(Response.class);
        when(response.getStatus()).thenReturn(HttpStatus.SC_OK);
        when(hearingSlotsService.getCourtSchedulesById(anyMap())).thenReturn(response);
        when(objectToJsonObjectConverter.convert(response.getEntity())).thenReturn(fetched);
        when(jsonObjectConverter.convert(any(JsonObject.class), eq(CourtSchedule.class))).thenReturn(session);
    }

    private void givenListedInSession() {
        final JsonObject listed = JsonObjects.createObjectBuilder()
                .add("hearings", JsonObjects.createArrayBuilder()
                        .add(JsonObjects.createObjectBuilder()
                                .add("courtScheduleId", courtScheduleId.toString())
                                .add("hearingStartTime", HEARING_DATE + "T10:30:00Z")
                                .add("duration", 20)))
                .build();
        final Response response = mock(Response.class);
        when(response.getStatus()).thenReturn(HttpStatus.SC_OK);
        when(response.getEntity()).thenReturn(listed);
        when(hearingSlotsService.listHearingInCourtSessions(any(JsonObject.class))).thenReturn(response);
        when(objectToJsonObjectConverter.convert(listed)).thenReturn(listed);
        when(jsonObjectConverter.convert(any(JsonObject.class), eq(ListUpdateHearing.class))).thenAnswer(invocation -> {
            final JsonObject json = invocation.getArgument(0);
            final ListUpdateHearing hearing = new ListUpdateHearing();
            hearing.setCourtScheduleId(json.getString("courtScheduleId"));
            hearing.setHearingStartTime(json.getString("hearingStartTime"));
            hearing.setDuration(json.getInt("duration"));
            return hearing;
        });
        when(slotsToJsonStringConverter.convertHearingDaysToCourtScheduleIdsJson(anyList()))
                .thenReturn(JsonObjects.createArrayBuilder().add(courtScheduleId.toString()).build());
    }

    private void givenSearchAndBookReturns(final boolean draft) {
        when(courtSchedulerServiceAdapter.crownFallbackSearchAndBook(any(), any(), any(), anyInt(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new CrownFallbackResult(hearingId, courtScheduleId, courtRoomId, HEARING_DATE,
                        HEARING_DATE.atTime(10, 30).atZone(ZoneOffset.UTC), HEARING_DATE.atTime(16, 30).atZone(ZoneOffset.UTC),
                        20, draft, "STC", "MOVE", false));
    }
}
