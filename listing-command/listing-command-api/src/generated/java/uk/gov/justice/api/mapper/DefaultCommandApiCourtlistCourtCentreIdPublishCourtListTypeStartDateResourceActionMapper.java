package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.core.HttpHeaders;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapperHelper;

@Named("DefaultCommandApiCourtlistCourtCentreIdPublishCourtListTypeStartDateResourceActionMapper")
public class DefaultCommandApiCourtlistCourtCentreIdPublishCourtListTypeStartDateResourceActionMapper implements ActionMapper {
  private ActionMapperHelper actionMapperHelper;

  @Inject
  public DefaultCommandApiCourtlistCourtCentreIdPublishCourtListTypeStartDateResourceActionMapper(final ActionMapperHelper actionMapperHelper) {
    this.actionMapperHelper = actionMapperHelper;
    actionMapperHelper.add("postListingCommandCourtListRequestExportCourtlistByCourtCentreIdByPublishCourtListTypeByStartDate", "application/vnd.listing.command.court-list-request-export+json", "listing.command.court-list-request-export");
  }

  @Override
  public String actionOf(final String methodName, final String httpMethod, final HttpHeaders headers) {
    return actionMapperHelper.actionOf(methodName, httpMethod, headers);
  }
}
