package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.core.HttpHeaders;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapperHelper;

@Named("DefaultCommandApiHearingsResourceActionMapper")
public class DefaultCommandApiHearingsResourceActionMapper implements ActionMapper {
  private ActionMapperHelper actionMapperHelper;

  @Inject
  public DefaultCommandApiHearingsResourceActionMapper(final ActionMapperHelper actionMapperHelper) {
    this.actionMapperHelper = actionMapperHelper;
    actionMapperHelper.add("postListingCommandChangeJudiciaryForHearingsHearings", "application/vnd.listing.command.change-judiciary-for-hearings+json", "listing.command.change-judiciary-for-hearings");
    actionMapperHelper.add("postListingCommandRestrictCourtListHearings", "application/vnd.listing.command.restrict-court-list+json", "listing.command.restrict-court-list");
    actionMapperHelper.add("postListingDeletePreviousHearingsAndCreateNextHearingHearings", "application/vnd.listing.delete-previous-hearings-and-create-next-hearing+json", "listing.delete-previous-hearings-and-create-next-hearing");
  }

  @Override
  public String actionOf(final String methodName, final String httpMethod, final HttpHeaders headers) {
    return actionMapperHelper.actionOf(methodName, httpMethod, headers);
  }
}
