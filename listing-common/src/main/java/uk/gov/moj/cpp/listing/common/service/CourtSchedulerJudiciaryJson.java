package uk.gov.moj.cpp.listing.common.service;

import java.util.Optional;

import javax.json.JsonObject;
import javax.json.JsonValue;

/**
 * Reads a judiciary entry from a courtscheduler response (session, hearing slot or listed hearing).
 *
 * <p>Courtscheduler emits the judiciary reference-data id as {@code judiciaryId}; some builds
 * emitted it as {@code id} instead (SPRDT-1755). Likewise the bench chairman / deputy flags are
 * emitted as {@code isBenchChairman} / {@code isDeputy}, while older payloads used
 * {@code benchChairman} / {@code deputy}. Both spellings are accepted so listing works whichever
 * courtscheduler build it talks to.</p>
 */
public final class CourtSchedulerJudiciaryJson {

    static final String JUDICIARY_ID = "judiciaryId";
    static final String ID = "id";
    static final String IS_BENCH_CHAIRMAN = "isBenchChairman";
    static final String BENCH_CHAIRMAN = "benchChairman";
    static final String IS_DEPUTY = "isDeputy";
    static final String DEPUTY = "deputy";

    private CourtSchedulerJudiciaryJson() {
    }

    /**
     * @return the judiciary reference-data id ({@code judiciaryId}, else {@code id}), or empty when
     * neither is present as a non-blank string.
     */
    public static Optional<String> judiciaryId(final JsonObject judiciary) {
        final Optional<String> judiciaryId = nonBlankString(judiciary, JUDICIARY_ID);
        return judiciaryId.isPresent() ? judiciaryId : nonBlankString(judiciary, ID);
    }

    public static boolean isBenchChairman(final JsonObject judiciary) {
        return flag(judiciary, IS_BENCH_CHAIRMAN, BENCH_CHAIRMAN);
    }

    public static boolean isDeputy(final JsonObject judiciary) {
        return flag(judiciary, IS_DEPUTY, DEPUTY);
    }

    private static boolean flag(final JsonObject judiciary, final String key, final String legacyKey) {
        if (isBoolean(judiciary, key)) {
            return judiciary.getBoolean(key);
        }
        return isBoolean(judiciary, legacyKey) && judiciary.getBoolean(legacyKey);
    }

    private static boolean isBoolean(final JsonObject json, final String key) {
        final JsonValue value = json.get(key);
        return value != null
                && (value.getValueType() == JsonValue.ValueType.TRUE || value.getValueType() == JsonValue.ValueType.FALSE);
    }

    private static Optional<String> nonBlankString(final JsonObject json, final String key) {
        final JsonValue value = json.get(key);
        if (value == null || value.getValueType() != JsonValue.ValueType.STRING) {
            return Optional.empty();
        }
        final String text = json.getString(key);
        return text.isBlank() ? Optional.empty() : Optional.of(text);
    }
}
