package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.core.HttpHeaders;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapperHelper;

@Named("DefaultQueryApiHearingsIdResourceActionMapper")
public class DefaultQueryApiHearingsIdResourceActionMapper implements ActionMapper {
  private ActionMapperHelper actionMapperHelper;

  @Inject
  public DefaultQueryApiHearingsIdResourceActionMapper(final ActionMapperHelper actionMapperHelper) {
    this.actionMapperHelper = actionMapperHelper;
    actionMapperHelper.add("getHearingsById", "application/vnd.listing.search.hearing+json", "listing.search.hearing");
  }

  @Override
  public String actionOf(final String methodName, final String httpMethod, final HttpHeaders headers) {
    return actionMapperHelper.actionOf(methodName, httpMethod, headers);
  }
}
