package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.core.HttpHeaders;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapperHelper;

@Named("DefaultCommandApiPublishCourtListsForCrownCourtsResourceActionMapper")
public class DefaultCommandApiPublishCourtListsForCrownCourtsResourceActionMapper implements ActionMapper {
  private ActionMapperHelper actionMapperHelper;

  @Inject
  public DefaultCommandApiPublishCourtListsForCrownCourtsResourceActionMapper(final ActionMapperHelper actionMapperHelper) {
    this.actionMapperHelper = actionMapperHelper;
    actionMapperHelper.add("postListingCommandPublishCourtListsForCrownCourtsPublishCourtListsForCrownCourts", "application/vnd.listing.command.publish-court-lists-for-crown-courts+json", "listing.command.publish-court-lists-for-crown-courts");
  }

  @Override
  public String actionOf(final String methodName, final String httpMethod, final HttpHeaders headers) {
    return actionMapperHelper.actionOf(methodName, httpMethod, headers);
  }
}
