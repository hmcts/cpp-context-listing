// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-domain/src/test/java/uk/gov/justice/domain/aggregate/AggregateTest.java
// copied verbatim, same package (generated and aggregate code import it unchanged).
package uk.gov.justice.domain.aggregate;

import static java.util.stream.Collectors.toList;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.core.IsCollectionContaining.hasItems;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for the {@link Aggregate} interface.
 */
public class AggregateTest {

    @Test
    public void shouldApplyAllEventsInStream() {
        Stream<Object> events = Stream.of("eventA", "eventB");

        RecordingAggregate aggregate = new RecordingAggregate();
        aggregate.apply(events);

        assertThat(aggregate.events, hasItems("eventA", "eventB"));
    }

    @Test
    public void shouldApplyEventsInForEachLoop() {
        Stream<Object> events = Stream.of("eventA", "eventB");

        RecordingAggregate aggregate = new RecordingAggregate();
        aggregate.applyForEach(events);

        assertThat(aggregate.events, hasItems("eventA", "eventB"));
    }

    @Test
    public void shouldReturnAllEventsInStream() {
        Stream<Object> events = Stream.of("eventA", "eventB");

        RecordingAggregate aggregate = new RecordingAggregate();
        Stream<Object> returnedEvents = aggregate.apply(events);

        assertThat(returnedEvents.collect(toList()), hasItems("eventA", "eventB"));
    }

    private class RecordingAggregate implements Aggregate {

        List<Object> events = new ArrayList<>();

        @Override
        public Object apply(Object event) {
            events.add(event);
            return event;
        }
    }
}
