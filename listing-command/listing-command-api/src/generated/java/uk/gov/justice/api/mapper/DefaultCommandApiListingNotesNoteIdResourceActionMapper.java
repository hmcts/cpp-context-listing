package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.core.HttpHeaders;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapperHelper;

@Named("DefaultCommandApiListingNotesNoteIdResourceActionMapper")
public class DefaultCommandApiListingNotesNoteIdResourceActionMapper implements ActionMapper {
  private ActionMapperHelper actionMapperHelper;

  @Inject
  public DefaultCommandApiListingNotesNoteIdResourceActionMapper(final ActionMapperHelper actionMapperHelper) {
    this.actionMapperHelper = actionMapperHelper;
    actionMapperHelper.add("postListingCommandEditListingNoteListingNotesByNoteId", "application/vnd.listing.command.edit-listing-note+json", "listing.command.edit-listing-note");
    actionMapperHelper.add("postListingCommandDeleteListingNoteListingNotesByNoteId", "application/vnd.listing.command.delete-listing-note+json", "listing.command.delete-listing-note");
  }

  @Override
  public String actionOf(final String methodName, final String httpMethod, final HttpHeaders headers) {
    return actionMapperHelper.actionOf(methodName, httpMethod, headers);
  }
}
