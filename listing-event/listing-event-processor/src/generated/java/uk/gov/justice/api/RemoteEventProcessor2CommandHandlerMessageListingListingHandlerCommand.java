package uk.gov.justice.api;

import jakarta.inject.Inject;
import org.slf4j.Logger;
import uk.gov.justice.services.core.annotation.FrameworkComponent;
import uk.gov.justice.services.core.annotation.Handles;
import uk.gov.justice.services.core.annotation.Remote;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.jms.JmsEnvelopeSender;
import uk.gov.justice.services.messaging.logging.TraceLogger;

@Remote
@FrameworkComponent("EVENT_PROCESSOR")
public final class RemoteEventProcessor2CommandHandlerMessageListingListingHandlerCommand {
  private static final Logger LOGGER = org.slf4j.LoggerFactory.getLogger(RemoteEventProcessor2CommandHandlerMessageListingListingHandlerCommand.class);

  @Inject
  JmsEnvelopeSender sender;

  @Inject
  TraceLogger traceLogger;

  @Handles("listing.command.list-court-hearing-enriched")
  public void postListingHandlerCommandlistingCommandListCourtHearingEnriched(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.list-unscheduled-court-hearing-enriched")
  public void postListingHandlerCommandlistingCommandListUnscheduledCourtHearingEnriched(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.list-unscheduled-next-hearings-enriched")
  public void postListingHandlerCommandlistingCommandListUnscheduledNextHearingsEnriched(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.list-unscheduled-next-hearing")
  public void postListingHandlerCommandlistingCommandListUnscheduledNextHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-hearing-for-listing-enriched")
  public void postListingHandlerCommandlistingCommandUpdateHearingForListingEnriched(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-hearings-for-listing-enriched")
  public void postListingHandlerCommandlistingCommandUpdateHearingsForListingEnriched(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-case-defendant-details")
  public void postListingHandlerCommandlistingCommandUpdateCaseDefendantDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-case-defendant-offences")
  public void postListingHandlerCommandlistingCommandUpdateCaseDefendantOffences(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-defendants-for-hearing")
  public void postListingHandlerCommandlistingCommandUpdateDefendantsForHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-offences-for-hearing")
  public void postListingHandlerCommandlistingCommandUpdateOffencesForHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.delete-offences-for-hearing")
  public void postListingHandlerCommandlistingCommandDeleteOffencesForHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.add-hearing-to-case")
  public void postListingHandlerCommandlistingCommandAddHearingToCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-hearing-to-case")
  public void postListingHandlerCommandlistingCommandUpdateHearingToCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.add-offences-for-hearing")
  public void postListingHandlerCommandlistingCommandAddOffencesForHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.change-judiciary-for-hearings")
  public void postListingHandlerCommandlistingCommandChangeJudiciaryForHearings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.sequence-hearings")
  public void postListingHandlerCommandlistingCommandSequenceHearings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-court-application-for-hearings")
  public void postListingHandlerCommandlistingCommandUpdateCourtApplicationForHearings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.add-court-application-for-hearing")
  public void postListingHandlerCommandlistingCommandAddCourtApplicationForHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.add-defendants-to-court-proceedings")
  public void postListingHandlerCommandlistingCommandAddDefendantsToCourtProceedings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.add-court-application-to-hearing")
  public void postListingHandlerCommandlistingCommandAddCourtApplicationToHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-case-markers-to-hearing")
  public void postListingHandlerCommandlistingCommandUpdateCaseMarkersToHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-court-application")
  public void postListingHandlerCommandlistingCommandUpdateCourtApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-laa-reference-for-application")
  public void postListingHandlerCommandlistingCommandUpdateLaaReferenceForApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.add-defendants-to-court-proceedings-for-hearing")
  public void postListingHandlerCommandlistingCommandAddDefendantsToCourtProceedingsForHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.restrict-court-list")
  public void postListingHandlerCommandlistingCommandRestrictCourtList(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.eject-case-or-application")
  public void postListingHandlerCommandlistingCommandEjectCaseOrApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-case-markers")
  public void postListingHandlerCommandlistingCommandUpdateCaseMarkers(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.eject-case")
  public void postListingHandlerCommandlistingCommandEjectCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.eject-application")
  public void postListingHandlerCommandlistingCommandEjectApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-defendant-legalaid-status")
  public void postListingHandlerCommandlistingCommandUpdateDefendantLegalaidStatus(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-defendant-legalaid-status-for-hearing")
  public void postListingHandlerCommandlistingCommandUpdateDefendantLegalaidStatusForHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-case-resulted-defendant-proceedings-concluded")
  public void postListingHandlerCommandlistingCommandUpdateCaseResultedDefendantProceedingsConcluded(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-defendant-court-proceedings")
  public void postListingHandlerCommandlistingCommandUpdateDefendantCourtProceedings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.record-court-list-export-successful")
  public void postListingHandlerCommandlistingCommandRecordCourtListExportSuccessful(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.record-court-list-export-failed")
  public void postListingHandlerCommandlistingCommandRecordCourtListExportFailed(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.publish-court-list")
  public void postListingHandlerCommandlistingCommandPublishCourtList(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.record-court-list-produced")
  public void postListingHandlerCommandlistingCommandRecordCourtListProduced(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.publish-court-lists-for-crown-courts")
  public void postListingHandlerCommandlistingCommandPublishCourtListsForCrownCourts(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.store-published-court-list")
  public void postListingHandlerCommandlistingCommandStorePublishedCourtList(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.court-list-request-export")
  public void postListingHandlerCommandlistingCommandCourtListRequestExport(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.extend-hearing-for-hearing-enriched")
  public void postListingHandlerCommandlistingCommandExtendHearingForHearingEnriched(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.remove-partially-merged-offences-from-original-hearing")
  public void postListingHandlerCommandlistingCommandRemovePartiallyMergedOffencesFromOriginalHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.mark-hearing-as-deleted")
  public void postListingHandlerCommandlistingCommandMarkHearingAsDeleted(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.add-cases-to-hearing")
  public void postListingHandlerCommandlistingCommandAddCasesToHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-linked-cases")
  public void postListingHandlerCommandlistingCommandUpdateLinkedCases(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-linked-case-in-hearing")
  public void postListingHandlerCommandlistingCommandUpdateLinkedCaseInHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.vacate-trial-enriched")
  public void postListingHandlerCommandlistingCommandVacateTrialEnriched(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.move-hearing-to-past-date-enriched")
  public void postListingHandlerCommandlistingCommandMoveHearingToPastDateEnriched(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.change-court-room-for-multiday-hearing-enriched")
  public void postListingHandlerCommandlistingCommandChangeCourtRoomForMultidayHearingEnriched(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.hearing-vacate-trial")
  public void postListingHandlerCommandlistingCommandHearingVacateTrial(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.create-listing-note")
  public void postListingHandlerCommandlistingCommandCreateListingNote(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.handler.delete-listing-note")
  public void postListingHandlerCommandlistingCommandHandlerDeleteListingNote(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.handler.edit-listing-note")
  public void postListingHandlerCommandlistingCommandHandlerEditListingNote(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.cancel-hearing-days")
  public void postListingHandlerCommandlistingCommandCancelHearingDays(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.handler.modify-hearing-counsel")
  public void postListingHandlerCommandlistingCommandHandlerModifyHearingCounsel(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-hearing-day-court-schedule")
  public void postListingHandlerCommandlistingCommandUpdateHearingDayCourtSchedule(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.migrate-crown-hearings-to-courtschedules")
  public void postListingHandlerCommandlistingCommandMigrateCrownHearingsToCourtschedules(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.mark-hearing-as-duplicate")
  public void postListingHandlerCommandlistingCommandMarkHearingAsDuplicate(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.mark-hearing-as-duplicate-for-case")
  public void postListingHandlerCommandlistingCommandMarkHearingAsDuplicateForCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-cps-prosecutor-with-associated-hearings")
  public void postListingHandlerCommandlistingCommandUpdateCpsProsecutorWithAssociatedHearings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.mark-unallocated-hearing-as-duplicate")
  public void postListingHandlerCommandlistingCommandMarkUnallocatedHearingAsDuplicate(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.list-next-hearing")
  public void postListingHandlerCommandlistingCommandListNextHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.list-next-hearings-enriched-v2")
  public void postListingHandlerCommandlistingCommandListNextHearingsEnrichedV2(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.delete-seeded-hearing")
  public void postListingHandlerCommandlistingCommandDeleteSeededHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-existing-hearing")
  public void postListingHandlerCommandlistingCommandUpdateExistingHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.delete-next-hearings")
  public void postListingHandlerCommandlistingCommandDeleteNextHearings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.change-next-hearing-day")
  public void postListingHandlerCommandlistingCommandChangeNextHearingDay(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.remove-offences-from-existing-hearing")
  public void postListingHandlerCommandlistingCommandRemoveOffencesFromExistingHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.remove-selected-offences-from-existing-hearing")
  public void postListingHandlerCommandlistingCommandRemoveSelectedOffencesFromExistingHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.delete-hearing")
  public void postListingHandlerCommandlistingCommandDeleteHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.delete-court-application-hearing")
  public void postListingHandlerCommandlistingCommandDeleteCourtApplicationHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.remove-case-from-group-cases")
  public void postListingHandlerCommandlistingCommandRemoveCaseFromGroupCases(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.delete-previous-hearings-and-create-next-hearing")
  public void postListingHandlerCommandlistingCommandDeletePreviousHearingsAndCreateNextHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.set-hearing-resulted-status")
  public void postListingHandlerCommandlistingCommandSetHearingResultedStatus(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }

  @Handles("listing.command.update-hearing-add-case-bdf")
  public void postListingHandlerCommandlistingCommandUpdateHearingAddCaseBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "listing.handler.command");
  }
}
