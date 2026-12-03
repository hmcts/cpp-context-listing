package uk.gov.moj.cpp.listing.config;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import uk.gov.justice.services.core.mapping.SchemaIdMappingCache;
import uk.gov.justice.services.core.mapping.MediaTypes;
import uk.gov.justice.services.core.mapping.MediaTypeToSchemaIdMapper;
import uk.gov.justice.services.core.mapping.ActionNameToMediaTypesMapper;
import static uk.gov.justice.services.core.annotation.ServiceComponentLocation.componentLocationFrom;

import uk.gov.justice.domain.annotation.Event;
import uk.gov.justice.services.common.annotation.ComponentNameExtractor;
import uk.gov.justice.services.clients.core.DefaultRestClientHelper;
import uk.gov.justice.services.clients.core.DefaultRestClientProcessor;
import uk.gov.justice.services.clients.core.EndpointDefinition;
import uk.gov.justice.services.clients.core.RestClientHelper;
import uk.gov.justice.services.clients.core.RestClientProcessor;
import uk.gov.justice.services.clients.core.webclient.BaseUriFactory;
import uk.gov.justice.services.clients.core.webclient.ContextMatcher;
import uk.gov.justice.services.clients.core.webclient.MockServerPortProvider;
import uk.gov.justice.services.clients.core.webclient.WebTargetFactoryFactory;
import uk.gov.justice.services.common.configuration.ServiceContextNameProvider;
import uk.gov.justice.services.common.converter.ObjectToJsonValueConverter;
import uk.gov.justice.services.core.annotation.CustomServiceComponent;
import uk.gov.justice.services.core.annotation.FrameworkComponent;
import uk.gov.justice.services.core.annotation.ServiceComponent;
import uk.gov.justice.services.core.dispatcher.DispatcherCache;
import uk.gov.justice.services.core.dispatcher.DispatcherConfiguration;
import uk.gov.justice.services.core.dispatcher.DispatcherDelegate;
import uk.gov.justice.services.core.dispatcher.DispatcherFactory;
import uk.gov.justice.services.core.dispatcher.EnvelopePayloadTypeConverter;
import uk.gov.justice.services.core.dispatcher.JsonEnvelopeRepacker;
import uk.gov.justice.services.core.dispatcher.SystemUserProvider;
import uk.gov.justice.services.core.dispatcher.SystemUserUtil;
import uk.gov.justice.services.core.envelope.EnvelopeInspector;
import uk.gov.justice.services.core.envelope.EnvelopeValidationExceptionHandler;
import uk.gov.justice.services.core.envelope.MediaTypeProvider;
import uk.gov.justice.services.core.enveloper.DefaultEnveloper;
import uk.gov.justice.services.core.enveloper.Enveloper;
import uk.gov.justice.services.core.extension.EventFoundEvent;
import uk.gov.justice.services.core.featurecontrol.FeatureControlAnnotationFinder;
import uk.gov.justice.services.core.handler.registry.HandlerRegistryCache;
import uk.gov.justice.services.core.json.JsonSchemaValidator;
import uk.gov.justice.services.core.mapping.MediaTypesMappingCache;
import uk.gov.justice.services.core.mapping.NameToMediaTypeConverter;
import uk.gov.justice.services.core.producers.EnvelopeValidatorFactory;
import uk.gov.justice.services.core.producers.RequestResponseEnvelopeValidatorFactory;
import uk.gov.justice.services.core.requester.Requester;
import uk.gov.justice.services.core.sender.Sender;
import uk.gov.justice.services.messaging.DefaultJsonObjectEnvelopeConverter;
import uk.gov.justice.services.messaging.JsonObjectEnvelopeConverter;
import uk.gov.justice.services.messaging.logging.DefaultTraceLogger;
import uk.gov.justice.services.messaging.logging.HttpTraceLoggerHelper;
import uk.gov.justice.services.messaging.logging.TraceLogger;
import uk.gov.justice.services.common.rest.ServerPortProvider;
import uk.gov.justice.services.common.util.Clock;

import java.util.Optional;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.InjectionPoint;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Scope;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.util.ClassUtils;
import jakarta.inject.Inject;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.util.Set;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.beans.factory.config.DependencyDescriptor;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.Ordered;
import org.springframework.web.filter.UrlHandlerFilter;
import org.springframework.context.annotation.AnnotationScopeMetadataResolver;
import org.springframework.context.annotation.ContextAnnotationAutowireCandidateResolver;
import org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator;
import org.springframework.context.annotation.ScopeMetadata;
import org.springframework.core.type.ClassMetadata;
import org.springframework.core.type.classreading.MetadataReader;
import org.springframework.core.type.classreading.MetadataReaderFactory;
import org.springframework.core.type.filter.TypeFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import uk.gov.justice.services.adapter.rest.envelope.RestEnvelopeBuilderFactory;
import uk.gov.justice.services.adapter.rest.mapper.BadRequestExceptionMapper;
import uk.gov.justice.services.adapter.rest.mapping.ActionMapperHelper;
import uk.gov.justice.services.adapter.rest.mapping.BasicActionMapperHelper;
import uk.gov.justice.services.adapter.rest.multipart.FileInputDetailsFactory;
import uk.gov.justice.services.adapter.rest.parameter.ParameterCollectionBuilderFactory;
import uk.gov.justice.services.adapter.rest.parameter.ValidParameterCollectionBuilderFactory;
import uk.gov.justice.services.adapter.rest.processor.DefaultRestProcessor;
import uk.gov.justice.services.adapter.rest.processor.ResponseStrategyCache;
import uk.gov.justice.services.adapter.rest.processor.RestProcessor;
import uk.gov.justice.services.adapter.rest.processor.response.AcceptedStatusEnvelopeEntityResponseStrategy;
import uk.gov.justice.services.adapter.rest.processor.response.AcceptedStatusNoEntityResponseStrategy;
import uk.gov.justice.services.adapter.rest.processor.response.OkStatusEnvelopeEntityResponseStrategy;
import uk.gov.justice.services.adapter.rest.processor.response.OkStatusEnvelopePayloadEntityResponseStrategy;
import uk.gov.justice.services.adapter.rest.processor.response.ResponseStrategies;
import uk.gov.justice.services.adapter.rest.processor.response.ResponseStrategy;
import uk.gov.justice.services.adapter.rest.processor.response.ResponseStrategyHelper;
import uk.gov.justice.services.common.converter.ListToJsonArrayConverter;
import uk.gov.justice.services.core.aggregate.AggregateService;
import org.springframework.jdbc.core.JdbcTemplate;
import uk.gov.justice.services.messaging.jms.JmsEnvelopeSender;
import uk.gov.moj.cpp.listing.persistence.repository.NotesRepository;
import uk.gov.moj.cpp.listing.persistence.repository.HearingRepository;
import uk.gov.hmcts.cp.eventstore.relay.OutboxWriter;
import uk.gov.hmcts.cp.eventstore.relay.RelaySettings;
import uk.gov.moj.cpp.listing.aggregate.ViewStoreEventSource;
import uk.gov.moj.cpp.listing.aggregate.ViewStoreAggregateService;
import uk.gov.moj.cpp.listing.aggregate.ViewstoreSupplementProjector;
import uk.gov.justice.services.core.annotation.ServiceComponentLocation;
import uk.gov.justice.services.core.dispatcher.Dispatcher;
import uk.gov.justice.services.core.interceptor.InterceptorChainProcessor;
import uk.gov.justice.services.core.json.DefaultJsonValidationLoggerHelper;
import uk.gov.justice.services.core.json.JsonValidationLoggerHelper;
import uk.gov.justice.services.core.mapping.DefaultNameToMediaTypeConverter;
import uk.gov.justice.services.core.mapping.MediaType;
import uk.gov.justice.services.eventsourcing.source.core.EventSource;
import uk.gov.justice.services.messaging.Envelope;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.logging.DefaultHttpTraceLoggerHelper;

/**
 * What the Justice framework's CDI glue did on WildFly, done with Spring — and nothing else. The framework
 * classes themselves are the ported originals (listing-domain-common, {@code ...domain.framework.*}); this
 * class only creates them and plays the part of the CDI pieces that were not ported:
 * <ul>
 *     <li>{@code ServiceComponentScanner} + {@code ServiceComponentObserver}: every bean whose class is a
 *     {@code @ServiceComponent} / {@code @FrameworkComponent} / {@code @CustomServiceComponent} is registered
 *     with the dispatcher for its component and location ({@link #registerServiceComponents}); its
 *     {@code @Event} scan feeds the enveloper's event registry ({@link #enveloper});</li>
 *     <li>{@code RequesterProducer} / {@code SenderProducer}: a {@link Requester} / {@link Sender} per
 *     injection point, routed by the injection point exactly as before ({@link #requester},
 *     {@link #sender});</li>
 *     <li>the CDI {@code Logger} producer ({@link #logger});</li>
 *     <li>configuration that came from JNDI: same keys, Spring properties.</li>
 * </ul>
 * <li>CDI {@code bean-discovery-mode="all"}: every listing class that CDI would have treated as a bean
 *     (concrete, with a no-arg or {@code @Inject} constructor) is one here too, in CDI's default scope
 *     ({@code @Dependent} = Spring prototype: a new instance per injection point, created only when
 *     injected) — {@link CdiManagedBeanFilter}, {@link CdiDependentScopeResolver}.</li>
 * <li>CDI client proxies: a former {@code @ApplicationScoped} bean ({@code @Component} by the migration
 *     rule) is created on first use, not at startup — injected through a lazy-resolution proxy
 *     ({@link #cdiNormalScopedBeansAreCreatedOnFirstUse}). Without this, {@code ReferenceDataCache}'s
 *     {@code @PostConstruct} would call referencedata while the application starts.</li>
 * Not wired yet (doc/DESIGN.md §13): JMS (so a {@code Sender} has no remote handler to reach yet), the
 * event store, and JSON-schema validation of sent envelopes.
 */
@Configuration
@ComponentScan(
        basePackages = {"uk.gov.moj.cpp.listing", "uk.gov.justice.api"},
        useDefaultFilters = true,
        // CDI resolved beans by type; several listing classes share a simple name in different packages
        nameGenerator = FullyQualifiedAnnotationBeanNameGenerator.class,
        scopeResolver = FrameworkRuntimeConfiguration.CdiDependentScopeResolver.class,
        includeFilters = {
                @ComponentScan.Filter(type = FilterType.ANNOTATION,
                        classes = {ServiceComponent.class, FrameworkComponent.class, CustomServiceComponent.class}),
                @ComponentScan.Filter(type = FilterType.CUSTOM, classes = FrameworkRuntimeConfiguration.CdiManagedBeanFilter.class)},
        // the ported framework classes (framework/cp-framework-compat, original packages) are outside the scanned
        // packages and are created explicitly below
        excludeFilters = @ComponentScan.Filter(type = FilterType.REGEX, pattern = "uk\\.gov\\.justice\\.services\\..*"))
public class FrameworkRuntimeConfiguration {

    private static final Logger LOGGER = LoggerFactory.getLogger(FrameworkRuntimeConfiguration.class);

    /**
     * Where {@code @Event} classes live: the generated event POJOs ({@code uk.gov.justice.*}, and other
     * contexts' events generated into listing, e.g. {@code uk.gov.moj.cpp.hearing.json.schema.event}) and
     * listing's own. CDI saw every class in every bean archive.
     */
    private static final String[] EVENT_PACKAGES = {"uk.gov"};

    // ---- enveloping -----------------------------------------------------------------------------------

    @Bean
    public Enveloper enveloper(final Clock clock, final ObjectToJsonValueConverter objectToJsonValueConverter) {
        final DefaultEnveloper enveloper = new DefaultEnveloper(clock, objectToJsonValueConverter);
        final ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
            @Override
            protected boolean isCandidateComponent(final AnnotatedBeanDefinition definition) {
                return true;   // nested and abstract classes too: CDI's ProcessAnnotatedType saw every type
            }
        };
        scanner.addIncludeFilter(new AnnotationTypeFilter(Event.class, false));   // on the class itself, as CDI saw it
        int registered = 0;
        for (final String eventPackage : EVENT_PACKAGES) {
            for (final BeanDefinition candidate : scanner.findCandidateComponents(eventPackage)) {
                final Class<?> eventClass = ClassUtils.resolveClassName(candidate.getBeanClassName(), getClass().getClassLoader());
                if (!eventClass.isAnnotationPresent(Event.class)) {
                    continue;
                }
                enveloper.register(new EventFoundEvent(eventClass, eventClass.getAnnotation(Event.class).value()));
                registered++;
            }
        }
        LOGGER.info("Registered {} @Event classes with the enveloper", registered);
        return enveloper;
    }

    @Bean
    @Scope("prototype")
    public ListToJsonArrayConverter<?> listToJsonArrayConverter() {
        return new ListToJsonArrayConverter<>();
    }

    @Bean
    public JsonObjectEnvelopeConverter jsonObjectEnvelopeConverter() {
        return new DefaultJsonObjectEnvelopeConverter();
    }

    @Bean
    public TraceLogger traceLogger() {
        return new DefaultTraceLogger();
    }

    @Bean
    public HttpTraceLoggerHelper httpTraceLoggerHelper() {
        return new DefaultHttpTraceLoggerHelper();
    }

    /** The framework's CDI producer gave every injected {@code Logger} its declaring class's logger. */
    @Bean
    @Scope("prototype")
    public Logger logger(final InjectionPoint injectionPoint) {
        return LoggerFactory.getLogger(injectionPoint.getMember().getDeclaringClass());
    }

    // ---- dispatcher -------------------------------------------------------------------------------------

    @Bean
    public FeatureControlAnnotationFinder featureControlAnnotationFinder() {
        return new FeatureControlAnnotationFinder();
    }

    @Bean
    public HandlerRegistryCache handlerRegistryCache(final FeatureControlAnnotationFinder featureControlAnnotationFinder) {
        return new HandlerRegistryCache(featureControlAnnotationFinder);
    }

    @Bean
    public EnvelopePayloadTypeConverter envelopePayloadTypeConverter(final ObjectMapper objectMapper) {
        return new EnvelopePayloadTypeConverter(objectMapper);
    }

    @Bean
    public JsonEnvelopeRepacker jsonEnvelopeRepacker() {
        return new JsonEnvelopeRepacker();
    }

    @Bean
    public DispatcherFactory dispatcherFactory(final EnvelopePayloadTypeConverter envelopePayloadTypeConverter,
                                               final JsonEnvelopeRepacker jsonEnvelopeRepacker,
                                               final HandlerRegistryCache handlerRegistryCache) {
        return new DispatcherFactory(envelopePayloadTypeConverter, jsonEnvelopeRepacker, handlerRegistryCache);
    }

    @Bean
    public ComponentNameExtractor componentNameExtractor() {
        return new ComponentNameExtractor();
    }

    @Bean
    public DispatcherCache dispatcherCache(final DispatcherFactory dispatcherFactory, final ComponentNameExtractor componentNameExtractor) {
        return new DispatcherCache(dispatcherFactory, componentNameExtractor);
    }

    @Bean
    public SystemUserUtil systemUserUtil() {
        return new SystemUserUtil();
    }

    /**
     * The context system user ({@code requestAsAdmin}, {@code sendAsAdmin}, document generation). On WildFly
     * the CPP platform looked it up; as courtscheduler and cp-court-list-publishing-service do, it is now
     * configured: {@code listing.system-user-id} (env {@code LISTING_SYSTEM_USER_ID}).
     */
    @Bean
    public SystemUserProvider systemUserProvider(@Value("${listing.system-user-id:}") final String systemUserId) {
        final Optional<UUID> id = systemUserId.isBlank() ? Optional.empty() : Optional.of(UUID.fromString(systemUserId.trim()));
        return () -> id;
    }

    @Bean
    public DispatcherConfiguration dispatcherConfiguration() {
        return new DispatcherConfiguration();
    }

    @Bean
    public NameToMediaTypeConverter nameToMediaTypeConverter() {
        return new DefaultNameToMediaTypeConverter();
    }

    /**
     * Action → request/response media types, from the generated {@code *ActionNameToMediaTypesMapper}s (kept,
     * ADR 002) — the framework's {@code DefaultMediaTypesMappingCache}, filled from those beans instead of a
     * CDI observer. Used by response validation (off by default) and the envelope validator.
     */
    @Bean
    public MediaTypesMappingCache mediaTypesMappingCache(final ObjectProvider<ActionNameToMediaTypesMapper> mappers) {
        final Map<String, MediaTypes> byAction = new ConcurrentHashMap<>();
        mappers.orderedStream().forEach(mapper -> mapper.getActionNameToMediaTypesMap().forEach(byAction::putIfAbsent));
        return actionName -> Optional.ofNullable(byAction.get(actionName));
    }

    /** Media type → schema id, from the generated {@code *MediaTypeToSchemaIdMapper}s (kept, ADR 002). */
    @Bean
    public SchemaIdMappingCache schemaIdMappingCache(final ObjectProvider<MediaTypeToSchemaIdMapper> mappers) {
        final Map<MediaType, String> byMediaType = new ConcurrentHashMap<>();
        mappers.orderedStream().forEach(mapper -> mapper.getMediaTypeToSchemaIdMap().forEach(byMediaType::putIfAbsent));
        return mediaType -> Optional.ofNullable(byMediaType.get(mediaType));
    }

    @Bean
    public MediaTypeProvider mediaTypeProvider(final MediaTypesMappingCache mediaTypesMappingCache) {
        return new MediaTypeProvider(mediaTypesMappingCache);
    }

    @Bean
    public EnvelopeInspector envelopeInspector() {
        return new EnvelopeInspector();
    }

    /**
     * Same key and default as the framework's producer: {@code EmptyValidationExceptionHandler}, which
     * ignores a validation failure.
     */
    @Bean
    public EnvelopeValidationExceptionHandler envelopeValidationExceptionHandler(
            @Value("${envelope.validation.exception.handler:uk.gov.justice.services.core.envelope.EmptyValidationExceptionHandler}")
            final String handlerClass) throws ReflectiveOperationException {
        return (EnvelopeValidationExceptionHandler) Class.forName(handlerClass).getDeclaredConstructor().newInstance();
    }

    /** The framework's JSON schema validation (requests, and envelopes a {@code Sender} sends). */
    @Bean
    public JsonSchemaValidator jsonSchemaValidator(final SchemaIdMappingCache schemaIdMappingCache,
            @Value("${schema.validation.action.whitelist:audit.events.audit-recorded}") final Set<String> notValidated) {
        return new SchemaCatalogJsonSchemaValidator(schemaIdMappingCache, notValidated);
    }

    @Bean
    public EnvelopeValidatorFactory envelopeValidatorFactory() {
        return new EnvelopeValidatorFactory();
    }

    @Bean
    public RequestResponseEnvelopeValidatorFactory requestResponseEnvelopeValidatorFactory() {
        return new RequestResponseEnvelopeValidatorFactory();
    }

    /** The framework's {@code RequesterProducer}: a dispatcher chosen by the injection point. */
    @Bean
    @Scope("prototype")
    public Requester requester(final InjectionPoint injectionPoint, final DispatcherCache dispatcherCache,
                               final SystemUserUtil systemUserUtil,
                               final RequestResponseEnvelopeValidatorFactory requestResponseEnvelopeValidatorFactory,
                               final EnvelopePayloadTypeConverter envelopePayloadTypeConverter,
                               final JsonEnvelopeRepacker jsonEnvelopeRepacker) {
        final DispatcherDelegate delegate = new DispatcherDelegate(dispatcherCache.dispatcherFor(injectionPoint), systemUserUtil,
                requestResponseEnvelopeValidatorFactory.createNew(), envelopePayloadTypeConverter, jsonEnvelopeRepacker);
        // DispatcherDelegate is both a Requester and a Sender; exposing it as is would make this bean a second
        // Sender candidate. CDI's producers were typed; so is this.
        return new Requester() {
            @Override
            public JsonEnvelope request(
                    final Envelope<?> envelope) {
                return delegate.request(envelope);
            }

            @Override
            public <T> Envelope<T> request(
                    final Envelope<?> envelope, final Class<T> clazz) {
                return delegate.request(envelope, clazz);
            }

            @Override
            public JsonEnvelope requestAsAdmin(
                    final JsonEnvelope envelope) {
                return delegate.requestAsAdmin(envelope);
            }

            @Override
            public <T> Envelope<T> requestAsAdmin(
                    final Envelope<?> envelope, final Class<T> clazz) {
                return delegate.requestAsAdmin(envelope, clazz);
            }
        };
    }

    /**
     * The framework's interceptor chain for the injecting component: on WildFly the component's interceptors
     * (access control, audit, ...) then the dispatcher. The interceptors move to cp-auth-rules-filter /
     * cp-audit-filter (auth PR); what remains is the dispatch, LOCAL to the component.
     */
    @Bean
    @Scope("prototype")
    public InterceptorChainProcessor interceptorChainProcessor(
            final InjectionPoint injectionPoint, final DispatcherCache dispatcherCache, final ComponentNameExtractor componentNameExtractor) {
        final Dispatcher dispatcher = dispatcherCache.dispatcherFor(
                componentNameExtractor.componentFrom(injectionPoint),
                ServiceComponentLocation.LOCAL);
        return interceptorContext -> Optional.ofNullable(dispatcher.dispatch(interceptorContext.inputEnvelope()));
    }

    /** Multipart (file service) is not ported: listing's RAML has no multipart endpoint. */
    @Bean
    public FileInputDetailsFactory fileInputDetailsFactory() {
        return notWired(FileInputDetailsFactory.class);
    }

    /**
     * The API's request bodies reach listing as JSON-P objects parsed from the exact bytes sent, as on
     * WildFly; the OpenAPI interfaces bind them to {@code Map}, so the bytes are kept for {@code RestAdapter}.
     */
    @Bean
    public FilterRegistrationBean<Filter> requestBodyCachingFilter() {
        final FilterRegistrationBean<Filter> registration =
                new FilterRegistrationBean<>((request, response, chain) ->
                        chain.doFilter(new ContentCachingRequestWrapper(
                                (HttpServletRequest) request, 0), response));
        registration.addUrlPatterns("/command/*", "/query/*");
        return registration;
    }

    /**
     * RESTEasy matched a path with or without a trailing slash ({@code /hearings/?allocated=...} reached
     * {@code /hearings}); Spring MVC 6+ does not. Spring's own filter strips it before anything matches the path
     * (ActionHeaderFilter, the controllers), so those URLs keep working.
     */
    @Bean
    public FilterRegistrationBean<Filter> trailingSlashFilter() {
        final FilterRegistrationBean<Filter> registration =
                new FilterRegistrationBean<>(UrlHandlerFilter.trailingSlashHandler("/**").wrapRequest().build());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    /** The framework's {@code SenderProducer}: same as the requester, typed as a Sender only. */
    @Bean
    @Scope("prototype")
    public Sender sender(final InjectionPoint injectionPoint, final DispatcherCache dispatcherCache,
                         final SystemUserUtil systemUserUtil,
                         final RequestResponseEnvelopeValidatorFactory requestResponseEnvelopeValidatorFactory,
                         final EnvelopePayloadTypeConverter envelopePayloadTypeConverter,
                         final JsonEnvelopeRepacker jsonEnvelopeRepacker) {
        final DispatcherDelegate delegate = new DispatcherDelegate(dispatcherCache.dispatcherFor(injectionPoint), systemUserUtil,
                requestResponseEnvelopeValidatorFactory.createNew(), envelopePayloadTypeConverter, jsonEnvelopeRepacker);
        return new Sender() {
            @Override
            public void send(final Envelope<?> envelope) {
                delegate.send(envelope);
            }

            @Override
            public void sendAsAdmin(final JsonEnvelope envelope) {
                delegate.sendAsAdmin(envelope);
            }

            @Override
            public void sendAsAdmin(final Envelope<?> envelope) {
                delegate.sendAsAdmin(envelope);
            }
        };
    }

    /**
     * The framework's {@code ServiceComponentScanner} + {@code ServiceComponentObserver}: once every
     * singleton exists, each service-component bean is registered with the dispatcher for its component
     * and location ({@code @Remote} = REMOTE, else LOCAL).
     */
    @Bean
    public SmartInitializingSingleton registerServiceComponents(final ListableBeanFactory beanFactory,
                                                                final DispatcherCache dispatcherCache,
                                                                final ComponentNameExtractor componentNameExtractor) {
        return () -> {
            int registered = 0;
            for (final String name : beanFactory.getBeanDefinitionNames()) {
                final Class<?> type = beanFactory.getType(name);
                if (type == null) {
                    continue;
                }
                final Class<?> userClass = ClassUtils.getUserClass(type);
                if (userClass.isAnnotationPresent(ServiceComponent.class)
                        || userClass.isAnnotationPresent(FrameworkComponent.class)
                        || userClass.isAnnotationPresent(CustomServiceComponent.class)) {
                    final Object bean = beanFactory.getBean(name);
                    final String component = componentNameExtractor.componentFrom(AopUtils.getTargetClass(bean));
                    LOGGER.info("Registering {} handlers in class {} for component {}",
                            componentLocationFrom(userClass), userClass.getSimpleName(), component);
                    dispatcherCache.dispatcherFor(component, componentLocationFrom(userClass)).register(bean);
                    registered++;
                }
            }
            LOGGER.info("Registered {} service-component classes with the dispatcher", registered);
        };
    }

    // ---- the REST adapter the API controllers call (was behind the generated JAX-RS resources) ----------

    @Bean
    public RestProcessor restProcessor() {
        return new DefaultRestProcessor();
    }

    @Bean
    public RestEnvelopeBuilderFactory restEnvelopeBuilderFactory() {
        return new RestEnvelopeBuilderFactory();
    }

    @Bean
    public ResponseStrategyCache responseStrategyCache() {
        return new ResponseStrategyCache();
    }

    @Bean
    public ParameterCollectionBuilderFactory parameterCollectionBuilderFactory() {
        return new ValidParameterCollectionBuilderFactory();
    }

    /** One per generated action mapper (each keeps its own media type → action table), as CDI's @Dependent. */
    @Bean
    @Scope("prototype")
    public ActionMapperHelper actionMapperHelper() {
        return new BasicActionMapperHelper();
    }

    @Bean
    public ResponseStrategyHelper responseStrategyHelper() {
        return new ResponseStrategyHelper();
    }

    /** Bean names = the framework's {@code @Named} strategy names, which {@code ResponseStrategyCache} looks up. */
    @Bean(name = ResponseStrategies.OK_STATUS_ENVELOPE_PAYLOAD_ENTITY_RESPONSE_STRATEGY)
    public ResponseStrategy okStatusEnvelopePayloadEntityResponseStrategy() {
        return new OkStatusEnvelopePayloadEntityResponseStrategy();
    }

    @Bean(name = ResponseStrategies.OK_STATUS_ENVELOPE_ENTITY_RESPONSE_STRATEGY)
    public ResponseStrategy okStatusEnvelopeEntityResponseStrategy() {
        return new OkStatusEnvelopeEntityResponseStrategy();
    }

    @Bean(name = ResponseStrategies.ACCEPTED_STATUS_NO_ENTITY_RESPONSE_STRATEGY)
    public ResponseStrategy acceptedStatusNoEntityResponseStrategy() {
        return new AcceptedStatusNoEntityResponseStrategy();
    }

    @Bean(name = ResponseStrategies.ACCEPTED_STATUS_ENVELOPE_ENTITY_RESPONSE_STRATEGY)
    public ResponseStrategy acceptedStatusEnvelopeEntityResponseStrategy() {
        return new AcceptedStatusEnvelopeEntityResponseStrategy();
    }

    @Bean
    public BadRequestExceptionMapper badRequestExceptionMapper() {
        return new BadRequestExceptionMapper();
    }

    @Bean
    public JsonValidationLoggerHelper jsonValidationLoggerHelper() {
        return new DefaultJsonValidationLoggerHelper();
    }

    // ---- the command side: aggregates from the viewstore (§5), event store kept by the relay (§6) -------------------------------------

    @Bean
    public ViewstoreSupplementProjector viewstoreSupplementProjector(final JdbcTemplate jdbcTemplate, final HearingRepository hearingRepository,
                                                       final ObjectMapper objectMapper) {
        return new ViewstoreSupplementProjector(jdbcTemplate, hearingRepository, objectMapper);
    }

    /**
     * Events go to the event listener, in the command's transaction. With rollback support on (§6) they are also
     * written to the outbox and the relay stores, numbers and publishes them; with it off they are published on
     * {@code listing.event} after commit and nothing is stored.
     */
    @Bean
    public EventSource eventSource(final DispatcherCache dispatcherCache, final JmsEnvelopeSender jmsEnvelopeSender,
                                   final ViewstoreSupplementProjector viewstoreSupplementProjector, final RelaySettings relaySettings,
                                   final OutboxWriter outboxWriter) {
        return new ViewStoreEventSource(dispatcherCache, jmsEnvelopeSender, viewstoreSupplementProjector,
                Set.copyOf(JmsRuntimeConfiguration.subscribedEventNames("EVENT_LISTENER", "listing")),
                relaySettings.enabled() ? outboxWriter : null);
    }

    /** Aggregates are built from the viewstore. */
    @Bean
    public AggregateService aggregateService(final HearingRepository hearingRepository, final NotesRepository notesRepository,
                                             final JdbcTemplate jdbcTemplate, final ViewstoreSupplementProjector viewstoreSupplementProjector,
                                             final ObjectMapper objectMapper) {
        return new ViewStoreAggregateService(hearingRepository, notesRepository, jdbcTemplate, viewstoreSupplementProjector, objectMapper);
    }

    private static <T> T notWired(final Class<T> type) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> "not wired: " + type.getSimpleName();
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                };
            }
            throw new UnsupportedOperationException(type.getSimpleName() + " is not wired");
        }));
    }

    // ---- the REST client behind the generated Remote* classes ------------------------------------------

    @Bean
    public RestClientProcessor restClientProcessor() {
        return new DefaultRestClientProcessor();
    }

    @Bean
    public RestClientHelper restClientHelper() {
        return new DefaultRestClientHelper();
    }

    @Bean
    public WebTargetFactoryFactory webTargetFactoryFactory() {
        return new WebTargetFactoryFactory();
    }

    /**
     * The generated clients' base URIs are {@code http://localhost:8080/<context>/...}. In AKS a WildFly pod
     * reaches the other contexts through an Istio Sidecar that binds {@code 127.0.0.1:8080} to the stack's
     * internal host, and that Sidecar selects WildFly pods only (istio-config, {@code egress-localhost-bind}).
     * A Spring Boot pod calls the internal host itself: {@code listing.clients.host} (default {@code localhost},
     * as on WildFly) replaces {@code localhost}; the port stays {@code listing.clients.port}.
     */
    @Bean
    public BaseUriFactory baseUriFactory(@Value("${listing.clients.host:localhost}") final String host) {
        return new ClientsBaseUriFactory(host);
    }

    /** The framework's base URI, its port already swapped, with {@code localhost} replaced by the configured host. */
    static class ClientsBaseUriFactory extends BaseUriFactory {

        private static final String LOCALHOST = "//localhost:";

        private final String host;

        ClientsBaseUriFactory(final String host) {
            this.host = host;
        }

        @Override
        public String createBaseUri(final EndpointDefinition definition) {
            return super.createBaseUri(definition).replace(LOCALHOST, "//" + host + ":");
        }
    }

    @Bean
    public MockServerPortProvider mockServerPortProvider() {
        return new MockServerPortProvider();
    }

    @Bean
    public ContextMatcher contextMatcher() {
        return new ContextMatcher();
    }

    /** Was the WAR's JNDI application name. */
    @Bean
    public ServiceContextNameProvider serviceContextNameProvider() {
        return () -> "listing-service";
    }

    /**
     * The generated clients' base URIs are {@code http://localhost:8080/<context>/...}; the framework
     * replaced {@code :8080} with the server's HTTP port. Same here, from {@code listing.clients.port}
     * (default 8080); the host is {@code listing.clients.host} ({@link #baseUriFactory}).
     */
    @Bean
    public ServerPortProvider serverPortProvider(@Value("${listing.clients.port:8080}") final String port) {
        return () -> port;
    }

    /** CDI's managed-bean rule (CDI 2.0 §3.1.1, as far as listing needs it), for classes Spring would not pick up. */
    public static class CdiManagedBeanFilter implements TypeFilter {
        @Override
        public boolean match(final MetadataReader reader,
                             final MetadataReaderFactory factory) {
            final ClassMetadata metadata = reader.getClassMetadata();
            if (!metadata.isConcrete() || !metadata.isIndependent() || metadata.isAnnotation()) {
                return false;
            }
            try {
                final Class<?> type = ClassUtils.forName(metadata.getClassName(), getClass().getClassLoader());
                if (type.isEnum() || Throwable.class.isAssignableFrom(type)) {
                    return false;
                }
                for (final Constructor<?> constructor : type.getDeclaredConstructors()) {
                    if (constructor.getParameterCount() == 0
                            || constructor.isAnnotationPresent(Inject.class)) {
                        return true;
                    }
                }
                return false;
            } catch (final ClassNotFoundException | LinkageError e) {
                return false;
            }
        }
    }

    /**
     * A class picked up only by {@link CdiManagedBeanFilter} (no Spring stereotype, no service-component
     * annotation) had CDI's default scope, {@code @Dependent}: prototype.
     */
    public static class CdiDependentScopeResolver extends AnnotationScopeMetadataResolver {
        private static final Set<String> SINGLETON_ANNOTATIONS = Set.of(
                ServiceComponent.class.getName(), FrameworkComponent.class.getName(), CustomServiceComponent.class.getName(),
                "org.springframework.stereotype.Component", "org.springframework.stereotype.Service",
                "org.springframework.stereotype.Repository", "org.springframework.stereotype.Controller",
                "org.springframework.web.bind.annotation.RestController",
                "org.springframework.context.annotation.Configuration");

        @Override
        public ScopeMetadata resolveScopeMetadata(final BeanDefinition definition) {
            final ScopeMetadata metadata = super.resolveScopeMetadata(definition);
            if (definition instanceof AnnotatedBeanDefinition annotated
                    && SINGLETON_ANNOTATIONS.stream().noneMatch(annotated.getMetadata()::hasAnnotation)
                    && SINGLETON_ANNOTATIONS.stream().noneMatch(annotated.getMetadata()::hasMetaAnnotation)
                    && !annotated.getMetadata().hasAnnotation("org.springframework.context.annotation.Scope")) {
                metadata.setScopeName(ConfigurableBeanFactory.SCOPE_PROTOTYPE);
            }
            return metadata;
        }
    }

    private static final String CDI_NORMAL_SCOPED = "listing.cdiNormalScoped";

    /** Marks listing's {@code @Component} singletons lazy and installs {@link CdiClientProxyResolver}. */
    @Bean
    public static BeanFactoryPostProcessor cdiNormalScopedBeansAreCreatedOnFirstUse() {
        return beanFactory -> {
            for (final String name : beanFactory.getBeanDefinitionNames()) {
                final BeanDefinition definition = beanFactory.getBeanDefinition(name);
                if (definition instanceof AnnotatedBeanDefinition annotated
                        && definition.isSingleton()
                        && annotated.getMetadata().getClassName().startsWith("uk.gov.moj.cpp.listing.")
                        && annotated.getMetadata().hasAnnotation("org.springframework.stereotype.Component")) {
                    definition.setLazyInit(true);
                    definition.setAttribute(CDI_NORMAL_SCOPED, Boolean.TRUE);
                }
            }
            ((DefaultListableBeanFactory) beanFactory)
                    .setAutowireCandidateResolver(new CdiClientProxyResolver());
        };
    }

    /** An injection point whose bean was CDI normal-scoped gets a proxy that creates the bean on first call. */
    public static class CdiClientProxyResolver extends ContextAnnotationAutowireCandidateResolver {
        @Override
        protected boolean isLazy(final DependencyDescriptor descriptor) {
            if (super.isLazy(descriptor)) {
                return true;
            }
            if (getBeanFactory() instanceof ConfigurableListableBeanFactory factory) {
                for (final String name : factory.getBeanNamesForType(descriptor.getDependencyType(), true, false)) {
                    if (factory.containsBeanDefinition(name)
                            && Boolean.TRUE.equals(factory.getBeanDefinition(name).getAttribute(CDI_NORMAL_SCOPED))) {
                        return true;
                    }
                }
            }
            return false;
        }
    }
}
