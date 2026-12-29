package uk.gov.moj.cpp.listing.common.logging;

import static uk.gov.justice.services.common.converter.JSONObjectValueObfuscator.obfuscated;

import uk.gov.justice.services.messaging.JsonEnvelope;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

import javax.json.Json;
import javax.json.JsonObject;
import javax.json.JsonObjectBuilder;
import javax.json.JsonValue;

/**
 * Renders payloads for logging on a single line.
 *
 * <p>Log Analytics stores every physical line as a separate record, so pretty-printed JSON, which
 * {@code JsonEnvelope.toObfuscatedDebugString()} produces, splits one payload across many records.
 * Everything here is compact JSON with no line breaks.
 *
 * <p>{@link #compact} also redacts personal data. courtscheduler responses embed judiciary details
 * (names, e-mail addresses, titles) in every session, so the string value of any field named in
 * {@link #PERSONAL_DATA_FIELDS} is replaced by {@value #REDACTED} wherever it appears. Ids and
 * types ({@code judiciaryId}, {@code judiciaryType}) are kept, so a session's judiciary can still be
 * traced.
 */
public final class LogFormat {

    /** Large enough for any courtscheduler booking response; caps the bulk search responses. */
    public static final int DEFAULT_MAX_LENGTH = 4000;

    private static final String METADATA = "_metadata";
    private static final String CONTEXT = "context";
    private static final String SESSION = "session";
    private static final String NONE = "none";
    private static final String UNAVAILABLE = "unavailable";

    static final String REDACTED = "***";

    /** Fields whose string values are personal data and must never reach the logs. */
    static final List<String> PERSONAL_DATA_FIELDS = List.of(
            "forenames", "firstName", "middleName", "lastName", "surname", "requestedName",
            "titlePrefix", "titleSuffix", "titleJudicialPrefix", "titleJudicialPrefixWelsh",
            "emailAddress", "email", "personId", "dateOfBirth");

    /**
     * {@code "field": "value"} for a personal data field; the value may contain escaped quotes. The
     * possessive quantifiers keep matching linear on large responses.
     */
    private static final Pattern PERSONAL_DATA = Pattern.compile(
            "\"(" + String.join("|", PERSONAL_DATA_FIELDS) + ")\"\\s*+:\\s*+\"[^\"\\\\]*+(?:\\\\.[^\"\\\\]*+)*+\"");

    private LogFormat() {
    }

    /**
     * One-line replacement for {@code JsonEnvelope.toObfuscatedDebugString()}: the same obfuscated
     * payload plus metadata, without pretty-printing.
     */
    public static String compactObfuscated(final JsonEnvelope envelope) {
        if (envelope == null) {
            return NONE;
        }
        try {
            final JsonObjectBuilder builder = Json.createObjectBuilder();
            if (envelope.metadata() != null) {
                builder.add(METADATA, envelope.metadata().asJsonObject());
            }
            final JsonValue payload = envelope.payload();
            if (payload != null && payload.getValueType() == JsonValue.ValueType.OBJECT) {
                ((JsonObject) obfuscated(payload)).forEach(builder::add);
            }
            return builder.build().toString();
        } catch (RuntimeException e) {
            // never let a log line fail the request it describes
            return UNAVAILABLE;
        }
    }

    /**
     * Compact metadata of an envelope: id, name, correlation, user, causation and stream. The session id is
     * left out: it identifies a user's login session and adds nothing to following a request.
     */
    public static String metadata(final JsonEnvelope envelope) {
        if (envelope == null || envelope.metadata() == null) {
            return NONE;
        }
        try {
            return withoutSession(envelope.metadata().asJsonObject()).toString();
        } catch (RuntimeException e) {
            return UNAVAILABLE;
        }
    }

    private static JsonObject withoutSession(final JsonObject metadata) {
        final JsonValue context = metadata.get(CONTEXT);
        if (!(context instanceof JsonObject contextObject) || !contextObject.containsKey(SESSION)) {
            return metadata;
        }
        final JsonObjectBuilder contextWithoutSession = Json.createObjectBuilder(contextObject).remove(SESSION);
        return Json.createObjectBuilder(metadata).add(CONTEXT, contextWithoutSession).build();
    }

    /**
     * Compact JSON with personal data redacted, capped at {@link #DEFAULT_MAX_LENGTH} characters.
     */
    public static String compact(final Object json) {
        return compact(json, DEFAULT_MAX_LENGTH);
    }

    /**
     * Compact JSON, or {@code toString()} for anything else, with personal data redacted and capped at
     * {@code maxLength} characters.
     */
    public static String compact(final Object json, final int maxLength) {
        if (json == null) {
            return NONE;
        }
        try {
            return truncate(redactPersonalData(json.toString()), maxLength);
        } catch (RuntimeException e) {
            return UNAVAILABLE;
        }
    }

    /**
     * Replaces the string value of every {@link #PERSONAL_DATA_FIELDS personal data field} with
     * {@value #REDACTED}.
     */
    static String redactPersonalData(final String json) {
        return PERSONAL_DATA.matcher(json).replaceAll("\"$1\":\"" + REDACTED + "\"");
    }

    /**
     * Query parameters as one sorted {@code {k=v, ..}} string instead of a log line per parameter.
     */
    public static String params(final Map<String, String> params) {
        return params == null ? NONE : new TreeMap<>(params).toString();
    }

    static String truncate(final String text, final int maxLength) {
        final String singleLine = text.replace('\r', ' ').replace('\n', ' ');
        if (singleLine.length() <= maxLength) {
            return singleLine;
        }
        return singleLine.substring(0, maxLength) + "...(truncated, " + singleLine.length() + " chars)";
    }
}
