package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import java.util.HashMap;
import java.util.Map;
import uk.gov.justice.services.core.annotation.SchemaIdMapper;
import uk.gov.justice.services.core.mapping.MediaType;
import uk.gov.justice.services.core.mapping.MediaTypeToSchemaIdMapper;

@SchemaIdMapper
public class ListingCommandApiMediaTypeToSchemaIdMapper implements MediaTypeToSchemaIdMapper {
  private final Map<MediaType, String> mediaTypeToSchemaIdMap = new HashMap<>();

  public ListingCommandApiMediaTypeToSchemaIdMapper() {
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.list-court-hearing+json"), "http://justice.gov.uk/listing/courts/list-court-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.list-unscheduled-court-hearing+json"), "http://justice.gov.uk/listing/courts/list-unscheduled-court-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.change-judiciary-for-hearings+json"), "http://justice.gov.uk/listing/courts/listing.command.change-judiciary-for-hearings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.restrict-court-list+json"), "http://justice.gov.uk/listing/courts/listing.command.restrict-court-list.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.delete-previous-hearings-and-create-next-hearing+json"), "http://justice.gov.uk/listing/courts/listing.delete-previous-hearings-and-create-next-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-hearings-for-listing+json"), "http://justice.gov.uk/listing/courts/listing.command.update-hearings-for-listing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.update-hearing-for-listing+json"), "http://justice.gov.uk/listing/courts/listing.command.update-hearing-for-listing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.split-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.split-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.extend-hearing-for-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.extend-hearing-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.vacate-trial+json"), "http://justice.gov.uk/listing/courts/listing.command.vacate-trial.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.move-hearing-to-past-date+json"), "http://justice.gov.uk/listing/courts/listing.command.move-hearing-to-past-date.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.change-court-room-for-multiday-hearing+json"), "http://justice.gov.uk/listing/courts/listing.command.change-court-room-for-multiday-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.next-hearings-v2+json"), "http://justice.gov.uk/listing/courts/listing.list-next-hearings-v2.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.list-unscheduled-next-hearings+json"), "http://justice.gov.uk/listing/courts/listing.list-unscheduled-next-hearings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.related-hearing+json"), "http://justice.gov.uk/listing/courts/listing.update-related-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.delete-next-hearings+json"), "http://justice.gov.uk/listing/courts/listing.delete-next-hearings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.update-hearing-add-case-bdf+json"), "http://justice.gov.uk/listing/courts/listing.update-hearing-add-case-bdf.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.sequence-hearings+json"), "http://justice.gov.uk/listing/courts/sequence-hearings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.publish-court-list+json"), "http://justice.gov.uk/listing/commands/listing.command.publish-court-list.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.publish-court-lists-for-crown-courts+json"), "http://justice.gov.uk/listing/courts/publish-court-lists-for-crown-courts.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.court-list-request-export+json"), "http://justice.gov.uk/listing/commands/listing.command.court-list-request-export.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.create-listing-note+json"), "http://justice.gov.uk/listing/commands/listing.command.create-listing-note.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.edit-listing-note+json"), "http://justice.gov.uk/listing/commands/listing.command.edit-listing-note.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.command.delete-listing-note+json"), "http://justice.gov.uk/listing/commands/listing.command.delete-listing-note.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.update-hearing-day-court-schedule+json"), "http://justice.gov.uk/listing/courts/listing.update-hearing-day-court-schedule.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.migrate-crown-hearings-to-courtschedules+json"), "http://justice.gov.uk/listing/courts/listing.migrate-crown-hearings-to-courtschedules.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.delete-hearing+json"), "http://justice.gov.uk/listing/commands/listing.command.delete-hearing.json");
  }

  @Override
  public Map<MediaType, String> getMediaTypeToSchemaIdMap() {
    return mediaTypeToSchemaIdMap;
  }
}
