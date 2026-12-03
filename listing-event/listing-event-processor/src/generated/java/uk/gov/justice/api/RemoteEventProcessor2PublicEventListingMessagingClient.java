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
public final class RemoteEventProcessor2PublicEventListingMessagingClient {
  private static final Logger LOGGER = org.slf4j.LoggerFactory.getLogger(uk.gov.justice.api.RemoteEventProcessor2PublicEventListingMessagingClient.class);

  @Inject
  JmsEnvelopeSender sender;

  @Inject
  TraceLogger traceLogger;

  @Handles("public.listing.hearing-confirmed")
  public void postListingEventProcessorPublicListingHearingConfirmed(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.hearing-updated")
  public void postListingEventProcessorPublicListingHearingUpdated(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.court-list-restricted")
  public void postListingEventProcessorPublicListingCourtListRestricted(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.vacated-trial-updated")
  public void postListingEventProcessorPublicListingVacatedTrialUpdated(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.created-listing-note")
  public void postListingEventProcessorPublicListingCreatedListingNote(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.deleted-listing-note")
  public void postListingEventProcessorPublicListingDeletedListingNote(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.note-edited")
  public void postListingEventProcessorPublicListingNoteEdited(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.court-daily-list")
  public void postListingEventProcessorPublicListingCourtDailyList(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.court-list-published")
  public void postListingEventProcessorPublicListingCourtListPublished(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.new-defendant-added-for-court-proceedings")
  public void postListingEventProcessorPublicListingNewDefendantAddedForCourtProceedings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.events.listing.allocated-hearing-deleted")
  public void postListingEventProcessorPublicEventsListingAllocatedHearingDeleted(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.events.listing.unallocated-hearing-deleted")
  public void postListingEventProcessorPublicEventsListingUnallocatedHearingDeleted(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.events.listing.hearing-deleted")
  public void postListingEventProcessorPublicEventsListingHearingDeleted(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.events.listing.hearing-unallocated")
  public void postListingEventProcessorPublicEventsListingHearingUnallocated(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.events.listing.offences-removed-from-unallocated-hearing")
  public void postListingEventProcessorPublicEventsListingOffencesRemovedFromUnallocatedHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.events.listing.offences-removed-from-allocated-hearing")
  public void postListingEventProcessorPublicEventsListingOffencesRemovedFromAllocatedHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.events.listing.next-hearing-day-changed")
  public void postListingEventProcessorPublicEventsListingNextHearingDayChanged(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.events.listing.offences-removed-from-existing-unallocated-hearing")
  public void postListingEventProcessorPublicEventsListingOffencesRemovedFromExistingUnallocatedHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.events.listing.offences-removed-from-existing-allocated-hearing")
  public void postListingEventProcessorPublicEventsListingOffencesRemovedFromExistingAllocatedHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.events.listing.cases-added-for-updated-related-hearing")
  public void postListingEventProcessorPublicEventsListingCasesAddedForUpdatedRelatedHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.court-application-added-for-hearing")
  public void postListingEventProcessorPublicListingCourtApplicationAddedForHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.hearing-days-changed-for-hearing")
  public void postListingEventProcessorPublicListingHearingDaysChangedForHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.hearing-days-sequenced")
  public void postListingEventProcessorPublicListingHearingDaysSequenced(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.hearings-update-completed")
  public void postListingEventProcessorPublicListingHearingsUpdateCompleted(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.hearing-listed")
  public void postListingEventProcessorPublicListingHearingListed(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.hearing-partially-updated")
  public void postListingEventProcessorPublicListingHearingPartiallyUpdated(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.cases-added-to-hearing")
  public void postListingEventProcessorPublicListingCasesAddedToHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.hearing-requested-for-listing")
  public void postListingEventProcessorPublicListingHearingRequestedForListing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.hearing-changes-saved")
  public void postListingEventProcessorPublicListingHearingChangesSaved(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.hearing-added-to-case")
  public void postListingEventProcessorPublicListingHearingAddedToCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.offences-moved-to-next-hearing")
  public void postListingEventProcessorPublicListingOffencesMovedToNextHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.judiciary-changed-for-hearings-status")
  public void postListingEventProcessorPublicListingJudiciaryChangedForHearingsStatus(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.create-next-hearing-requested")
  public void postListingEventProcessorPublicListingCreateNextHearingRequested(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }

  @Handles("public.listing.hearing-unallocated-courtroom-removed")
  public void postListingEventProcessorPublicListingHearingUnallocatedCourtroomRemoved(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    sender.send(envelope, "public.event");
  }
}
