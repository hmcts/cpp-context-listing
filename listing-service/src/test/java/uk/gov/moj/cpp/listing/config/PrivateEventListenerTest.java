package uk.gov.moj.cpp.listing.config;

import static java.util.UUID.randomUUID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.justice.services.core.annotation.Component.EVENT_PROCESSOR;
import static uk.gov.justice.services.core.annotation.ServiceComponentLocation.LOCAL;
import static uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom;
import static uk.gov.justice.services.messaging.JsonEnvelope.metadataBuilder;
import static uk.gov.justice.services.messaging.JsonObjects.createObjectBuilder;

import uk.gov.hmcts.cp.eventstore.relay.ProcessedEvents;
import uk.gov.justice.services.core.dispatcher.Dispatcher;
import uk.gov.justice.services.core.dispatcher.DispatcherCache;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.jms.EnvelopeConverter;

import java.util.UUID;
import java.util.function.Consumer;

import jakarta.jms.TextMessage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

/** The private-event MDB's duplicate guard: a copy of an event the processor already handled is not dispatched. */
class PrivateEventListenerTest {

    private final EnvelopeConverter envelopeConverter = mock(EnvelopeConverter.class);
    private final DispatcherCache dispatcherCache = mock(DispatcherCache.class);
    private final Dispatcher dispatcher = mock(Dispatcher.class);
    private final ProcessedEvents processedEvents = mock(ProcessedEvents.class);
    private final TextMessage message = mock(TextMessage.class);
    private final UUID eventId = randomUUID();
    private final JsonEnvelope event = envelopeFrom(metadataBuilder().withId(eventId).withName("listing.event.court-list-export-requested"),
            createObjectBuilder().build());

    private JmsRuntimeConfiguration.PrivateEventListener listener;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws Exception {
        final TransactionTemplate transaction = mock(TransactionTemplate.class);
        doAnswer(call -> {
            call.getArgument(0, Consumer.class).accept(null);
            return null;
        }).when(transaction).executeWithoutResult(any());
        when(envelopeConverter.fromMessage(message)).thenReturn(event);
        when(dispatcherCache.dispatcherFor(EVENT_PROCESSOR, LOCAL)).thenReturn(dispatcher);
        listener = new JmsRuntimeConfiguration.PrivateEventListener(envelopeConverter, dispatcherCache, transaction, processedEvents);
    }

    @Test
    void theFirstDeliveryIsDispatched() throws Exception {
        when(processedEvents.firstDelivery(eventId, "listing.event.court-list-export-requested")).thenReturn(true);

        listener.onMessage(message);

        verify(dispatcher).dispatch(event);
    }

    @Test
    void aCopyIsNotDispatched() throws Exception {
        when(processedEvents.firstDelivery(eventId, "listing.event.court-list-export-requested")).thenReturn(false);

        listener.onMessage(message);

        verify(dispatcher, never()).dispatch(any());
    }
}
