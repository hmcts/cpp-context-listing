package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import java.util.HashMap;
import java.util.Map;
import uk.gov.justice.services.core.annotation.MediaTypesMapper;
import uk.gov.justice.services.core.mapping.ActionNameToMediaTypesMapper;
import uk.gov.justice.services.core.mapping.MediaType;
import uk.gov.justice.services.core.mapping.MediaTypes;

@MediaTypesMapper
public class ListingCommandApiActionNameToMediaTypesMapper implements ActionNameToMediaTypesMapper {
  private final Map<String, MediaTypes> mappings = new HashMap<>();

  public ListingCommandApiActionNameToMediaTypesMapper() {
    mappings.put("listing.command.list-court-hearing", new MediaTypes(new MediaType("application/vnd.listing.command.list-court-hearing+json"), null));
    mappings.put("listing.command.list-unscheduled-court-hearing", new MediaTypes(new MediaType("application/vnd.listing.command.list-unscheduled-court-hearing+json"), null));
    mappings.put("listing.command.change-judiciary-for-hearings", new MediaTypes(new MediaType("application/vnd.listing.command.change-judiciary-for-hearings+json"), null));
    mappings.put("listing.command.restrict-court-list", new MediaTypes(new MediaType("application/vnd.listing.command.restrict-court-list+json"), null));
    mappings.put("listing.delete-previous-hearings-and-create-next-hearing", new MediaTypes(new MediaType("application/vnd.listing.delete-previous-hearings-and-create-next-hearing+json"), null));
    mappings.put("listing.command.update-hearings-for-listing", new MediaTypes(new MediaType("application/vnd.listing.command.update-hearings-for-listing+json"), null));
    mappings.put("listing.command.update-hearing-for-listing", new MediaTypes(new MediaType("application/vnd.listing.command.update-hearing-for-listing+json"), null));
    mappings.put("listing.command.split-hearing", new MediaTypes(new MediaType("application/vnd.listing.command.split-hearing+json"), null));
    mappings.put("listing.command.update-defendants-for-hearing", new MediaTypes(new MediaType("application/vnd.listing.command.update-defendants-for-hearing+json"), null));
    mappings.put("listing.command.delete-offences-for-hearing", new MediaTypes(new MediaType("application/vnd.listing.command.delete-offences-for-hearing+json"), null));
    mappings.put("listing.command.update-offences-for-hearing", new MediaTypes(new MediaType("application/vnd.listing.command.update-offences-for-hearing+json"), null));
    mappings.put("listing.command.add-offences-for-hearing", new MediaTypes(new MediaType("application/vnd.listing.command.add-offences-for-hearing+json"), null));
    mappings.put("listing.command.extend-hearing-for-hearing", new MediaTypes(new MediaType("application/vnd.listing.command.extend-hearing-for-hearing+json"), null));
    mappings.put("listing.command.vacate-trial", new MediaTypes(new MediaType("application/vnd.listing.command.vacate-trial+json"), null));
    mappings.put("listing.command.move-hearing-to-past-date", new MediaTypes(new MediaType("application/vnd.listing.command.move-hearing-to-past-date+json"), null));
    mappings.put("listing.command.change-court-room-for-multiday-hearing", new MediaTypes(new MediaType("application/vnd.listing.command.change-court-room-for-multiday-hearing+json"), null));
    mappings.put("listing.mark-unallocated-hearing-as-duplicate", new MediaTypes(new MediaType("application/vnd.listing.duplicate-unallocated-hearing+json"), null));
    mappings.put("listing.list-next-hearings-v2", new MediaTypes(new MediaType("application/vnd.listing.next-hearings-v2+json"), null));
    mappings.put("listing.list-unscheduled-next-hearings", new MediaTypes(new MediaType("application/vnd.listing.list-unscheduled-next-hearings+json"), null));
    mappings.put("listing.update-related-hearing", new MediaTypes(new MediaType("application/vnd.listing.related-hearing+json"), null));
    mappings.put("listing.delete-next-hearings", new MediaTypes(new MediaType("application/vnd.listing.delete-next-hearings+json"), null));
    mappings.put("listing.update-hearing-add-case-bdf", new MediaTypes(new MediaType("application/vnd.listing.update-hearing-add-case-bdf+json"), null));
    mappings.put("listing.command.sequence-hearings", new MediaTypes(new MediaType("application/vnd.listing.command.sequence-hearings+json"), null));
    mappings.put("listing.command.publish-court-list", new MediaTypes(new MediaType("application/vnd.listing.command.publish-court-list+json"), null));
    mappings.put("listing.command.publish-court-lists-for-crown-courts", new MediaTypes(new MediaType("application/vnd.listing.command.publish-court-lists-for-crown-courts+json"), null));
    mappings.put("listing.command.court-list-request-export", new MediaTypes(new MediaType("application/vnd.listing.command.court-list-request-export+json"), null));
    mappings.put("listing.command.create-listing-note", new MediaTypes(new MediaType("application/vnd.listing.command.create-listing-note+json"), null));
    mappings.put("listing.command.edit-listing-note", new MediaTypes(new MediaType("application/vnd.listing.command.edit-listing-note+json"), null));
    mappings.put("listing.command.delete-listing-note", new MediaTypes(new MediaType("application/vnd.listing.command.delete-listing-note+json"), null));
    mappings.put("listing.update-hearing-day-court-schedule", new MediaTypes(new MediaType("application/vnd.listing.update-hearing-day-court-schedule+json"), null));
    mappings.put("listing.migrate-crown-hearings-to-courtschedules", new MediaTypes(new MediaType("application/vnd.listing.migrate-crown-hearings-to-courtschedules+json"), null));
    mappings.put("listing.command.delete-hearing", new MediaTypes(new MediaType("application/vnd.listing.delete-hearing+json"), null));
  }

  @Override
  public Map<String, MediaTypes> getActionNameToMediaTypesMap() {
    return mappings;
  }
}
