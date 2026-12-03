package uk.gov.moj.cpp.listing.query.document.generator;

import static java.lang.String.format;
import static java.nio.charset.StandardCharsets.UTF_8;
import static uk.gov.justice.services.messaging.JsonObjects.getJsonBuilderFactory;

import uk.gov.justice.services.core.dispatcher.SystemUserProvider;
import uk.gov.moj.cpp.listing.query.document.generator.exception.DocumentGenerationFailedException;

import java.io.IOException;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import jakarta.inject.Inject;
import jakarta.json.JsonObject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Spring Boot migration: the CPP platform's {@code system-documentgenerator-client} is built on the
 * pre-Jakarta JAX-RS client and JSON-P, so cannot run here; this class now makes the same call itself, as
 * cp-court-list-publishing-service's DocumentGeneratorClient does. The request is the one the platform
 * client sent ({@code DefaultDocumentGeneratorClient#generatePdfDocument}): POST {@code <base>/render},
 * {@code Content-Type: application/vnd.systemdocgenerator.render+json}, {@code CJSCPPUID} = the context
 * system user, body {@code {templateName, templatePayload, conversionFormat: "pdf"}}; anything but 200 is
 * a failure with the platform client's message. The base URI was {@code http://localhost:<server port>/
 * systemdocgenerator-command-api/command/api/rest/systemdocgenerator}; it is now configurable.
 */
@Component
public class DocumentGeneratorClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(DocumentGeneratorClient.class);

    private static final String RENDER_PATH = "/render";
    private static final String RENDER_MEDIA_TYPE = "application/vnd.systemdocgenerator.render+json";
    private static final String CJSCPPUID = "CJSCPPUID";

    @Value("${systemdocgenerator.base.url:http://localhost:8080/systemdocgenerator-command-api/command/api/rest/systemdocgenerator}")
    String baseUri;

    // HTTP/1.1, as the platform client: the JDK client RestClient.create() uses offers an h2c upgrade on every
    // request, which the CPP ingress path (haproxy -> WildFly) does not route as the plain request
    RestClient restClient = RestClient.builder().requestFactory(new SimpleClientHttpRequestFactory()).build();

    @Inject
    private SystemUserProvider systemUserProvider;

    public byte[] generateDocument(final JsonObject documentPayload, final String templateName){
        final UUID systemUserId = systemUserProvider.getContextSystemUserId().orElseThrow(() -> new DocumentGenerationFailedException("Could not find systemId "));
        try {
            return  generatePdfDocument(documentPayload, templateName, systemUserId);
        } catch (IOException e) {
            LOGGER.error("Failed to generate document for template {} with document payload {} ",templateName, documentPayload);
            throw new DocumentGenerationFailedException(e);
        }
    }

    private byte[] generatePdfDocument(final JsonObject documentPayload, final String templateName, final UUID systemUserId) throws IOException {
        final JsonObject request = getJsonBuilderFactory().createObjectBuilder()
                .add("templateName", templateName)
                .add("templatePayload", documentPayload)
                .add("conversionFormat", "pdf")
                .build();
        return restClient.post()
                .uri(baseUri + RENDER_PATH)
                .header(CJSCPPUID, systemUserId.toString())
                .contentType(MediaType.parseMediaType(RENDER_MEDIA_TYPE))
                // bytes: a String body would get ";charset=UTF-8" appended to the Content-Type, which the platform client never sent
                .body(request.toString().getBytes(UTF_8))
                .exchange((httpRequest, response) -> {
                    if (response.getStatusCode().value() == 200) {
                        return response.getBody().readAllBytes();
                    }
                    throw new DocumentGenerationFailedException(format("Failed to generate document with identifier %s. Http status: %s, Http message: %s",
                            templateName, response.getStatusCode().value(), response.getStatusText()));
                });
    }
}
