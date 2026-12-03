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
public class ListingQueryApiActionNameToMediaTypesMapper implements ActionNameToMediaTypesMapper {
  private final Map<String, MediaTypes> mappings = new HashMap<>();

  public ListingQueryApiActionNameToMediaTypesMapper() {
    mappings.put("listing.search.hearings", new MediaTypes(null, new MediaType("application/vnd.listing.search.hearings+json")));
    mappings.put("listing.available.search.hearings", new MediaTypes(null, new MediaType("application/vnd.listing.search.hearings+json")));
    mappings.put("listing.allocated.and.unallocated.hearings", new MediaTypes(null, new MediaType("application/vnd.listing.search.hearings+json")));
    mappings.put("listing.range.search.hearings", new MediaTypes(null, new MediaType("application/vnd.listing.search.hearings+json")));
    mappings.put("listing.range.search.hearings.court.calendar", new MediaTypes(null, new MediaType("application/vnd.listing.search.hearings.court.calendar+json")));
    mappings.put("listing.search.hearing", new MediaTypes(null, new MediaType("application/vnd.listing.search.hearing+json")));
    mappings.put("listing.search.court.list", new MediaTypes(null, new MediaType("application/vnd.listing.search.court.list+json")));
    mappings.put("listing.search.daily.list.payload", new MediaTypes(null, new MediaType("application/vnd.listing.search.daily.list.payload+json")));
    mappings.put("listing.search.court.list.payload", new MediaTypes(null, new MediaType("application/vnd.listing.search.court.list.payload+json")));
    mappings.put("listing.court.list.publish.status", new MediaTypes(null, new MediaType("application/vnd.listing.court.list.publish.status+json")));
    mappings.put("listing.search.hearing.slots", new MediaTypes(null, new MediaType("application/vnd.listing.search.hearing.slots+json")));
    mappings.put("listing.validate.session.availability", new MediaTypes(new MediaType("application/vnd.listing.validate.session.availability+json"), null));
    mappings.put("listing.query.court.schedule.draft.status", new MediaTypes(new MediaType("application/vnd.listing.query.court.schedule.draft.status+json"), null));
    mappings.put("listing.unscheduled.search.hearings", new MediaTypes(null, new MediaType("application/vnd.listing.search.hearings+json")));
    mappings.put("listing.any-allocation.search.hearings", new MediaTypes(null, new MediaType("application/vnd.listing.search.hearings+json")));
    mappings.put("listing.cotr.search.hearings", new MediaTypes(null, new MediaType("application/vnd.listing.search.hearings+json")));
    mappings.put("listing.get.cases-by-person-defendant", new MediaTypes(null, new MediaType("application/vnd.listing.get.cases-by-person-defendant+json")));
    mappings.put("listing.get.cases-by-organisation-defendant", new MediaTypes(null, new MediaType("application/vnd.listing.get.cases-by-organisation-defendant+json")));
    mappings.put("listing.get.cache-refdata-courtrooms-refresh", new MediaTypes(null, new MediaType("application/vnd.listing.get.cache-refdata-courtrooms-refresh+json")));
    mappings.put("listing.query.download-hearing-csv-report", new MediaTypes(null, new MediaType("text/csv")));
  }

  @Override
  public Map<String, MediaTypes> getActionNameToMediaTypesMap() {
    return mappings;
  }
}
