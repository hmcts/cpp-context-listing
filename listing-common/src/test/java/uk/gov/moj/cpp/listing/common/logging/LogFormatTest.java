package uk.gov.moj.cpp.listing.common.logging;

import static javax.json.Json.createObjectBuilder;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom;
import static uk.gov.justice.services.test.utils.core.messaging.MetadataBuilderFactory.metadataWithRandomUUID;

import uk.gov.justice.services.messaging.JsonEnvelope;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class LogFormatTest {

    private static final String NAME = "listing.command.update-hearing-for-listing";

    private final JsonEnvelope envelope = envelopeFrom(
            metadataWithRandomUUID(NAME).withClientCorrelationId("corr-1"),
            createObjectBuilder()
                    .add("hearingId", "1b2c3d4e-0000-4000-8000-000000000001")
                    .add("defendantName", "a person")
                    .add("hearingDays", javax.json.Json.createArrayBuilder()
                            .add(createObjectBuilder().add("durationMinutes", 30)))
                    .build());

    @Test
    void compactObfuscatedIsOneLineWithMetadataAndHiddenValues() {
        final String logged = LogFormat.compactObfuscated(envelope);

        assertThat(logged, not(containsString("\n")));
        assertThat(logged, containsString("\"_metadata\""));
        assertThat(logged, containsString(NAME));
        assertThat(logged, containsString("corr-1"));
        assertThat(logged, containsString("\"defendantName\""));
        assertThat(logged, not(containsString("a person")));
        assertThat(logged, containsString("\"hearingDays\":["));
    }

    @Test
    void metadataIsCompactAndHasNoPayload() {
        final String logged = LogFormat.metadata(envelope);

        assertThat(logged, not(containsString("\n")));
        assertThat(logged, containsString("corr-1"));
        assertThat(logged, not(containsString("defendantName")));
    }

    @Test
    void metadataKeepsTheUserButNotTheSession() {
        final JsonEnvelope withSession = envelopeFrom(
                metadataWithRandomUUID(NAME).withUserId("user-1").withSessionId("session-1"),
                createObjectBuilder().build());

        final String logged = LogFormat.metadata(withSession);

        assertThat(logged, containsString("\"user\":\"user-1\""));
        assertThat(logged, not(containsString("session")));
        assertThat(logged, containsString(withSession.metadata().id().toString()));
    }

    @Test
    void compactKeepsShortJsonAsIs() {
        final String json = createObjectBuilder().add("a", 1).build().toString();

        assertThat(LogFormat.compact(createObjectBuilder().add("a", 1).build()), is(json));
    }

    @Test
    void compactCapsLongTextAndSaysHowLongItWas() {
        final String logged = LogFormat.compact("x".repeat(50), 10);

        assertThat(logged, startsWith("xxxxxxxxxx...(truncated"));
        assertThat(logged, endsWith("50 chars)"));
    }

    @Test
    void compactRemovesLineBreaksFromPlainText() {
        assertThat(LogFormat.compact("line1\nline2\r\n"), is("line1 line2  "));
    }

    @Test
    void paramsAreSortedOnOneLine() {
        final Map<String, String> params = new LinkedHashMap<>();
        params.put("ouCode", "B01");
        params.put("hearingId", "h1");

        assertThat(LogFormat.params(params), is("{hearingId=h1, ouCode=B01}"));
    }

    @Test
    void nullsRenderAsNone() {
        assertThat(LogFormat.compactObfuscated(null), is("none"));
        assertThat(LogFormat.metadata(null), is("none"));
        assertThat(LogFormat.compact(null), is("none"));
        assertThat(LogFormat.params(null), is("none"));
    }

    @Test
    void compactRedactsJudiciaryPersonalDataInCourtschedulerResponses() {
        final String response = createObjectBuilder()
                .add("sessions", javax.json.Json.createArrayBuilder().add(createObjectBuilder()
                        .add("courtScheduleId", "cs-1")
                        .add("sessionDate", "2027-01-11")
                        .add("judiciaries", javax.json.Json.createArrayBuilder().add(createObjectBuilder()
                                .add("judiciaryId", "judge-id-1")
                                .add("judiciaryType", "CIRCUIT_JUDGE")
                                .add("titlePrefix", "His Honour")
                                .add("titleJudicialPrefix", "Judge")
                                .add("forenames", "Jo \"JJ\" Example")
                                .add("surname", "Sample")
                                .add("requestedName", "Judge Sample")
                                .add("emailAddress", "jo.sample@example.net")
                                .add("personId", "person-1")))))
                .build()
                .toString();

        final String logged = LogFormat.compact(response, 20_000);

        assertThat(logged, not(containsString("Example")));
        assertThat(logged, not(containsString("Sample")));
        assertThat(logged, not(containsString("His Honour")));
        assertThat(logged, not(containsString("jo.sample@example.net")));
        assertThat(logged, not(containsString("person-1")));
        assertThat(logged, containsString("\"forenames\":\"***\""));
        assertThat(logged, containsString("\"emailAddress\":\"***\""));
        assertThat(logged, containsString("\"judiciaryId\":\"judge-id-1\""));
        assertThat(logged, containsString("\"judiciaryType\":\"CIRCUIT_JUDGE\""));
        assertThat(logged, containsString("\"courtScheduleId\":\"cs-1\""));
        assertThat(logged, containsString("\"sessionDate\":\"2027-01-11\""));
    }

    @Test
    void compactRedactsPrettyPrintedAndNonJsonText() {
        assertThat(LogFormat.compact("{\n  \"surname\" : \"Sample\"\n}"), is("{   \"surname\":\"***\" }"));
        assertThat(LogFormat.compact("no personal data here"), is("no personal data here"));
    }

    @Test
    void redactionStaysLinearOnLargeResponses() {
        final StringBuilder large = new StringBuilder("[");
        for (int i = 0; i < 2_000; i++) {
            large.append("{\"surname\":\"").append("x".repeat(50)).append("\",\"judiciaryId\":\"j").append(i).append("\"},");
        }
        large.append("{}]");

        final String redacted = LogFormat.redactPersonalData(large.toString());

        assertThat(redacted, not(containsString("xxxxx")));
        assertThat(redacted, containsString("\"judiciaryId\":\"j1999\""));
    }
}
