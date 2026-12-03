package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.core.HttpHeaders;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapperHelper;

@Named("DefaultCommandApiMigrateCrownHearingsToCourtschedulesResourceActionMapper")
public class DefaultCommandApiMigrateCrownHearingsToCourtschedulesResourceActionMapper implements ActionMapper {
  private ActionMapperHelper actionMapperHelper;

  @Inject
  public DefaultCommandApiMigrateCrownHearingsToCourtschedulesResourceActionMapper(final ActionMapperHelper actionMapperHelper) {
    this.actionMapperHelper = actionMapperHelper;
    actionMapperHelper.add("postListingMigrateCrownHearingsToCourtschedulesMigrateCrownHearingsToCourtschedules", "application/vnd.listing.migrate-crown-hearings-to-courtschedules+json", "listing.migrate-crown-hearings-to-courtschedules");
  }

  @Override
  public String actionOf(final String methodName, final String httpMethod, final HttpHeaders headers) {
    return actionMapperHelper.actionOf(methodName, httpMethod, headers);
  }
}
