package uk.gov.moj.cpp.listing.api;

import static uk.gov.moj.cpp.listing.api.RestAdapter.required;
import static uk.gov.justice.services.adapter.rest.parameter.ParameterType.STRING;
import static uk.gov.justice.services.core.annotation.Component.COMMAND_API;

import uk.gov.justice.api.mapper.DefaultCommandApiCasesResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiCourtlistCourtCentreIdPublishCourtListTypeStartDateResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiDeleteHearingHearingIdResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiHearingsHearingIdResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiHearingsResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiHearingsSequenceResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiHearingsUpdateHearingsResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiListingNoteResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiListingNotesNoteIdResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiMigrateCrownHearingsToCourtschedulesResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiPublishCourtListCourtCentreIdResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiPublishCourtListsForCrownCourtsResourceActionMapper;
import uk.gov.justice.api.mapper.DefaultCommandApiUpdateHearingDayCourtScheduleResourceActionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.moj.cpp.listing.openapi.api.CommandCasesOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.CommandCourtlistOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.CommandDeleteHearingOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.CommandHearingsOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.CommandListingNoteOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.CommandListingNotesOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.CommandMigrateCrownHearingsToCourtschedulesOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.CommandPublishCourtListOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.CommandPublishCourtListsForCrownCourtsOpenApi;
import uk.gov.moj.cpp.listing.openapi.api.CommandUpdateHearingDayCourtScheduleOpenApi;

import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

/**
 * The command API's generated JAX-RS resources (listing-command-api RAML). On WildFly each (path,
 * {@code Content-Type}) pair was its own generated resource method; an OpenAPI operation is one method per
 * path consuming all of them, so each method here picks the legacy method name by the request's
 * {@code Content-Type} (tables below, from the generated {@code CommandApi*Resource} interfaces of a legacy
 * build of team/ras) and then does exactly what that generated method did: path parameters as required
 * strings, the request body (JSON-P, the exact bytes sent) as the initial payload, the generated action
 * mapper, {@code AcceptedStatusNoEntityResponseStrategy} (202, no body), dispatch to COMMAND_API.
 *
 * <p>The only legacy method without a body is {@code duplicate-unallocated-hearing}: a body sent with it is
 * ignored, as JAX-RS ignored it (but see breaking.md P6: the contract-locked spec requires one).
 */
// one transaction per request, as WildFly's container transaction around the resource method
@RestController
@RequestMapping
@Transactional
public class CommandApiController implements CommandCasesOpenApi, CommandCourtlistOpenApi, CommandDeleteHearingOpenApi,
        CommandHearingsOpenApi, CommandListingNoteOpenApi, CommandListingNotesOpenApi,
        CommandMigrateCrownHearingsToCourtschedulesOpenApi, CommandPublishCourtListOpenApi,
        CommandPublishCourtListsForCrownCourtsOpenApi, CommandUpdateHearingDayCourtScheduleOpenApi {

    /** Legacy generated methods that took no request entity. */
    private static final Set<String> NO_ENTITY = Set.of("postListingMarkUnallocatedHearingAsDuplicateHearingsByHearingId");

    /** CommandCasesOpenApi.postCommandCases: Content-Type → legacy generated method. */
    private static final Map<String, String> casesMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.command.list-court-hearing+json", "postListingCommandListCourtHearingCases"),
            Map.entry("application/vnd.listing.command.list-unscheduled-court-hearing+json", "postListingCommandListUnscheduledCourtHearingCases"));

    /** CommandCourtlistOpenApi.postCommandCourtlistCourtCentreIdPublishCourtListTypeStartDate: Content-Type → legacy generated method. */
    private static final Map<String, String> courtlistMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.command.court-list-request-export+json", "postListingCommandCourtListRequestExportCourtlistByCourtCentreIdByPublishCourtListTypeByStartDate"));

    /** CommandDeleteHearingOpenApi.postCommandDeleteHearingHearingId: Content-Type → legacy generated method. */
    private static final Map<String, String> deleteHearingMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.delete-hearing+json", "postListingCommandDeleteHearingDeleteHearingByHearingId"));

    /** CommandHearingsOpenApi.postCommandHearingsHearingId: Content-Type → legacy generated method. */
    private static final Map<String, String> hearingsHearingIdMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.command.add-offences-for-hearing+json", "postListingCommandAddOffencesForHearingHearingsByHearingId"),
            Map.entry("application/vnd.listing.command.change-court-room-for-multiday-hearing+json", "postListingCommandChangeCourtRoomForMultidayHearingHearingsByHearingId"),
            Map.entry("application/vnd.listing.command.delete-offences-for-hearing+json", "postListingCommandDeleteOffencesForHearingHearingsByHearingId"),
            Map.entry("application/vnd.listing.command.extend-hearing-for-hearing+json", "postListingCommandExtendHearingForHearingHearingsByHearingId"),
            Map.entry("application/vnd.listing.command.move-hearing-to-past-date+json", "postListingCommandMoveHearingToPastDateHearingsByHearingId"),
            Map.entry("application/vnd.listing.command.split-hearing+json", "postListingCommandSplitHearingHearingsByHearingId"),
            Map.entry("application/vnd.listing.command.update-defendants-for-hearing+json", "postListingCommandUpdateDefendantsForHearingHearingsByHearingId"),
            Map.entry("application/vnd.listing.command.update-hearing-for-listing+json", "postListingCommandUpdateHearingForListingHearingsByHearingId"),
            Map.entry("application/vnd.listing.command.update-offences-for-hearing+json", "postListingCommandUpdateOffencesForHearingHearingsByHearingId"),
            Map.entry("application/vnd.listing.command.vacate-trial+json", "postListingCommandVacateTrialHearingsByHearingId"),
            Map.entry("application/vnd.listing.delete-next-hearings+json", "postListingDeleteNextHearingsHearingsByHearingId"),
            Map.entry("application/vnd.listing.duplicate-unallocated-hearing+json", "postListingMarkUnallocatedHearingAsDuplicateHearingsByHearingId"),
            Map.entry("application/vnd.listing.list-unscheduled-next-hearings+json", "postListingListUnscheduledNextHearingsHearingsByHearingId"),
            Map.entry("application/vnd.listing.next-hearings-v2+json", "postListingListNextHearingsV2HearingsByHearingId"),
            Map.entry("application/vnd.listing.related-hearing+json", "postListingUpdateRelatedHearingHearingsByHearingId"),
            Map.entry("application/vnd.listing.update-hearing-add-case-bdf+json", "postListingUpdateHearingAddCaseBdfHearingsByHearingId"));

    /** CommandHearingsOpenApi.postCommandHearings: Content-Type → legacy generated method. */
    private static final Map<String, String> hearingsMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.command.change-judiciary-for-hearings+json", "postListingCommandChangeJudiciaryForHearingsHearings"),
            Map.entry("application/vnd.listing.command.restrict-court-list+json", "postListingCommandRestrictCourtListHearings"),
            Map.entry("application/vnd.listing.delete-previous-hearings-and-create-next-hearing+json", "postListingDeletePreviousHearingsAndCreateNextHearingHearings"));

    /** CommandHearingsOpenApi.postCommandHearingsSequence: Content-Type → legacy generated method. */
    private static final Map<String, String> hearingsSequenceMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.command.sequence-hearings+json", "postListingCommandSequenceHearingsHearingsSequence"));

    /** CommandHearingsOpenApi.postCommandHearingsUpdateHearings: Content-Type → legacy generated method. */
    private static final Map<String, String> hearingsUpdateHearingsMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.command.update-hearings-for-listing+json", "postListingCommandUpdateHearingsForListingHearingsUpdateHearings"));

    /** CommandListingNoteOpenApi.postCommandListingNote: Content-Type → legacy generated method. */
    private static final Map<String, String> listingNoteMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.command.create-listing-note+json", "postListingCommandCreateListingNoteListingNote"));

    /** CommandListingNotesOpenApi.postCommandListingNotesNoteId: Content-Type → legacy generated method. */
    private static final Map<String, String> listingNotesNoteIdMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.command.delete-listing-note+json", "postListingCommandDeleteListingNoteListingNotesByNoteId"),
            Map.entry("application/vnd.listing.command.edit-listing-note+json", "postListingCommandEditListingNoteListingNotesByNoteId"));

    /** CommandMigrateCrownHearingsToCourtschedulesOpenApi.postCommandMigrateCrownHearingsToCourtschedules: Content-Type → legacy generated method. */
    private static final Map<String, String> migrateMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.migrate-crown-hearings-to-courtschedules+json", "postListingMigrateCrownHearingsToCourtschedulesMigrateCrownHearingsToCourtschedules"));

    /** CommandPublishCourtListOpenApi.postCommandPublishCourtListCourtCentreId: Content-Type → legacy generated method. */
    private static final Map<String, String> publishCourtListMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.command.publish-court-list+json", "postListingCommandPublishCourtListPublishCourtListByCourtCentreId"));

    /** CommandPublishCourtListsForCrownCourtsOpenApi.postCommandPublishCourtListsForCrownCourts: Content-Type → legacy generated method. */
    private static final Map<String, String> publishCrownMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.command.publish-court-lists-for-crown-courts+json", "postListingCommandPublishCourtListsForCrownCourtsPublishCourtListsForCrownCourts"));

    /** CommandUpdateHearingDayCourtScheduleOpenApi.postCommandUpdateHearingDayCourtSchedule: Content-Type → legacy generated method. */
    private static final Map<String, String> hearingDayScheduleMethods = Map.ofEntries(
            Map.entry("application/vnd.listing.update-hearing-day-court-schedule+json", "postListingUpdateHearingDayCourtScheduleUpdateHearingDayCourtSchedule"));

    private final RestAdapter rest;
    private final ObjectProvider<DefaultCommandApiCasesResourceActionMapper> casesMapper;
    private final ObjectProvider<DefaultCommandApiCourtlistCourtCentreIdPublishCourtListTypeStartDateResourceActionMapper> courtlistMapper;
    private final ObjectProvider<DefaultCommandApiDeleteHearingHearingIdResourceActionMapper> deleteHearingMapper;
    private final ObjectProvider<DefaultCommandApiHearingsHearingIdResourceActionMapper> hearingsHearingIdMapper;
    private final ObjectProvider<DefaultCommandApiHearingsResourceActionMapper> hearingsMapper;
    private final ObjectProvider<DefaultCommandApiHearingsSequenceResourceActionMapper> hearingsSequenceMapper;
    private final ObjectProvider<DefaultCommandApiHearingsUpdateHearingsResourceActionMapper> hearingsUpdateHearingsMapper;
    private final ObjectProvider<DefaultCommandApiListingNoteResourceActionMapper> listingNoteMapper;
    private final ObjectProvider<DefaultCommandApiListingNotesNoteIdResourceActionMapper> listingNotesNoteIdMapper;
    private final ObjectProvider<DefaultCommandApiMigrateCrownHearingsToCourtschedulesResourceActionMapper> migrateMapper;
    private final ObjectProvider<DefaultCommandApiPublishCourtListCourtCentreIdResourceActionMapper> publishCourtListMapper;
    private final ObjectProvider<DefaultCommandApiPublishCourtListsForCrownCourtsResourceActionMapper> publishCrownMapper;
    private final ObjectProvider<DefaultCommandApiUpdateHearingDayCourtScheduleResourceActionMapper> hearingDayScheduleMapper;

    @SuppressWarnings("java:S107")
    public CommandApiController(final RestAdapter rest,
                                final ObjectProvider<DefaultCommandApiCasesResourceActionMapper> casesMapper,
                                final ObjectProvider<DefaultCommandApiCourtlistCourtCentreIdPublishCourtListTypeStartDateResourceActionMapper> courtlistMapper,
                                final ObjectProvider<DefaultCommandApiDeleteHearingHearingIdResourceActionMapper> deleteHearingMapper,
                                final ObjectProvider<DefaultCommandApiHearingsHearingIdResourceActionMapper> hearingsHearingIdMapper,
                                final ObjectProvider<DefaultCommandApiHearingsResourceActionMapper> hearingsMapper,
                                final ObjectProvider<DefaultCommandApiHearingsSequenceResourceActionMapper> hearingsSequenceMapper,
                                final ObjectProvider<DefaultCommandApiHearingsUpdateHearingsResourceActionMapper> hearingsUpdateHearingsMapper,
                                final ObjectProvider<DefaultCommandApiListingNoteResourceActionMapper> listingNoteMapper,
                                final ObjectProvider<DefaultCommandApiListingNotesNoteIdResourceActionMapper> listingNotesNoteIdMapper,
                                final ObjectProvider<DefaultCommandApiMigrateCrownHearingsToCourtschedulesResourceActionMapper> migrateMapper,
                                final ObjectProvider<DefaultCommandApiPublishCourtListCourtCentreIdResourceActionMapper> publishCourtListMapper,
                                final ObjectProvider<DefaultCommandApiPublishCourtListsForCrownCourtsResourceActionMapper> publishCrownMapper,
                                final ObjectProvider<DefaultCommandApiUpdateHearingDayCourtScheduleResourceActionMapper> hearingDayScheduleMapper) {
        this.rest = rest;
        this.casesMapper = casesMapper;
        this.courtlistMapper = courtlistMapper;
        this.deleteHearingMapper = deleteHearingMapper;
        this.hearingsHearingIdMapper = hearingsHearingIdMapper;
        this.hearingsMapper = hearingsMapper;
        this.hearingsSequenceMapper = hearingsSequenceMapper;
        this.hearingsUpdateHearingsMapper = hearingsUpdateHearingsMapper;
        this.listingNoteMapper = listingNoteMapper;
        this.listingNotesNoteIdMapper = listingNotesNoteIdMapper;
        this.migrateMapper = migrateMapper;
        this.publishCourtListMapper = publishCourtListMapper;
        this.publishCrownMapper = publishCrownMapper;
        this.hearingDayScheduleMapper = hearingDayScheduleMapper;
    }

    @Override
    public ResponseEntity<Void> postCommandCases(final Map<String, Object> body) {
        return command(casesMapper.getObject(), casesMethods);
    }

    @Override
    public ResponseEntity<Void> postCommandCourtlistCourtCentreIdPublishCourtListTypeStartDate(final String courtCentreId, final String publishCourtListType, final String startDate, final Map<String, Object> body) {
        return command(courtlistMapper.getObject(), courtlistMethods,
                required("courtCentreId", courtCentreId, STRING),
                required("publishCourtListType", publishCourtListType, STRING),
                required("startDate", startDate, STRING));
    }

    @Override
    public ResponseEntity<Void> postCommandDeleteHearingHearingId(final String hearingId, final Map<String, Object> body) {
        return command(deleteHearingMapper.getObject(), deleteHearingMethods,
                required("hearingId", hearingId, STRING));
    }

    @Override
    public ResponseEntity<Void> postCommandHearingsHearingId(final String hearingId, final Map<String, Object> body) {
        return command(hearingsHearingIdMapper.getObject(), hearingsHearingIdMethods,
                required("hearingId", hearingId, STRING));
    }

    @Override
    public ResponseEntity<Void> postCommandHearings(final Map<String, Object> body) {
        return command(hearingsMapper.getObject(), hearingsMethods);
    }

    @Override
    public ResponseEntity<Void> postCommandHearingsSequence(final Map<String, Object> body) {
        return command(hearingsSequenceMapper.getObject(), hearingsSequenceMethods);
    }

    @Override
    public ResponseEntity<Void> postCommandHearingsUpdateHearings(final Map<String, Object> body) {
        return command(hearingsUpdateHearingsMapper.getObject(), hearingsUpdateHearingsMethods);
    }

    @Override
    public ResponseEntity<Void> postCommandListingNote(final Map<String, Object> body) {
        return command(listingNoteMapper.getObject(), listingNoteMethods);
    }

    @Override
    public ResponseEntity<Void> postCommandListingNotesNoteId(final String noteId, final Map<String, Object> body) {
        return command(listingNotesNoteIdMapper.getObject(), listingNotesNoteIdMethods,
                required("noteId", noteId, STRING));
    }

    @Override
    public ResponseEntity<Void> postCommandMigrateCrownHearingsToCourtschedules(final Map<String, Object> body) {
        return command(migrateMapper.getObject(), migrateMethods);
    }

    @Override
    public ResponseEntity<Void> postCommandPublishCourtListCourtCentreId(final String courtCentreId, final Map<String, Object> body) {
        return command(publishCourtListMapper.getObject(), publishCourtListMethods,
                required("courtCentreId", courtCentreId, STRING));
    }

    @Override
    public ResponseEntity<Void> postCommandPublishCourtListsForCrownCourts(final Map<String, Object> body) {
        return command(publishCrownMapper.getObject(), publishCrownMethods);
    }

    @Override
    public ResponseEntity<Void> postCommandUpdateHearingDayCourtSchedule(final Map<String, Object> body) {
        return command(hearingDayScheduleMapper.getObject(), hearingDayScheduleMethods);
    }

    private ResponseEntity<Void> command(final ActionMapper actionMapper, final Map<String, String> methodsByContentType,
                                        final RestAdapter.Param... params) {
        final String methodName = methodsByContentType.get(rest.contentType());
        if (methodName == null) {
            // unreachable: Spring answers 415 for a Content-Type the operation does not consume
            return ResponseEntity.status(415).build();
        }
        return rest.command(COMMAND_API, actionMapper, methodName, NO_ENTITY.contains(methodName) ? null : rest.jsonBody(), params);
    }
}
