package uk.gov.moj.cpp.listing.steps;

import static java.util.UUID.randomUUID;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static uk.gov.justice.services.test.utils.core.messaging.MetadataBuilderFactory.metadataOf;
import static uk.gov.moj.cpp.listing.utils.QueueUtil.publicEvents;
import static uk.gov.moj.cpp.listing.utils.QueueUtil.retrieveMessage;
import static uk.gov.moj.cpp.listing.utils.QueueUtil.sendMessage;

import uk.gov.justice.services.integrationtest.utils.jms.JmsMessageConsumerClient;
import uk.gov.justice.services.integrationtest.utils.jms.JmsMessageProducerClient;
import uk.gov.moj.cpp.listing.it.AbstractIT;

import uk.gov.justice.services.messaging.JsonObjects;
import javax.json.JsonObjectBuilder;

import io.restassured.path.json.JsonPath;

public class CaseRemovedFromHearingSteps extends AbstractIT {

    public static final String PUBLIC_PROGRESSION_CASE_REMOVED_FROM_HEARING = "public.progression.case-removed-from-hearing";
    public static final String PUBLIC_EVENTS_LISTING_OFFENCES_REMOVED_FROM_ALLOCATED_HEARING = "public.events.listing.offences-removed-from-allocated-hearing";
    public static final String PUBLIC_EVENTS_LISTING_OFFENCES_REMOVED_FROM_EXISTING_UNALLOCATED_HEARING = "public.events.listing.offences-removed-from-existing-unallocated-hearing";

    private final JmsMessageProducerClient caseRemovedFromHearingProducer;
    private final JmsMessageConsumerClient publicOffencesRemovedFromAllocatedHearingConsumer;
    private final JmsMessageConsumerClient publicOffencesRemovedFromExistingUnallocatedHearingConsumer;
    private String hearingId;

    public CaseRemovedFromHearingSteps() {
        caseRemovedFromHearingProducer = publicEvents.createPublicProducer();
        publicOffencesRemovedFromAllocatedHearingConsumer = publicEvents.createPublicConsumer(PUBLIC_EVENTS_LISTING_OFFENCES_REMOVED_FROM_ALLOCATED_HEARING);
        publicOffencesRemovedFromExistingUnallocatedHearingConsumer = publicEvents.createPublicConsumer(PUBLIC_EVENTS_LISTING_OFFENCES_REMOVED_FROM_EXISTING_UNALLOCATED_HEARING);
    }

    public void whenRaisedCaseRemovedFromHearingPublicEvent(final String hearingId, final String caseId) {
        this.hearingId = hearingId;
        final JsonObjectBuilder builder = JsonObjects.createObjectBuilder()
                .add("hearingId", hearingId)
                .add("caseId", caseId);

        sendMessage(
                caseRemovedFromHearingProducer,
                PUBLIC_PROGRESSION_CASE_REMOVED_FROM_HEARING,
                builder.build(),
                metadataOf(randomUUID(), PUBLIC_PROGRESSION_CASE_REMOVED_FROM_HEARING).withUserId(randomUUID().toString()).build());
    }

    public void verifyPublicOffencesRemovedFromAllocatedHearing() {
        final JsonPath jsonResponse = retrieveMessage(publicOffencesRemovedFromAllocatedHearingConsumer, containsString(hearingId));
        assertThat(jsonResponse.get("hearingId"), is(hearingId));
    }

    public void verifyPublicOffencesRemovedFromExistingUnallocatedHearing() {
        final JsonPath jsonResponse = retrieveMessage(publicOffencesRemovedFromExistingUnallocatedHearingConsumer, containsString(hearingId));
        assertThat(jsonResponse.get("hearingId"), is(hearingId));
    }
}
