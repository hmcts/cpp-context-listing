package uk.gov.moj.cpp.listing.common.service;

import java.util.Optional;

import javax.json.JsonObject;
import javax.json.JsonValue;

public final class CourtSchedulerJudiciaryJson {

    static final String JUDICIARY_ID = "judiciaryId";
    static final String IS_BENCH_CHAIRMAN = "isBenchChairman";
    static final String BENCH_CHAIRMAN = "benchChairman";
    static final String IS_DEPUTY = "isDeputy";
    static final String DEPUTY = "deputy";

    private CourtSchedulerJudiciaryJson() {
    }

    public static Optional<String> judiciaryId(final JsonObject judiciary) {
        return nonBlankString(judiciary, JUDICIARY_ID);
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
