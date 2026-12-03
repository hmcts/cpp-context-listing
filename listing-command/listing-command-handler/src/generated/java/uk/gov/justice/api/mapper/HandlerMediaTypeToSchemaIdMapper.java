package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import java.util.HashMap;
import java.util.Map;
import uk.gov.justice.services.core.annotation.SchemaIdMapper;
import uk.gov.justice.services.core.mapping.MediaType;
import uk.gov.justice.services.core.mapping.MediaTypeToSchemaIdMapper;

@SchemaIdMapper
public class HandlerMediaTypeToSchemaIdMapper implements MediaTypeToSchemaIdMapper {
  private final Map<MediaType, String> mediaTypeToSchemaIdMap = new HashMap<>();

  public HandlerMediaTypeToSchemaIdMapper() {
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.list-court-hearing-enriched+json"), "http://justice.gov.uk/listing/courts/listing.command.list-court-hearing-enriched.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.list-unscheduled-court-hearing-enriched+json"), "http://justice.gov.uk/listing/courts/listing.command.list-unscheduled-court-hearing-enriched.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.list-unscheduled-next-hearings-enriched+json"), "http://justice.gov.uk/listing/courts/listing.command.list-unscheduled-next-hearings-enriched.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.list-unscheduled-next-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.list-unscheduled-next-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-hearing-for-listing-enriched+json"), "http://justice.gov.uk/listing/courts/update-hearing-for-listing-enriched.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-hearings-for-listing-enriched+json"), "http://justice.gov.uk/listing/courts/update-hearings-for-listing-enriched.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-case-defendant-details+json"), "http://justice.gov.uk/listing/courts/listing.command.update-case-defendant-details.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-case-defendant-offences+json"), "http://justice.gov.uk/listing/courts/listing.command.update-case-defendant-offences.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-defendants-for-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.update-defendants-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-offences-for-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.update-offences-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.delete-offences-for-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.delete-offences-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.add-hearing-to-case+json"), "http://justice.gov.uk/listing/courts/listing.command.add-hearing-to-case-command.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-hearing-to-case+json"), "http://justice.gov.uk/listing/courts/listing.command.update-hearing-to-case-command.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.add-offences-for-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.add-offences-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.change-judiciary-for-hearings+json"), "http://justice.gov.uk/listing/courts/listing.command.change-judiciary-for-hearings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.sequence-hearings+json"), "http://justice.gov.uk/listing/courts/sequence-hearings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-court-application-for-hearings+json"), "http://justice.gov.uk/listing/courts/listing.command.update-court-application-for-hearings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.add-court-application-for-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.add-court-application-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.add-defendants-to-court-proceedings+json"), "http://justice.gov.uk/listing/courts/listing.command.add-defendants-to-court-proceedings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.add-court-application-to-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.add-court-application-to-hearing-command.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-case-markers-to-hearing+json"), "http://justice.gov.uk/core/courts/listing.command.listing.command.update-case-markers-to-hearing-command.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-court-application+json"), "http://justice.gov.uk/listing/courts/listing.command.update-court-application-command.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-laa-reference-for-application+json"), "http://justice.gov.uk/listing/courts/listing.command.update-laa-reference-for-application.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.add-defendants-to-court-proceedings-for-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.add-defendants-to-court-proceedings-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.restrict-court-list+json"), "http://justice.gov.uk/listing/courts/listing.command.restrict-court-list.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.eject-case-or-application+json"), "http://justice.gov.uk/listing/courts/listing.command.case-or-application-ejected.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-case-markers+json"), "http://justice.gov.uk/core/courts/listing.command.update-case-markers-command.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.eject-case+json"), "http://justice.gov.uk/listing/courts/listing.command.eject-case.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.eject-application+json"), "http://justice.gov.uk/listing/courts/listing.command.eject-application.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-defendant-legalaid-status+json"), "http://justice.gov.uk/listing/courts/defendant-legalaid-status-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-defendant-legalaid-status-for-hearing+json"), "http://justice.gov.uk/listing/courts/defendant-legalaid-status-updated-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-case-resulted-defendant-proceedings-concluded+json"), "http://justice.gov.uk/core/courts/listing.command.update-case-resulted-defendant-proceedings-concluded.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-defendant-court-proceedings+json"), "http://justice.gov.uk/listing/events/listing.command.case-update-defendant-proceeding-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.record-court-list-export-successful+json"), "http://justice.gov.uk/listing/commands/listing.command.record-court-list-export-successful.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.record-court-list-export-failed+json"), "http://justice.gov.uk/listing/commands/listing.command.record-court-list-export-failed.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.publish-court-list+json"), "http://justice.gov.uk/listing/commands/listing.command.publish-court-list.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.record-court-list-produced+json"), "http://justice.gov.uk/listing/commands/listing.command.record-court-list-produced.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.publish-court-lists-for-crown-courts+json"), "http://justice.gov.uk/listing/courts/publish-court-lists-for-crown-courts.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.store-published-court-list+json"), "http://justice.gov.uk/listing/commands/listing.command.store-published-court-list.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.court-list-request-export+json"), "http://justice.gov.uk/listing/commands/listing.command.court-list-request-export.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.extend-hearing-for-hearing-enriched+json"), "http://justice.gov.uk/listing/courts/listing.command.extend-hearing-for-hearing-enriched.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.remove-partially-merged-offences-from-original-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.remove-partially-merged-offences-from-original-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.mark-hearing-as-deleted+json"), "http://justice.gov.uk/listing/courts/listing.command.mark-hearing-as-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.add-cases-to-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.add-cases-to-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-linked-cases+json"), "http://justice.gov.uk/listing/courts/update-linked-cases.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-linked-case-in-hearing+json"), "http://justice.gov.uk/listing/courts/update-linked-case-in-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.vacate-trial-enriched+json"), "http://justice.gov.uk/listing/courts/listing.command.vacate-trial-enriched.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.move-hearing-to-past-date-enriched+json"), "http://justice.gov.uk/listing/courts/listing.command.move-hearing-to-past-date-enriched.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.change-court-room-for-multiday-hearing-enriched+json"), "http://justice.gov.uk/listing/courts/listing.command.change-court-room-for-multiday-hearing-enriched.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.hearing-vacate-trial+json"), "http://justice.gov.uk/listing/courts/listing.command.hearing-vacate-trial.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.create-listing-note+json"), "http://justice.gov.uk/listing/commands/listing.command.create-listing-note.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.handler.delete-listing-note+json"), "http://justice.gov.uk/listing/commands/listing.command.handler.delete-listing-note.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.handler.edit-listing-note+json"), "http://justice.gov.uk/listing/commands/listing.command.handler.edit-listing-note.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.cancel-hearing-days+json"), "http://justice.gov.uk/listing/courts/listing.command.cancel-hearing-days.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.handler.modify-hearing-counsel+json"), "http://justice.gov.uk/listing/commands/listing.command.handler.modify-hearing-counsel-command.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-hearing-day-court-schedule+json"), "http://justice.gov.uk/listing/courts/listing.command.update-hearing-day-court-schedule.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.migrate-crown-hearings-to-courtschedules+json"), "http://justice.gov.uk/listing/courts/listing.command.migrate-crown-hearings-to-courtschedules.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.mark-hearing-as-duplicate+json"), "http://justice.gov.uk/listing/courts/listing.command.mark-hearing-as-duplicate.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.mark-hearing-as-duplicate-for-case+json"), "http://justice.gov.uk/listing/courts/listing.command.mark-hearing-as-duplicate-for-case.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-cps-prosecutor-with-associated-hearings+json"), "http://justice.gov.uk/listing/courts/Update-Case-Identifier-With-Hearings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.mark-unallocated-hearing-as-duplicate+json"), "http://justice.gov.uk/listing/courts/listing.command.mark-unallocated-hearing-as-duplicate.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.list-next-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.list-next-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.list-next-hearings-enriched-v2+json"), "http://justice.gov.uk/listing/courts/listing.command.list-next-hearings-enriched-v2.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.delete-seeded-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.delete-seeded-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-existing-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.update-existing-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.delete-next-hearings+json"), "http://justice.gov.uk/listing/courts/listing.command.delete-next-hearings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.change-next-hearing-day+json"), "http://justice.gov.uk/listing/courts/listing.command.change-next-hearing-day.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.remove-offences-from-existing-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.remove-offences-from-existing-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.remove-selected-offences-from-existing-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.remove-selected-offences-from-existing-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.delete-hearing+json"), "http://justice.gov.uk/listing/commands/listing.command.handler.delete-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.delete-court-application-hearing+json"), "http://justice.gov.uk/listing/commands/listing.command.delete-court-application-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.remove-case-from-group-cases+json"), "http://justice.gov.uk/listing/commands/listing.command.remove-case-from-group-cases.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.delete-previous-hearings-and-create-next-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.delete-previous-hearings-and-create-next-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.set-hearing-resulted-status+json"), "http://justice.gov.uk/listing/courts/listing.command.set-hearing-resulted-status.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-hearing-add-case-bdf+json"), "http://justice.gov.uk/listing/events/listing.command.update-hearing-add-case-bdf.json");
  }

  @Override
  public Map<MediaType, String> getMediaTypeToSchemaIdMap() {
    return mediaTypeToSchemaIdMap;
  }
}
