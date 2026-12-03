package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import java.util.HashMap;
import java.util.Map;
import uk.gov.justice.services.core.annotation.SchemaIdMapper;
import uk.gov.justice.services.core.mapping.MediaType;
import uk.gov.justice.services.core.mapping.MediaTypeToSchemaIdMapper;

@SchemaIdMapper
public class ListingEventProcessorMediaTypeToSchemaIdMapper implements MediaTypeToSchemaIdMapper {
  private final Map<MediaType, String> mediaTypeToSchemaIdMap = new HashMap<>();

  public ListingEventProcessorMediaTypeToSchemaIdMapper() {
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-listed+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-listed.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-allocated-for-listing+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-allocated-for-listing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-allocated-for-listing-v2+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-allocated-for-listing-v2.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.allocated-hearing-updated-for-listing+json"), "http://justice.gov.uk/listing/events/listing.events.allocated-hearing-updated-for-listing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.allocated-hearing-updated-for-listing-v2+json"), "http://justice.gov.uk/listing/events/listing.events.allocated-hearing-updated-for-listing-v2.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.trial-vacated+json"), "http://justice.gov.uk/listing/events/listing.events.trial-vacated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.defendants-to-be-updated+json"), "http://justice.gov.uk/listing/events/listing.events.defendants-to-be-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.defendants-to-be-added-for-court-proceedings+json"), "http://justice.gov.uk/listing/events/listing.events.defendants-to-be-added-for-court-proceedings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offences-to-be-updated+json"), "http://justice.gov.uk/listing/events/listing.events.offences-to-be-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offences-to-be-deleted+json"), "http://justice.gov.uk/listing/events/listing.events.offences-to-be-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offences-to-be-added+json"), "http://justice.gov.uk/listing/events/listing.events.offences-to-be-added.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.court-application-added-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.court-application-added-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.court-application-to-be-updated+json"), "http://justice.gov.uk/listing/events/listing.events.court-application-to-be-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.court-list-restricted+json"), "http://justice.gov.uk/listing/events/listing.events.court-list-restricted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.case-markers-to-be-updated+json"), "http://justice.gov.uk/listing/events/listing.events.case-markers-to-be-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.case-ejected-for-hearings+json"), "http://justice.gov.uk/listing/events/case-ejected-for-hearings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.application-ejected-for-hearings+json"), "http://justice.gov.uk/listing/events/application-ejected-for-hearings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.defendant-legalaid-status-updated+json"), "http://justice.gov.uk/listing/events/defendant-legalaid-status-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.case-resulted-defendant-proceedings-updated+json"), "http://justice.gov.uk/listing/events/case-resulted-defendant-proceedings-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.publish-court-list-produced+json"), "http://justice.gov.uk/listing/event/listing.event.publish-court-list-produced.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.publish-court-list-requested+json"), "http://justice.gov.uk/listing/event/listing.event.publish-court-list-requested.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.court-list-export-requested+json"), "http://justice.gov.uk/listing/event/listing.event.court-list-export-requested.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.allocated-hearing-extended-for-listing+json"), "http://justice.gov.uk/listing/events/listing.events.allocated-hearing-extended-for-listing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.allocated-hearing-extended-for-listing-v2+json"), "http://justice.gov.uk/listing/events/listing.events.allocated-hearing-extended-for-listing-v2.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.linked-cases-to-be-updated+json"), "http://justice.gov.uk/listing/events/listing.events.linked-cases-to-be-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-rescheduled+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-rescheduled.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.created-listing-note+json"), "http://justice.gov.uk/listing/events/listing.events.created-listing-note.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.listing-note-edited+json"), "http://justice.gov.uk/listing/events/listing.events.listing-note-edited.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.deleted-listing-note+json"), "http://justice.gov.uk/listing/events/listing.events.deleted-listing-note.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.available-slots-for-hearing-freed+json"), "http://justice.gov.uk/listing/events/listing.events.available-slots-for-hearing-freed.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-marked-as-duplicate+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-marked-as-duplicate");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.new-defendant-added-for-court-proceedings+json"), "http://justice.gov.uk/listing/events/listing.events.new-defendant-added-for-court-proceedings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.next-hearing-requested+json"), "http://justice.gov.uk/listing/events/listing.events.next-hearing-requested");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.unscheduled-next-hearing-requested+json"), "http://justice.gov.uk/listing/events/listing.events.unscheduled-next-hearing-requested");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.delete-next-hearing-requested+json"), "http://justice.gov.uk/listing/events/listing.events.delete-next-hearing-requested.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.allocated-hearing-deleted+json"), "http://justice.gov.uk/listing/events/listing.events.allocated-hearing-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.unallocated-hearing-deleted+json"), "http://justice.gov.uk/listing/events/listing.events.unallocated-hearing-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-deleted+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.update-existing-hearing-requested+json"), "http://justice.gov.uk/listing/events/listing.events.update-existing-hearing-requested.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offences-removed-from-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.offences-removed-from-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.next-hearing-day-changed+json"), "http://justice.gov.uk/listing/events/listing.events.next-hearing-day-changed.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-unallocated-for-listing+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-unallocated-for-listing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.remove-offences-from-existing-hearing-requested+json"), "http://justice.gov.uk/listing/events/listing.events.remove-offences-from-existing-hearing-requested.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offences-removed-from-existing-allocated-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.offences-removed-from-existing-allocated-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offences-removed-from-existing-unallocated-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.offences-removed-from-existing-unallocated-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.cases-added-to-hearing+json"), "http://justice.gov.uk/listing/events/listing.event.cases-added-to-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.listing-number-updated+json"), "http://justice.gov.uk/listing/event/listing.events.listing-number-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-marked-as-deleted+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-marked-as-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-marked-for-partial-update+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-marked-for-partial-update.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-days-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-days-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-days-sequenced+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-days-sequenced.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-partially-updated+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-partially-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-requested-for-listing+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-requested-for-listing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-changes-saved+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-changes-saved.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-added-to-case+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-added-to-case.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.next-hearing-replaced+json"), "http://justice.gov.uk/listing/events/listing.events.next-hearing-replaced.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.judiciary-changed-for-hearings-status+json"), "http://justice.gov.uk/listing/events/listing.events.judiciary-changed-for-hearings-status.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.create-next-hearing-requested+json"), "http://justice.gov.uk/listing/events/listing.events.create-next-hearing-requested.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearings-update-completed+json"), "http://justice.gov.uk/listing/events/listing.events.hearings-update-completed.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-unallocated-courtroom-removed+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-unallocated-courtroom-removed.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.defendant-offences-changed+json"), "http://justice.gov.uk/listing/courts/offences-for-defendant-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.case-defendant-changed+json"), "http://justice.gov.uk/listing/courts/defendant-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.court-application-changed+json"), "http://justice.gov.uk/progression/courts/court-application-changed.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.events.hearing-extended+json"), "http://justice.gov.uk/progression/courts/hearing-extended.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.defendants-added-to-court-proceedings+json"), "http://justice.gov.uk/listing/courts/progression.defendants-added-to-court-proceedings");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.events.case-or-application-ejected+json"), "http://justice.gov.uk/listing/courts/case-or-application-ejected");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.case-markers-updated+json"), "http://justice.gov.uk/core/courts/case-markers-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.hearing-resulted-case-updated+json"), "http://justice.gov.uk/core/courts/hearing-resulted-case-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.defendant-legalaid-status-updated+json"), "http://justice.gov.uk/progression/courts/defendant-legalaid-status-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.hearing.trial-vacated+json"), "http://justice.gov.uk/hearing/courts/trial-vacated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.case-linked+json"), "http://justice.gov.uk/progression/courts/case-linked.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.application-offences-updated+json"), "http://justice.gov.uk/progression/courts/public.progression.application-offences-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.application-laa-reference-updated-for-application+json"), "http://justice.gov.uk/progression/courts/public.progression.application-laa-reference-updated-for-application.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.hearing.hearing-days-cancelled+json"), "http://justice.gov.uk/hearing/courts/hearing-days-cancelled.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.hearing.defence-counsel-added+json"), "http://cpp.moj.gov.uk/hearing/json/schema/event/defence-counsel-added.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.hearing.defence-counsel-updated+json"), "http://cpp.moj.gov.uk/hearing/json/schema/event/defence-counsel-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.hearing.defence-counsel-removed+json"), "http://cpp.moj.gov.uk/hearing/json/schema/event/defence-counsel-removed.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.hearing.prosecution-counsel-added+json"), "http://cpp.moj.gov.uk/hearing/json/schema/event/prosecution-counsel-added.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.hearing.prosecution-counsel-updated+json"), "http://cpp.moj.gov.uk/hearing/json/schema/event/prosecution-counsel-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.hearing.prosecution-counsel-removed+json"), "http://cpp.moj.gov.uk/hearing/json/schema/event/prosecution-counsel-removed.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.events.hearing.marked-as-duplicate+json"), "http://justice.gov.uk/hearing/courts/hearing.events.marked-as-duplicate.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.events.cps-prosecutor-updated+json"), "http://cpp.moj.gov.uk/hearing/json/schema/event/cps-prosecutor-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.hearing.selected-offences-removed-from-existing-hearing+json"), "http://justice.gov.uk/hearing/courts/public.hearing.selected-offences-removed-from-existing-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.offences-removed-from-existing-allocated-hearing+json"), "http://justice.gov.uk/progression/courts/public.progression.offences-removed-from-existing-allocated-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.events.hearing.hearing-resulted+json"), "http://justice.gov.uk/hearing/courts/public.events.hearing.hearing-resulted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.case-removed-from-group-cases+json"), "http://moj.gov.uk/cpp/progression/events/public.progression.case-removed-from-group-cases.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.events.court-application-deleted+json"), "http://justice.gov.uk/progression/courts/public.progression.events.court-application-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.public.progression.related-hearing-updated-for-adhoc-hearing+json"), "http://justice.gov.uk/listing/courts/public.progression.related-hearing-updated-for-adhoc-hearing.json");
  }

  @Override
  public Map<MediaType, String> getMediaTypeToSchemaIdMap() {
    return mediaTypeToSchemaIdMap;
  }
}
