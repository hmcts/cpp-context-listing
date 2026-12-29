package uk.gov.moj.cpp.listing.common.logging;

import static java.util.Optional.empty;
import static java.util.Optional.ofNullable;

import uk.gov.justice.services.messaging.Metadata;

import java.io.StringReader;
import java.util.Optional;

import javax.json.Json;
import javax.json.JsonObject;
import javax.json.JsonReader;
import javax.json.JsonValue;

import org.slf4j.MDC;

/**
 * Identifiers of the request this thread is currently handling, read from the logging context.
 *
 * <p>The framework puts the incoming request's metadata into the MDC under {@code frameworkRequestData}
 * before any handler runs: its REST adapter for a command or query and its JMS adapter for an event. Both
 * write {@code {"metadata":{"id":..,"correlation":{"client":..},..},..}}, so the identifiers can be read
 * here without passing {@code Metadata} through every service. Anything missing or unreadable yields
 * {@code Optional.empty()}: losing a correlation id must never fail the request.
 *
 * <p>On REST the framework sets {@code metadata.id} there only when the caller sends {@code CPPID}, which
 * the UI does not. So the command API records the envelope it is handling with {@link #handling(Metadata)}:
 * its id and client correlation id then take precedence. Whoever calls {@code handling} must call
 * {@link #clear()} in a {@code finally} block: the framework's REST response filter does not run when a
 * request fails with an unmapped exception, so it cannot be relied on to clear the MDC.
 */
public final class RequestCorrelation {

    static final String FRAMEWORK_REQUEST_DATA = "frameworkRequestData";
    static final String HANDLING_REQUEST_ID = "listingRequestId";
    static final String HANDLING_CLIENT_CORRELATION_ID = "listingClientCorrelationId";
    private static final String METADATA = "metadata";
    private static final String ID = "id";
    private static final String CORRELATION = "correlation";
    private static final String CLIENT = "client";

    private static final RequestCorrelation NONE = new RequestCorrelation(empty(), empty());

    private final Optional<String> clientCorrelationId;
    private final Optional<String> requestId;

    private RequestCorrelation(final Optional<String> clientCorrelationId, final Optional<String> requestId) {
        this.clientCorrelationId = clientCorrelationId;
        this.requestId = requestId;
    }

    /**
     * @return the identifiers of the request the current thread is handling.
     */
    public static RequestCorrelation current() {
        final Optional<String> handlingId = nonBlank(MDC.get(HANDLING_REQUEST_ID));
        if (handlingId.isPresent()) {
            return new RequestCorrelation(nonBlank(MDC.get(HANDLING_CLIENT_CORRELATION_ID)), handlingId);
        }
        return fromRequestData(MDC.get(FRAMEWORK_REQUEST_DATA));
    }

    /**
     * Records the envelope this thread is now handling, so outbound calls carry its id as
     * {@code CPPCAUSATION} and its client correlation id as {@code CPPCLIENTCORRELATIONID}.
     */
    public static void handling(final Metadata metadata) {
        clear();
        if (metadata == null || metadata.id() == null) {
            return;
        }
        MDC.put(HANDLING_REQUEST_ID, metadata.id().toString());
        metadata.clientCorrelationId()
                .flatMap(RequestCorrelation::nonBlank)
                .ifPresent(clientCorrelationId -> MDC.put(HANDLING_CLIENT_CORRELATION_ID, clientCorrelationId));
    }

    /**
     * Forgets the envelope recorded by {@link #handling(Metadata)}, leaving the framework's request data.
     */
    public static void clear() {
        MDC.remove(HANDLING_REQUEST_ID);
        MDC.remove(HANDLING_CLIENT_CORRELATION_ID);
    }

    private static Optional<String> nonBlank(final String text) {
        return ofNullable(text).filter(value -> !value.isBlank());
    }

    static RequestCorrelation fromRequestData(final String requestData) {
        if (requestData == null || requestData.isBlank()) {
            return NONE;
        }
        try (JsonReader reader = Json.createReader(new StringReader(requestData))) {
            return object(reader.readObject(), METADATA)
                    .map(metadata -> new RequestCorrelation(
                            object(metadata, CORRELATION).flatMap(correlation -> string(correlation, CLIENT)),
                            string(metadata, ID)))
                    .orElse(NONE);
        } catch (RuntimeException e) {
            return NONE;
        }
    }

    /**
     * @return the client correlation id the caller supplied ({@code CPPCLIENTCORRELATIONID}).
     */
    public Optional<String> clientCorrelationId() {
        return clientCorrelationId;
    }

    /**
     * @return the id of the request or event being handled, which causes any outbound call made now.
     */
    public Optional<String> requestId() {
        return requestId;
    }

    private static Optional<JsonObject> object(final JsonObject parent, final String key) {
        final JsonValue value = parent.get(key);
        return value instanceof JsonObject jsonObject ? Optional.of(jsonObject) : empty();
    }

    private static Optional<String> string(final JsonObject parent, final String key) {
        final JsonValue value = parent.get(key);
        return value != null && value.getValueType() == JsonValue.ValueType.STRING
                ? ofNullable(parent.getString(key)).filter(text -> !text.isBlank())
                : empty();
    }
}
