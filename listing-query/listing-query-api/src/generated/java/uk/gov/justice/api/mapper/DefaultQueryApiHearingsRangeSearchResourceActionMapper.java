package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.core.HttpHeaders;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapperHelper;

@Named("DefaultQueryApiHearingsRangeSearchResourceActionMapper")
public class DefaultQueryApiHearingsRangeSearchResourceActionMapper implements ActionMapper {
  private ActionMapperHelper actionMapperHelper;

  @Inject
  public DefaultQueryApiHearingsRangeSearchResourceActionMapper(final ActionMapperHelper actionMapperHelper) {
    this.actionMapperHelper = actionMapperHelper;
    actionMapperHelper.add("getHearingsRangeSearch", "application/vnd.listing.search.hearings+json", "listing.range.search.hearings");
    actionMapperHelper.add("getHearingsRangeSearch", "application/vnd.listing.search.hearings.court.calendar+json", "listing.range.search.hearings.court.calendar");
  }

  @Override
  public String actionOf(final String methodName, final String httpMethod, final HttpHeaders headers) {
    return actionMapperHelper.actionOf(methodName, httpMethod, headers);
  }
}
