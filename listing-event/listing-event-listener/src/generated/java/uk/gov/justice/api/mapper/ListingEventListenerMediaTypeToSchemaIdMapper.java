package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import java.util.HashMap;
import java.util.Map;
import uk.gov.justice.services.core.annotation.SchemaIdMapper;
import uk.gov.justice.services.core.mapping.MediaType;
import uk.gov.justice.services.core.mapping.MediaTypeToSchemaIdMapper;

@SchemaIdMapper
public class ListingEventListenerMediaTypeToSchemaIdMapper implements MediaTypeToSchemaIdMapper {
  private final Map<MediaType, String> mediaTypeToSchemaIdMap = new HashMap<>();

  public ListingEventListenerMediaTypeToSchemaIdMapper() {
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-listed+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-listed.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.court-centre-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.court-centre-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.court-room-assigned-to-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.court-room-assigned-to-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.court-room-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.court-room-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.court-room-removed-from-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.court-room-removed-from-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-days-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-days-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.judiciary-assigned-to-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.judiciary-assigned-to-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.jurisdiction-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.jurisdiction-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.judiciary-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.judiciary-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.judiciary-removed-from-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.judiciary-removed-from-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.non-sitting-days-assigned-to-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.non-sitting-days-assigned-to-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.non-sitting-days-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.non-sitting-days-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.non-default-days-assigned-to-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.non-default-days-assigned-to-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.non-default-days-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.non-default-days-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.start-date-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.start-date-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.end-date-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.end-date-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.type-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.type-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-allocated-for-listing+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-allocated-for-listing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-allocated-for-listing-v2+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-allocated-for-listing-v2.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-unallocated-for-listing+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-unallocated-for-listing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-unallocated-for-listing-v2+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-unallocated-for-listing-v2.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.trial-vacated+json"), "http://justice.gov.uk/listing/events/listing.events.trial-vacated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-trial-vacated+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-trial-vacated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-language-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-language-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.new-defendant-details-updated+json"), "http://justice.gov.uk/listing/events/listing.events.new-defendant-details-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.new-case-marker-updated+json"), "http://justice.gov.uk/listing/events/listing.events.new-case-marker-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offence-added+json"), "http://justice.gov.uk/listing/events/listing.events.offence-added.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offence-updated+json"), "http://justice.gov.uk/listing/events/listing.events.offence-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offence-deleted+json"), "http://justice.gov.uk/listing/events/listing.events.offence-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-days-sequenced+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-days-sequenced.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.court-application-updated-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.court-application-updated-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.laa-reference-for-application-updated+json"), "http://justice.gov.uk/listing/events/listing.events.laa-reference-for-application-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.court-application-added-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.court-application-added-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.new-defendant-added-for-court-proceedings+json"), "http://justice.gov.uk/listing/events/listing.events.new-defendant-added-for-court-proceedings.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.court-list-restricted+json"), "http://justice.gov.uk/listing/events/listing.events.court-list-restricted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.case-ejected+json"), "http://justice.gov.uk/listing/events/case-ejected.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.application-ejected+json"), "http://justice.gov.uk/listing/events/application-ejected.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.defendant-legalaid-status-updated-for-hearing+json"), "http://justice.gov.uk/listing/events/defendant-legalaid-status-updated-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.case-update-defendant-proceedings-updated+json"), "http://justice.gov.uk/listing/events/case-update-defendant-proceedings-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.defendant-court-proceedings-updated+json"), "http://justice.gov.uk/listing/events/defendant-court-proceedings-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.defendant-court-proceedings-updated-v2+json"), "http://justice.gov.uk/listing/events/defendant-court-proceedings-updated-v2.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.adjourned-hearing-date-added+json"), "http://justice.gov.uk/listing/events/listing.events.adjourned-hearing-date-added.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.start-date-removed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.start-date-removed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.end-date-removed-from-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.end-date-removed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.week-commencing-date-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.week-commencing-date-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.week-commencing-date-removed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.week-commencing-date-removed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.publish-court-list-export-failed+json"), "http://justice.gov.uk/listing/event/listing.event.publish-court-list-export-failed.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.publish-court-list-produced+json"), "http://justice.gov.uk/listing/event/listing.event.publish-court-list-produced.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.publish-court-list-produced+json"), "http://justice.gov.uk/listing/event/listing.event.publish-court-list-produced.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.publish-court-list-export-successful+json"), "http://justice.gov.uk/listing/event/listing.event.publish-court-list-export-successful.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.publish-court-list-requested+json"), "http://justice.gov.uk/listing/event/listing.event.publish-court-list-requested.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.published-court-list-stored+json"), "http://justice.gov.uk/listing/event/listing.event.published-court-list-stored.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.adjourned-hearing-date-added+json"), "http://justice.gov.uk/listing/events/listing.events.adjourned-hearing-date-added.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.added-cases-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.event.added-cases-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.cases-added-to-hearing+json"), "http://justice.gov.uk/listing/events/listing.event.cases-added-to-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-deleted+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-partially-updated+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-partially-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.linked-cases-updated+json"), "http://justice.gov.uk/listing/events/listing.events.linked-cases-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-rescheduled+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-rescheduled.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.video-link-details-assigned-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.video-link-details-assigned-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.video-link-details-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.video-link-details-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.video-link-details-removed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.video-link-details-removed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.public-list-note-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.public-list-note-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.public-list-note-removed-from-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.public-list-note-removed-from-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.video-link-changed-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.video-link-changed-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-days-cancelled+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-days-cancelled.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.created-listing-note+json"), "http://justice.gov.uk/listing/events/listing.events.created-listing-note.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.listing-note-edited+json"), "http://justice.gov.uk/listing/events/listing.events.listing-note-edited.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.deleted-listing-note+json"), "http://justice.gov.uk/listing/events/listing.events.delete-listing-note.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.event.hearing-counsel-modified+json"), "http://justice.gov.uk/listing/events/listing.event.hearing-counsel-modified.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-days-without-court-centre-corrected+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-days-without-court-centre-corrected.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-day-court-schedule-updated+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-day-court-schedule-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.crown-hearing-migrated-to-courtschedule+json"), "http://justice.gov.uk/listing/events/listing.events.crown-hearing-migrated-to-courtschedule.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-marked-as-duplicate+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-marked-as-duplicate.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.case-identifier-updated+json"), "http://justice.gov.uk/listing/events/listing.events.case-identifier-updated.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.allocated-hearing-deleted+json"), "http://justice.gov.uk/listing/events/listing.events.allocated-hearing-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.unallocated-hearing-deleted+json"), "http://justice.gov.uk/listing/events/listing.events.unallocated-hearing-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offences-removed-from-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.offences-removed-from-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offences-removed-from-existing-unallocated-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.offences-removed-from-existing-unallocated-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.offences-removed-from-existing-allocated-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.offences-removed-from-existing-allocated-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.updated-hmi-fields-for-hearing+json"), "http://justice.gov.uk/listing/events/listing.events.updated-hmi-fields-for-hearing.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.case-removed-from-group-cases+json"), "http://justice.gov.uk/listing/events/listing.events.case-removed-from-group-cases.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.court-application-hearing-deleted+json"), "http://justice.gov.uk/listing/event/listing.events.court-application-hearing-deleted.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.events.hearing-result-status-updated+json"), "http://justice.gov.uk/listing/events/listing.events.hearing-result-status-updated.json");
  }

  @Override
  public Map<MediaType, String> getMediaTypeToSchemaIdMap() {
    return mediaTypeToSchemaIdMap;
  }
}
