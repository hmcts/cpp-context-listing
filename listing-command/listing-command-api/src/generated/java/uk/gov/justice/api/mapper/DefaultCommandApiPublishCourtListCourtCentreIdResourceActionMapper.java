package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.core.HttpHeaders;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapperHelper;

@Named("DefaultCommandApiPublishCourtListCourtCentreIdResourceActionMapper")
public class DefaultCommandApiPublishCourtListCourtCentreIdResourceActionMapper implements ActionMapper {
  private ActionMapperHelper actionMapperHelper;

  @Inject
  public DefaultCommandApiPublishCourtListCourtCentreIdResourceActionMapper(final ActionMapperHelper actionMapperHelper) {
    this.actionMapperHelper = actionMapperHelper;
    actionMapperHelper.add("postListingCommandPublishCourtListPublishCourtListByCourtCentreId", "application/vnd.listing.command.publish-court-list+json", "listing.command.publish-court-list");
  }

  @Override
  public String actionOf(final String methodName, final String httpMethod, final HttpHeaders headers) {
    return actionMapperHelper.actionOf(methodName, httpMethod, headers);
  }
}
