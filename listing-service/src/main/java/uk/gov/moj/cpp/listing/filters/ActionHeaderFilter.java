package uk.gov.moj.cpp.listing.filters;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import org.yaml.snakeyaml.Yaml;

/**
 * Gives cp-auth-rules-filter the <b>framework's</b> action name. On WildFly the framework derived the action
 * from the RAML {@code (mapping)} of the request's media type, and the Drools rules match that name. The
 * filter resolves its action from the vendor token of {@code Content-Type}, else of {@code Accept}, else from
 * a {@code CPP-ACTION} header (cp-auth-rules-filter 1.0.10 {@code RequestActionResolver}) — and the vendor token
 * differs from the action for 11 listing media types ({@code next-hearings-v2} is
 * {@code listing.list-next-hearings-v2}), and is the same token ({@code listing.search.hearings}) for seven
 * different query actions with their own rules.
 * <p>So, for the API paths: the action is looked up in the contract-locked spec's {@code x-cpp-action} (= the
 * RAML mapping, checked by tools/contract/ContractTools.java) for the operation's path and method and the request's
 * {@code Content-Type} (body) or {@code Accept} (no body); the authz filter is shown the request with that
 * action as {@code CPP-ACTION} and <b>without</b> {@code Content-Type}/{@code Accept} (so it decides on the
 * framework's action); {@link AfterAuthz}, right after it, hands everything downstream the request as sent
 * (plus {@code CPP-ACTION}). A client-sent {@code CPP-ACTION} is always replaced or removed — the framework
 * never let a client choose its action, so neither may a header choose a laxer rule.
 * <p>A request whose path and method match an operation but whose {@code Content-Type} (body) or {@code Accept}
 * (no body) names none of its media types is answered here, before access control and with an empty body, as
 * RESTEasy answered it on WildFly: 415 or 406 (tools/it/compare-error-bodies.sh). A missing header, or an
 * {@code Accept} with a wildcard, is left to the rest of the chain, as before.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)   // after TracingFilter, before the authz filter (+30)
public class ActionHeaderFilter extends OncePerRequestFilter {

    static final String ACTION_HEADER = "CPP-ACTION";
    private static final String DOWNSTREAM_REQUEST = ActionHeaderFilter.class.getName() + ".downstream";
    private static final String SPEC = "openapi/listing-api.openapi.yml";
    /** the path as the authz filter reads it (within the context path; the servlet path is empty under MockMvc) */
    private static final UrlPathHelper PATHS = new UrlPathHelper();

    private record Operation(String method, PathPattern path, Map<String, String> actionByMediaType, boolean hasBody) {
    }

    private final List<Operation> operations;

    public ActionHeaderFilter() {
        this.operations = loadOperations();
    }

    @Override
    protected boolean shouldNotFilter(final HttpServletRequest request) {
        final String path = PATHS.getPathWithinApplication(request);
        return !(path.startsWith("/command/") || path.startsWith("/query/"));
    }

    @Override
    protected void doFilterInternal(final HttpServletRequest request, final HttpServletResponse response,
                                    final FilterChain chain) throws ServletException, IOException {
        final Optional<String> action = actionOf(request);
        if (action.isEmpty()) {
            final Optional<Integer> refusal = unsupportedMediaTypeStatus(request);
            if (refusal.isPresent()) {
                response.setStatus(refusal.get());
                return;
            }
        }
        final ActionHeaderRequest downstream = new ActionHeaderRequest(request, action.orElse(null));
        request.setAttribute(DOWNSTREAM_REQUEST, downstream);
        chain.doFilter(action.isPresent() ? new AuthzView(downstream) : downstream, response);
    }

    /** Right after the authz filter (+30): the rest of the chain gets the request as sent, not the authz view. */
    @Component
    @Order(Ordered.HIGHEST_PRECEDENCE + 31)
    public static class AfterAuthz extends OncePerRequestFilter {

        @Override
        protected void doFilterInternal(final HttpServletRequest request, final HttpServletResponse response,
                                        final FilterChain chain) throws ServletException, IOException {
            final Object downstream = request.getAttribute(DOWNSTREAM_REQUEST);
            chain.doFilter(downstream instanceof HttpServletRequest original ? original : request, response);
        }
    }

    Optional<String> actionOf(final HttpServletRequest request) {
        final PathContainer path = PathContainer.parsePath(PATHS.getPathWithinApplication(request));
        // most specific path first, as Spring MVC matches (/hearings/download-hearing-csv-report before
        // /hearings/{hearingId}); a matching path without an action for the media type does not stop the search
        for (final Operation operation : operations) {
            if (operation.method().equalsIgnoreCase(request.getMethod()) && operation.path().matches(path)) {
                final Optional<String> action = mediaTypesOf(request, operation.hasBody()).stream()
                        .map(operation.actionByMediaType()::get)
                        .filter(found -> found != null)
                        .findFirst();
                if (action.isPresent()) {
                    return action;
                }
            }
        }
        return Optional.empty();
    }

    /**
     * 415 or 406 when operations match the path and method and the request names media types, none of them a
     * wildcard and none of them one of those operations'.
     */
    Optional<Integer> unsupportedMediaTypeStatus(final HttpServletRequest request) {
        final PathContainer path = PathContainer.parsePath(PATHS.getPathWithinApplication(request));
        final List<Operation> matching = operations.stream()
                .filter(operation -> operation.method().equalsIgnoreCase(request.getMethod()) && operation.path().matches(path))
                .toList();
        if (matching.isEmpty()) {
            return Optional.empty();
        }
        final boolean hasBody = matching.get(0).hasBody();
        final List<String> requested = mediaTypesOf(request, hasBody);
        if (requested.isEmpty() || requested.stream().anyMatch(mediaType -> mediaType.contains("*"))) {
            return Optional.empty();
        }
        final boolean known = matching.stream().anyMatch(operation -> requested.stream().anyMatch(operation.actionByMediaType()::containsKey));
        if (known) {
            return Optional.empty();
        }
        return Optional.of(hasBody ? HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE : HttpServletResponse.SC_NOT_ACCEPTABLE);
    }

    private static List<String> mediaTypesOf(final HttpServletRequest request, final boolean hasBody) {
        final String header = request.getHeader(hasBody ? "Content-Type" : "Accept");
        if (header == null) {
            return List.of();
        }
        try {
            return MediaType.parseMediaTypes(header).stream()
                    .map(mediaType -> (mediaType.getType() + "/" + mediaType.getSubtype()).toLowerCase(Locale.ROOT))
                    .toList();
        } catch (final IllegalArgumentException invalid) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private static List<Operation> loadOperations() {
        final List<Operation> operations = new ArrayList<>();
        try (InputStream in = new ClassPathResource(SPEC).getInputStream()) {
            final Map<String, Object> spec = new Yaml().load(in);
            final PathPatternParser parser = new PathPatternParser();
            ((Map<String, Map<String, Object>>) spec.get("paths")).forEach((path, methods) -> methods.forEach((method, value) -> {
                final Map<String, Object> operation = (Map<String, Object>) value;
                final Map<String, String> actions = new LinkedHashMap<>();
                final Map<String, Object> requestBody = (Map<String, Object>) operation.get("requestBody");
                if (requestBody != null) {
                    collectActions((Map<String, Object>) requestBody.get("content"), actions);
                } else {
                    ((Map<String, Map<String, Object>>) operation.getOrDefault("responses", Map.of())).values()
                            .forEach(response -> collectActions((Map<String, Object>) response.get("content"), actions));
                }
                operations.add(new Operation(method, parser.parse(path), actions, requestBody != null));
            }));
        } catch (final IOException e) {
            throw new IllegalStateException("cannot read " + SPEC, e);
        }
        operations.sort(Comparator.comparing(Operation::path, PathPattern.SPECIFICITY_COMPARATOR));
        return operations;
    }

    @SuppressWarnings("unchecked")
    private static void collectActions(final Map<String, Object> content, final Map<String, String> actions) {
        if (content != null) {
            content.forEach((mediaType, entry) -> {
                final Object action = ((Map<String, Object>) entry).get("x-cpp-action");
                if (action != null) {
                    actions.putIfAbsent(mediaType.toLowerCase(Locale.ROOT), (String) action);
                }
            });
        }
    }

    /** What the authz filter sees: no {@code Content-Type}/{@code Accept}, so it takes {@code CPP-ACTION}. */
    private static final class AuthzView extends HttpServletRequestWrapper {

        private static final List<String> HIDDEN = List.of("Content-Type", "Accept");

        AuthzView(final HttpServletRequest request) {
            super(request);
        }

        private static boolean hidden(final String name) {
            return HIDDEN.stream().anyMatch(header -> header.equalsIgnoreCase(name));
        }

        @Override
        public String getContentType() {
            return null;
        }

        @Override
        public String getHeader(final String name) {
            return hidden(name) ? null : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(final String name) {
            return hidden(name) ? Collections.emptyEnumeration() : super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            return Collections.enumeration(Collections.list(super.getHeaderNames()).stream().filter(name -> !hidden(name)).toList());
        }
    }

    /** The request with {@code CPP-ACTION} set to the framework's action, or removed when there is none. */
    private static final class ActionHeaderRequest extends HttpServletRequestWrapper {

        private final String action;

        ActionHeaderRequest(final HttpServletRequest request, final String action) {
            super(request);
            this.action = action;
        }

        @Override
        public String getHeader(final String name) {
            return ACTION_HEADER.equalsIgnoreCase(name) ? action : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(final String name) {
            if (ACTION_HEADER.equalsIgnoreCase(name)) {
                return Collections.enumeration(action == null ? List.of() : List.of(action));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            final List<String> names = new ArrayList<>();
            for (final String name : Collections.list(super.getHeaderNames())) {
                if (!ACTION_HEADER.equalsIgnoreCase(name)) {
                    names.add(name);
                }
            }
            if (action != null) {
                names.add(ACTION_HEADER);
            }
            return Collections.enumeration(names);
        }
    }
}
