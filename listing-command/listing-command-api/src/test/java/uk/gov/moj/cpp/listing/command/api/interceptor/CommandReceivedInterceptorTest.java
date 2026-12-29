package uk.gov.moj.cpp.listing.command.api.interceptor;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static uk.gov.justice.services.core.interceptor.InterceptorContext.interceptorContextWithInput;
import static uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom;
import static uk.gov.justice.services.messaging.JsonEnvelope.metadataBuilder;

import uk.gov.justice.services.core.interceptor.InterceptorChain;
import uk.gov.justice.services.core.interceptor.InterceptorContext;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.JsonObjects;
import uk.gov.moj.cpp.listing.common.logging.RequestCorrelation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;

@ExtendWith(MockitoExtension.class)
class CommandReceivedInterceptorTest {

    private static final UUID ENVELOPE_ID = UUID.fromString("8867ec3a-0000-4000-8000-000000000001");
    private static final String CLIENT_CORRELATION_ID = "c0ffee00-1234-4abc-8def-0123456789ab";

    private final CommandReceivedInterceptor interceptor = new CommandReceivedInterceptor();
    private final Map<String, String> mdcValues = new HashMap<>();
    private MockedStatic<MDC> mdc;

    @Mock
    private InterceptorChain chain;

    private final InterceptorContext context = interceptorContextWithInput(command());

    /**
     * A working MDC: this module's test binding (slf4j-simple) has a no-op one.
     */
    @BeforeEach
    void mdcBackedByAMap() {
        mdc = Mockito.mockStatic(MDC.class);
        mdc.when(() -> MDC.get(ArgumentMatchers.anyString())).thenAnswer(call -> mdcValues.get(call.<String>getArgument(0)));
        mdc.when(() -> MDC.put(ArgumentMatchers.anyString(), ArgumentMatchers.anyString()))
                .thenAnswer(call -> mdcValues.put(call.getArgument(0), call.getArgument(1)));
        mdc.when(() -> MDC.remove(ArgumentMatchers.anyString())).thenAnswer(call -> mdcValues.remove(call.<String>getArgument(0)));
    }

    @AfterEach
    void closeMdc() {
        mdc.close();
    }

    @Test
    void theCommandRunsWithItsEnvelopeRecordedSoCourtschedulerCallsCarryItsIdAsCausation() {
        final AtomicReference<RequestCorrelation> duringTheCommand = new AtomicReference<>();
        final InterceptorContext result = mock(InterceptorContext.class);
        when(chain.processNext(context)).thenAnswer(call -> {
            duringTheCommand.set(RequestCorrelation.current());
            return result;
        });

        assertThat(interceptor.process(context, chain), is(result));

        assertThat(duringTheCommand.get().requestId(), is(Optional.of(ENVELOPE_ID.toString())));
        assertThat(duringTheCommand.get().clientCorrelationId(), is(Optional.of(CLIENT_CORRELATION_ID)));
    }

    @Test
    void theEnvelopeIsForgottenOnceTheCommandIsHandled() {
        when(chain.processNext(context)).thenReturn(context);

        interceptor.process(context, chain);

        assertNothingRecorded();
    }

    @Test
    void theEnvelopeIsForgottenWhenTheCommandFails() {
        when(chain.processNext(any(InterceptorContext.class))).thenThrow(new IllegalStateException("courtscheduler unavailable"));

        assertThrows(IllegalStateException.class, () -> interceptor.process(context, chain));

        assertNothingRecorded();
    }

    private void assertNothingRecorded() {
        assertThat(RequestCorrelation.current().requestId(), is(Optional.empty()));
        assertThat(RequestCorrelation.current().clientCorrelationId(), is(Optional.empty()));
        assertThat(mdcValues.isEmpty(), is(true));
    }

    private static <T> T mock(final Class<T> type) {
        return Mockito.mock(type);
    }

    private static JsonEnvelope command() {
        return envelopeFrom(
                metadataBuilder().withId(ENVELOPE_ID).withName("listing.command.sequence-hearings")
                        .withClientCorrelationId(CLIENT_CORRELATION_ID).withUserId("user-1"),
                JsonObjects.createObjectBuilder().build());
    }
}
