package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.core.HttpHeaders;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapperHelper;

@Named("DefaultQueryApiCasesByPersonDefendantAndHearingDateResourceActionMapper")
public class DefaultQueryApiCasesByPersonDefendantAndHearingDateResourceActionMapper implements ActionMapper {
  private ActionMapperHelper actionMapperHelper;

  @Inject
  public DefaultQueryApiCasesByPersonDefendantAndHearingDateResourceActionMapper(final ActionMapperHelper actionMapperHelper) {
    this.actionMapperHelper = actionMapperHelper;
    actionMapperHelper.add("getCasesByPersonDefendantAndHearingDate", "application/vnd.listing.get.cases-by-person-defendant+json", "listing.get.cases-by-person-defendant");
  }

  @Override
  public String actionOf(final String methodName, final String httpMethod, final HttpHeaders headers) {
    return actionMapperHelper.actionOf(methodName, httpMethod, headers);
  }
}
