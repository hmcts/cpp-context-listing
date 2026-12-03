package uk.gov.justice.api.mapper;

import java.lang.Override;
import java.lang.String;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.core.HttpHeaders;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapperHelper;

@Named("DefaultCommandApiHearingsHearingIdResourceActionMapper")
public class DefaultCommandApiHearingsHearingIdResourceActionMapper implements ActionMapper {
  private ActionMapperHelper actionMapperHelper;

  @Inject
  public DefaultCommandApiHearingsHearingIdResourceActionMapper(final ActionMapperHelper actionMapperHelper) {
    this.actionMapperHelper = actionMapperHelper;
    actionMapperHelper.add("postListingCommandUpdateHearingForListingHearingsByHearingId", "application/vnd.listing.command.update-hearing-for-listing+json", "listing.command.update-hearing-for-listing");
    actionMapperHelper.add("postListingCommandSplitHearingHearingsByHearingId", "application/vnd.listing.command.split-hearing+json", "listing.command.split-hearing");
    actionMapperHelper.add("postListingCommandUpdateDefendantsForHearingHearingsByHearingId", "application/vnd.listing.command.update-defendants-for-hearing+json", "listing.command.update-defendants-for-hearing");
    actionMapperHelper.add("postListingCommandDeleteOffencesForHearingHearingsByHearingId", "application/vnd.listing.command.delete-offences-for-hearing+json", "listing.command.delete-offences-for-hearing");
    actionMapperHelper.add("postListingCommandUpdateOffencesForHearingHearingsByHearingId", "application/vnd.listing.command.update-offences-for-hearing+json", "listing.command.update-offences-for-hearing");
    actionMapperHelper.add("postListingCommandAddOffencesForHearingHearingsByHearingId", "application/vnd.listing.command.add-offences-for-hearing+json", "listing.command.add-offences-for-hearing");
    actionMapperHelper.add("postListingCommandExtendHearingForHearingHearingsByHearingId", "application/vnd.listing.command.extend-hearing-for-hearing+json", "listing.command.extend-hearing-for-hearing");
    actionMapperHelper.add("postListingCommandVacateTrialHearingsByHearingId", "application/vnd.listing.command.vacate-trial+json", "listing.command.vacate-trial");
    actionMapperHelper.add("postListingCommandMoveHearingToPastDateHearingsByHearingId", "application/vnd.listing.command.move-hearing-to-past-date+json", "listing.command.move-hearing-to-past-date");
    actionMapperHelper.add("postListingCommandChangeCourtRoomForMultidayHearingHearingsByHearingId", "application/vnd.listing.command.change-court-room-for-multiday-hearing+json", "listing.command.change-court-room-for-multiday-hearing");
    actionMapperHelper.add("postListingMarkUnallocatedHearingAsDuplicateHearingsByHearingId", "application/vnd.listing.duplicate-unallocated-hearing+json", "listing.mark-unallocated-hearing-as-duplicate");
    actionMapperHelper.add("postListingListNextHearingsV2HearingsByHearingId", "application/vnd.listing.next-hearings-v2+json", "listing.list-next-hearings-v2");
    actionMapperHelper.add("postListingListUnscheduledNextHearingsHearingsByHearingId", "application/vnd.listing.list-unscheduled-next-hearings+json", "listing.list-unscheduled-next-hearings");
    actionMapperHelper.add("postListingUpdateRelatedHearingHearingsByHearingId", "application/vnd.listing.related-hearing+json", "listing.update-related-hearing");
    actionMapperHelper.add("postListingDeleteNextHearingsHearingsByHearingId", "application/vnd.listing.delete-next-hearings+json", "listing.delete-next-hearings");
    actionMapperHelper.add("postListingUpdateHearingAddCaseBdfHearingsByHearingId", "application/vnd.listing.update-hearing-add-case-bdf+json", "listing.update-hearing-add-case-bdf");
  }

  @Override
  public String actionOf(final String methodName, final String httpMethod, final HttpHeaders headers) {
    return actionMapperHelper.actionOf(methodName, httpMethod, headers);
  }
}
