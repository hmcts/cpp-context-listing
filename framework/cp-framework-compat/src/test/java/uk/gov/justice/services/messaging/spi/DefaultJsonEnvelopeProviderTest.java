// From hmcts/cp-microservice-framework@release-17.104.0
// messaging/messaging-core/src/test/java/uk/gov/justice/services/messaging/spi/DefaultJsonEnvelopeProviderTest.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.spi;

import org.junit.jupiter.api.Test;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.Metadata;
import uk.gov.justice.services.messaging.MetadataBuilder;

import jakarta.json.JsonObjectBuilder;
import jakarta.json.JsonValue;
import java.util.UUID;

import static com.jayway.jsonassert.JsonAssert.with;
import static java.util.UUID.randomUUID;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.core.Is.is;
import static org.mockito.Mockito.mock;
import static uk.gov.justice.services.messaging.JsonEnvelope.metadataBuilder;
import static uk.gov.justice.services.messaging.JsonObjects.getJsonBuilderFactory;

public class DefaultJsonEnvelopeProviderTest {

    @Test
    public void shouldProvideDefaultJsonEnvelopeFromMetadataAndJsonValue() throws Exception {
        final Metadata metadata = mock(Metadata.class);
        final JsonValue payload = mock(JsonValue.class);

        final JsonEnvelope envelope = new DefaultJsonEnvelopeProvider().envelopeFrom(metadata, payload);

        assertThat(envelope, instanceOf(DefaultJsonEnvelope.class));
        assertThat(envelope.metadata(), is(metadata));
        assertThat(envelope.payload(), is(payload));
    }

    @Test
    public void shouldProvideDefaultJsonEnvelopeFromMetadataBuilderAndJsonValue() throws Exception {
        final UUID id = randomUUID();
        final String name = "name";

        final MetadataBuilder metadataBuilder = metadataBuilder().withId(id).withName(name);
        final JsonValue payload = mock(JsonValue.class);

        final JsonEnvelope envelope = new DefaultJsonEnvelopeProvider().envelopeFrom(metadataBuilder, payload);

        assertThat(envelope, instanceOf(DefaultJsonEnvelope.class));

        final Metadata metadata = envelope.metadata();
        assertThat(metadata.id(), is(id));
        assertThat(metadata.name(), is(name));
        assertThat(envelope.payload(), is(payload));
    }

    @Test
    public void shouldProvideDefaultJsonEnvelopeFromMetadataBuilderAndJsonObjectBuilder() throws Exception {
        final UUID id = randomUUID();
        final String name = "name";

        final MetadataBuilder metadataBuilder = metadataBuilder().withId(id).withName(name);
        final JsonObjectBuilder jsonObjectBuilder = getJsonBuilderFactory().createObjectBuilder().add("test", "value");

        final JsonEnvelope envelope = new DefaultJsonEnvelopeProvider().envelopeFrom(metadataBuilder, jsonObjectBuilder);

        assertThat(envelope, instanceOf(DefaultJsonEnvelope.class));

        final Metadata metadata = envelope.metadata();
        assertThat(metadata.id(), is(id));
        assertThat(metadata.name(), is(name));
        with(envelope.payload().toString()).assertEquals("test", "value");
    }

    @Test
    public void shouldProvideJsonObjectMetadataBuilder() throws Exception {
        final MetadataBuilder metadataBuilder = new DefaultJsonEnvelopeProvider().metadataBuilder();

        assertThat(metadataBuilder, instanceOf(DefaultJsonMetadata.Builder.class));
    }

    @Test
    public void shouldProvideJsonObjectMetadataBuilderFromMetadata() throws Exception {
        final UUID id = randomUUID();
        final String name = "name";

        final Metadata metadata = metadataBuilder().withId(id).withName(name).build();

        final MetadataBuilder metadataBuilder = new DefaultJsonEnvelopeProvider().metadataFrom(metadata);

        assertThat(metadataBuilder, instanceOf(DefaultJsonMetadata.Builder.class));
        final Metadata resultMetadata = metadataBuilder.build();
        assertThat(resultMetadata.id(), is(id));
        assertThat(resultMetadata.name(), is(name));
    }

    @Test
    public void shouldProvideJsonObjectMetadataBuilderFromJsonObject() throws Exception {
        final UUID id = randomUUID();
        final String name = "name";

        final Metadata metadata = metadataBuilder().withId(id).withName(name).build();

        final MetadataBuilder metadataBuilder = new DefaultJsonEnvelopeProvider().metadataFrom(metadata.asJsonObject());

        assertThat(metadataBuilder, instanceOf(DefaultJsonMetadata.Builder.class));
        final Metadata resultMetadata = metadataBuilder.build();
        assertThat(resultMetadata.id(), is(id));
        assertThat(resultMetadata.name(), is(name));
    }

}