package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import java.util.HashMap;
import java.util.Map;
import uk.gov.justice.services.core.annotation.SchemaIdMapper;
import uk.gov.justice.services.core.mapping.MediaType;
import uk.gov.justice.services.core.mapping.MediaTypeToSchemaIdMapper;

@SchemaIdMapper
public class ListingQueryApiMediaTypeToSchemaIdMapper implements MediaTypeToSchemaIdMapper {
  private final Map<MediaType, String> mediaTypeToSchemaIdMap = new HashMap<>();

  public ListingQueryApiMediaTypeToSchemaIdMapper() {
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.search.daily.list.payload+json"), "http://justice.gov.uk/listing/query/listing.search.daily.list.payload.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.search.court.list.payload+json"), "http://justice.gov.uk/listing/query/listing.search.court.list.payload.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.court.list.publish.status+json"), "http://justice.gov.uk/listing/query/listing.court.list.publish.status.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.search.hearing.slots+json"), "http://justice.gov.uk/listing/query/listing.search.hearing.slots.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.validate.session.availability+json"), "http://justice.gov.uk/listing/query/listing.validate.session.availability.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.query.court.schedule.draft.status+json"), "http://justice.gov.uk/listing/query/listing.query.court.schedule.draft.status.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.get.cases-by-person-defendant+json"), "http://justice.gov.uk/listing/query/cases-by-organisation-defendant.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.get.cases-by-organisation-defendant+json"), "http://justice.gov.uk/listing/query/cases-by-organisation-defendant.json");
    mediaTypeToSchemaIdMap.put(new MediaType("application/vnd.listing.get.cache-refdata-courtrooms-refresh+json"), "http://justice.gov.uk/listing/query/listing.get.cache-refdata-courtrooms-refresh.json");
  }

  @Override
  public Map<MediaType, String> getMediaTypeToSchemaIdMap() {
    return mediaTypeToSchemaIdMap;
  }
}
