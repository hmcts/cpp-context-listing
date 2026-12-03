package uk.gov.moj.cpp.listing.api;

import org.springframework.aop.support.AopUtils;
import org.springframework.core.ResolvableType;
import org.springframework.beans.factory.ObjectProvider;
import jakarta.ws.rs.ext.ExceptionMapper;
import java.util.Locale;
import java.nio.charset.Charset;
import uk.gov.justice.services.messaging.logging.HttpTraceLoggerHelper;
import uk.gov.justice.services.core.mapping.NameToMediaTypeConverter;
import uk.gov.justice.services.core.mapping.MediaType;
import uk.gov.justice.services.core.json.JsonValidationLoggerHelper;
import uk.gov.justice.services.core.json.JsonSchemaValidator;
import uk.gov.justice.services.core.json.JsonSchemaValidationException;
import static uk.gov.justice.services.adapter.rest.parameter.ParameterType.STRING;
import static uk.gov.justice.services.adapter.rest.parameter.ParameterType.NUMERIC;
import static uk.gov.justice.services.adapter.rest.parameter.ParameterType.BOOLEAN;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.lang.String.format;
import static uk.gov.justice.services.adapter.rest.processor.response.ResponseStrategies.ACCEPTED_STATUS_NO_ENTITY_RESPONSE_STRATEGY;
import static uk.gov.justice.services.adapter.rest.processor.response.ResponseStrategies.OK_STATUS_ENVELOPE_PAYLOAD_ENTITY_RESPONSE_STRATEGY;
import static uk.gov.justice.services.core.annotation.ServiceComponentLocation.LOCAL;

import uk.gov.justice.services.adapter.rest.exception.BadRequestException;
import uk.gov.justice.services.adapter.rest.mapper.BadRequestExceptionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapper;
import uk.gov.justice.services.adapter.rest.parameter.ParameterCollectionBuilder;
import uk.gov.justice.services.adapter.rest.parameter.ParameterCollectionBuilderFactory;
import uk.gov.justice.services.adapter.rest.parameter.ParameterType;
import uk.gov.justice.services.adapter.rest.processor.RestProcessor;
import uk.gov.justice.services.core.dispatcher.Dispatcher;
import uk.gov.justice.services.core.dispatcher.DispatcherCache;

import java.io.InputStream;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

import jakarta.json.JsonObject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.jboss.resteasy.specimpl.ResteasyHttpHeaders;
import org.jboss.resteasy.util.CaseInsensitiveMap;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import jakarta.json.Json;
import jakarta.json.JsonReader;
import jakarta.ws.rs.WebApplicationException;
import java.io.ByteArrayInputStream;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.WebUtils;

/**
 * What a generated JAX-RS resource did on WildFly, on Spring MVC — by calling the same, ported framework
 * classes. A legacy resource method was:
 * <pre>
 *   builder.putRequired("allocated", allocated, BOOLEAN); builder.putOptional(...); ...
 *   return restProcessor.process("OkStatusEnvelopePayloadEntityResponseStrategy",
 *           interceptorChainProcessor::process, actionMapper.actionOf("getHearings", "GET", headers),
 *           headers, builder.parameters());
 * </pre>
 * and a controller method here passes exactly those values to {@link #query} / {@link #command}. The
 * generated action mappers are kept (ADR 002), so media type → action is the RAML's, unchanged.
 *
 * <p>Two things differ, both outside the business code:
 * <ul>
 *     <li>the request headers reach the framework as a JAX-RS {@link HttpHeaders} built from the servlet
 *     request (RESTEasy's implementation — WildFly's), and the framework's JAX-RS {@link Response} is
 *     returned as a Spring {@link ResponseEntity} with the same status, headers and bytes;</li>
 *     <li>the interceptor chain is the dispatcher only: access control and audit move to
 *     cp-auth-rules-filter / cp-audit-filter (the auth PR, doc/DESIGN.md D7). <b>Until then these
 *     endpoints are not access-controlled.</b></li>
 * </ul>
 */
@RestControllerAdvice
public class RestAdapter {

    private final RestProcessor restProcessor;
    private final ParameterCollectionBuilderFactory parameterCollectionBuilderFactory;
    private final DispatcherCache dispatcherCache;
    private final BadRequestExceptionMapper badRequestExceptionMapper;
    private final HttpServletRequest request;
    private final JsonSchemaValidator jsonSchemaValidator;
    private final NameToMediaTypeConverter nameToMediaTypeConverter;
    private final JsonValidationLoggerHelper jsonValidationLoggerHelper;
    private final HttpTraceLoggerHelper httpTraceLoggerHelper;
    private final ObjectProvider<ExceptionMapper<?>> exceptionMappers;

    @SuppressWarnings("java:S107")
    public RestAdapter(final RestProcessor restProcessor,
                       final ParameterCollectionBuilderFactory parameterCollectionBuilderFactory,
                       final DispatcherCache dispatcherCache,
                       final BadRequestExceptionMapper badRequestExceptionMapper,
                       final HttpServletRequest request,
                       final JsonSchemaValidator jsonSchemaValidator,
                       final NameToMediaTypeConverter nameToMediaTypeConverter,
                       final JsonValidationLoggerHelper jsonValidationLoggerHelper,
                       final HttpTraceLoggerHelper httpTraceLoggerHelper,
                       final ObjectProvider<ExceptionMapper<?>> exceptionMappers) {
        this.restProcessor = restProcessor;
        this.parameterCollectionBuilderFactory = parameterCollectionBuilderFactory;
        this.dispatcherCache = dispatcherCache;
        this.badRequestExceptionMapper = badRequestExceptionMapper;
        this.request = request;
        this.jsonSchemaValidator = jsonSchemaValidator;
        this.nameToMediaTypeConverter = nameToMediaTypeConverter;
        this.jsonValidationLoggerHelper = jsonValidationLoggerHelper;
        this.httpTraceLoggerHelper = httpTraceLoggerHelper;
        this.exceptionMappers = exceptionMappers;
    }

    /** One request parameter, as the generated resource passed it to {@code putRequired}/{@code putOptional}. */
    public record Param(String name, Object value, ParameterType type, boolean required) {
    }

    public static Param required(final String name, final Object value, final ParameterType type) {
        return new Param(name, value, type, true);
    }

    public static Param optional(final String name, final Object value, final ParameterType type) {
        return new Param(name, value, type, false);
    }

    /** A query resource method: {@code OkStatusEnvelopePayloadEntityResponseStrategy}, dispatched to QUERY_API. */
    public ResponseEntity<Map<String, Object>> query(final String component, final ActionMapper actionMapper,
                                                     final String methodName, final Param... params) {
        return process(OK_STATUS_ENVELOPE_PAYLOAD_ENTITY_RESPONSE_STRATEGY, component, actionMapper, methodName, Optional.empty(), params);
    }

    /** A command resource method: {@code AcceptedStatusNoEntityResponseStrategy}, with the request body. */
    public ResponseEntity<Void> command(final String component, final ActionMapper actionMapper, final String methodName,
                                        final JsonObject body, final Param... params) {
        return process(ACCEPTED_STATUS_NO_ENTITY_RESPONSE_STRATEGY, component, actionMapper, methodName, Optional.ofNullable(body), params);
    }

    private <T> ResponseEntity<T> process(final String responseStrategy, final String component, final ActionMapper actionMapper,
                                          final String methodName, final Optional<JsonObject> initialPayload, final Param... params) {
        final HttpHeaders headers = jaxRsHeaders();
        final ParameterCollectionBuilder parameters = parameterCollectionBuilderFactory.create();
        for (final Param param : params) {
            final String value = param.value() == null ? null : String.valueOf(param.value());
            if (param.required()) {
                parameters.putRequired(param.name(), value, param.type());
            } else {
                parameters.putOptional(param.name(), value, param.type());
            }
        }
        final String action = actionMapper.actionOf(methodName, request.getMethod(), headers);
        final Dispatcher dispatcher = dispatcherCache.dispatcherFor(component, LOCAL);
        final Response response = restProcessor.process(responseStrategy,
                interceptorContext -> Optional.ofNullable(dispatcher.dispatch(interceptorContext.inputEnvelope())),
                action, initialPayload, headers, parameters.parameters());
        return toResponseEntity(response, headers);
    }

    /**
     * The response of a hand-written JAX-RS resource method (they are called unchanged). JAX-RS answered a
     * {@code null} response with 204.
     */
    public <T> ResponseEntity<T> respond(final Response response) {
        if (response == null) {
            return ResponseEntity.noContent().build();
        }
        return toResponseEntity(response, jaxRsHeaders());
    }

    /** The request body as JSON-P parsed it from the bytes sent (what a JAX-RS {@code JsonObject} parameter got). */
    public JsonObject jsonBody() {
        final ContentCachingRequestWrapper cached =
                WebUtils.getNativeRequest(
                        ((ServletRequestAttributes)
                                RequestContextHolder.currentRequestAttributes()).getRequest(),
                        ContentCachingRequestWrapper.class);
        if (cached == null) {
            throw new IllegalStateException("request body not cached: RestAdapter serves /command/* and /query/* only");
        }
        final byte[] body = cached.getContentAsByteArray();
        if (body.length == 0) {
            // JAX-RS could not read an empty entity into the method's JsonObject parameter: 400. (The OpenAPI
            // body is optional only where one of the operation's media types had no entity.)
            throw new BadRequestException("The request body is empty.");
        }
        validateAgainstSchema(body);
        try (JsonReader reader = Json.createReader(new ByteArrayInputStream(body))) {
            return reader.readObject();
        }
    }

    /**
     * The framework's {@code JsonSchemaValidationInterceptor} (a JAX-RS reader interceptor: every JSON request
     * body was validated as it was read): a {@code *+json} body is validated against its media type's schema;
     * a failure is a {@code BadRequestException} with the interceptor's message, which the framework's
     * {@code BadRequestExceptionMapper} turns into 400 {@code {"error": ..., "validationErrors": ...}}.
     */
    private void validateAgainstSchema(final byte[] body) {
        final String contentType = contentType();
        if (contentType == null || !contentType.endsWith("+json")) {
            return;
        }
        final MediaType mediaType = new MediaType(contentType);
        final Charset charset = request.getCharacterEncoding() == null ? UTF_8 : Charset.forName(request.getCharacterEncoding());
        try {
            jsonSchemaValidator.validate(new String(body, charset), nameToMediaTypeConverter.convert(mediaType), Optional.of(mediaType));
        } catch (final JsonSchemaValidationException e) {
            throw new BadRequestException(format("JSON schema validation has failed on %s due to %s ",
                    httpTraceLoggerHelper.toHttpHeaderTrace(headersWithoutUserId()),
                    jsonValidationLoggerHelper.toValidationTrace(e)), e);
        }
    }

    /** As the interceptor's {@code stripUserId}: every header but {@code CJSCPPUID}, first value each. */
    private MultivaluedMap<String, String> headersWithoutUserId() {
        final MultivaluedMap<String, String> headers = new MultivaluedHashMap<>();
        for (final String name : Collections.list(request.getHeaderNames())) {
            if (!"CJSCPPUID".equalsIgnoreCase(name)) {
                headers.putSingle(name, request.getHeader(name));
            }
        }
        return headers;
    }

    /** The request's media type without parameters ({@code type/subtype}), as JAX-RS matched {@code @Consumes}. */
    public String contentType() {
        final String contentType = request.getContentType();
        return contentType == null ? null : contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
    }

    /** A request header, as a JAX-RS {@code @HeaderParam} received it. */
    public String header(final String name) {
        return request.getHeader(name);
    }

    /** The framework's {@code BadRequestExceptionMapper} (400, {@code {"error": ...}}), unchanged. */
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Object> badRequest(final BadRequestException exception) {
        return toResponseEntity(badRequestExceptionMapper.toResponse(exception), jaxRsHeaders());
    }

    /**
     * The JAX-RS exception mappers listing registered on WildFly ({@code listing-command-api/.../mapper}: the
     * four {@code ...ExceptionMapper}s {@code ListingCommandCommonProviders} added) and the framework's, chosen
     * as JAX-RS chose: the mapper whose exception type is the nearest supertype of the thrown one. No mapper:
     * not handled here (Spring's default 500, as an unmapped exception was a 500 on WildFly).
     */
    @ExceptionHandler(Exception.class)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public ResponseEntity<Object> mappedException(final Exception exception) throws Exception {
        ExceptionMapper nearest = null;
        int nearestDistance = Integer.MAX_VALUE;
        for (final ExceptionMapper<?> mapper : (Iterable<ExceptionMapper<?>>) exceptionMappers.orderedStream()::iterator) {
            final Class<?> handled = ResolvableType.forClass(AopUtils.getTargetClass(mapper)).as(ExceptionMapper.class).resolveGeneric(0);
            int distance = 0;
            for (Class<?> type = exception.getClass(); type != null; type = type.getSuperclass(), distance++) {
                if (type.equals(handled) && distance < nearestDistance) {
                    nearest = mapper;
                    nearestDistance = distance;
                }
            }
        }
        if (nearest == null) {
            throw exception;
        }
        return toResponseEntity(nearest.toResponse(exception), jaxRsHeaders());
    }

    /**
     * A required query parameter Spring found missing before the adapter ran: the framework's parameter
     * builder is asked for it, so the 400 is the framework's own ({@code "The required parameter x has no
     * value."}).
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Object> missingParameter(final MissingServletRequestParameterException exception) {
        try {
            parameterCollectionBuilderFactory.create().putRequired(exception.getParameterName(), null, STRING);
        } catch (final BadRequestException frameworkRejection) {
            return badRequest(frameworkRejection);
        }
        throw new IllegalStateException("unreachable: a missing required parameter is always rejected");
    }

    /**
     * A query parameter Spring could not convert to the OpenAPI type (Boolean/Integer): the framework's
     * builder parses the raw value with the RAML type, and its rejection is the 400. Its parsing is close to
     * Spring's; where it would have accepted the value (a decimal for an integer parameter) the 400 stays,
     * with the framework's invalid-value message (breaking.md P2).
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Object> parameterOfWrongType(final MethodArgumentTypeMismatchException exception) {
        final ParameterType type = Boolean.class.equals(exception.getRequiredType()) ? BOOLEAN : NUMERIC;
        final String value = exception.getValue() == null ? null : String.valueOf(exception.getValue());
        try {
            parameterCollectionBuilderFactory.create().putRequired(exception.getName(), value, type);
            parameterCollectionBuilderFactory.create().putRequired(exception.getName(), "not-a-" + type, type);
        } catch (final BadRequestException frameworkRejection) {
            return badRequest(frameworkRejection);
        }
        throw new IllegalStateException("unreachable: the framework rejects a non-" + type + " value");
    }

    /**
     * A JAX-RS {@code WebApplicationException} thrown by listing code (e.g. {@code NotFoundException} from the
     * query view) carries its response; RESTEasy sent exactly that response, and so does this.
     */
    @ExceptionHandler(WebApplicationException.class)
    public ResponseEntity<Object> webApplicationException(final WebApplicationException exception) {
        return toResponseEntity(exception.getResponse(), jaxRsHeaders());
    }

    private HttpHeaders jaxRsHeaders() {
        // case-insensitive, as RESTEasy's own request headers (HTTP header names are; haproxy and HTTP/2 send them lower-case)
        final MultivaluedMap<String, String> headers = new CaseInsensitiveMap<>();
        for (final String name : Collections.list(request.getHeaderNames())) {
            headers.put(name, Collections.list(request.getHeaders(name)));
        }
        return new ResteasyHttpHeaders(headers);
    }

    /**
     * Same status, headers and body. A JSON entity is written as JSON-P writes it (what RESTEasy's JSON-P
     * provider sent), not re-serialised. When the response names no {@code Content-Type}, JAX-RS negotiated
     * it from {@code Accept} against the method's {@code @Produces}; Spring MVC does the same against the
     * OpenAPI operation's {@code produces} (identical lists — contract lock), so it is left to Spring.
     */
    @SuppressWarnings("unchecked")
    private <T> ResponseEntity<T> toResponseEntity(final Response response, final HttpHeaders requestHeaders) {
        final ResponseEntity.BodyBuilder builder = ResponseEntity.status(response.getStatus());
        response.getStringHeaders().forEach((name, values) -> builder.header(name, values.toArray(String[]::new)));
        final Object entity = response.getEntity();
        if (entity == null) {
            return (ResponseEntity<T>) builder.build();
        }
        final Object body = entity instanceof InputStream stream ? new InputStreamResource(stream) : entity.toString();
        return (ResponseEntity<T>) builder.body(body);
    }
}
