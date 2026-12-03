package uk.gov.justice.api;

import java.lang.String;
import java.util.HashSet;
import java.util.Set;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import uk.gov.justice.services.clients.core.EndpointDefinition;
import uk.gov.justice.services.clients.core.QueryParam;
import uk.gov.justice.services.clients.core.RestClientHelper;
import uk.gov.justice.services.clients.core.RestClientProcessor;
import uk.gov.justice.services.core.annotation.FrameworkComponent;
import uk.gov.justice.services.core.annotation.Handles;
import uk.gov.justice.services.core.annotation.Remote;
import uk.gov.justice.services.core.enveloper.Enveloper;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.justice.services.messaging.logging.TraceLogger;

@Remote
@FrameworkComponent("COMMAND_API")
public final class RemoteCommandApi2ProgressionCommandApi {
  private static final Logger LOGGER = org.slf4j.LoggerFactory.getLogger(RemoteCommandApi2ProgressionCommandApi.class);

  private static final String BASE_URI = "http://localhost:8080/progression-command-api/command/api/rest/progression";

  @Inject
  RestClientProcessor restClientProcessor;

  @Inject
  RestClientHelper restClientHelper;

  @Inject
  Enveloper enveloper;

  @Inject
  TraceLogger traceLogger;

  @Handles("progression.remove-court-document")
  public void postCourtdocumentCourtDocumentIdMaterialMaterialIdProgressionRemoveCourtDocument(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocument/{courtDocumentId}/material/{materialId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.remove-court-document");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.remove-court-document").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.remove-court-document-bdf")
  public void postCourtdocumentCourtDocumentIdProgressionRemoveCourtDocumentBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocument/{courtDocumentId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.remove-court-document-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.remove-court-document-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.upload-court-document")
  public void postCourtdocumentMaterialIdProgressionUploadCourtDocument(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocument/{materialId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.upload-court-document");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.upload-court-document").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-court-document")
  public void postCourtdocumentMaterialIdProgressionAddCourtDocument(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocument/{materialId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-court-document");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-court-document").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-court-document-v2")
  public void postCourtdocumentMaterialIdProgressionAddCourtDocumentV2(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocument/{materialId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-court-document-v2");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-court-document-v2").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-court-document-for-prosecutor")
  public void postCourtdocumentMaterialIdProgressionAddCourtDocumentForProsecutor(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocument/{materialId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-court-document-for-prosecutor");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-court-document-for-prosecutor").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.upload-court-document-for-defence")
  public void postDefendantDefendantIdCourtdocumentMaterialIdProgressionUploadCourtDocumentForDefence(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defendant/{defendantId}/courtdocument/{materialId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.upload-court-document-for-defence");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.upload-court-document-for-defence").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-court-document-for-defence")
  public void postDefendantDefendantIdCourtdocumentMaterialIdProgressionAddCourtDocumentForDefence(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defendant/{defendantId}/courtdocument/{materialId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-court-document-for-defence");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-court-document-for-defence").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-court-document")
  public void postCourtdocumentprogressionUpdateCourtDocument(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocument";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-court-document");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-court-document").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.create-court-documents")
  public void postCourtdocumentprogressionCreateCourtDocuments(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocument";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.create-court-documents");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.create-court-documents").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.refer-cases-to-court")
  public void postRefertocourtprogressionReferCasesToCourt(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/refertocourt";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.refer-cases-to-court");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.refer-cases-to-court").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-defendants-to-court-proceedings")
  public void postAdddefendantstocourtproceedingsprogressionAddDefendantsToCourtProceedings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/adddefendantstocourtproceedings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-defendants-to-court-proceedings");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-defendants-to-court-proceedings").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.grant-defence-access")
  public void postDefendantsDefendantIdDefenceaccessprogressionGrantDefenceAccess(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defendants/{defendantId}/defenceaccess";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.grant-defence-access");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.grant-defence-access").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.progression.remove-defence-access")
  public void postDefendantsDefendantIdDefenceaccessprogressionProgressionRemoveDefenceAccess(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defendants/{defendantId}/defenceaccess";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.progression.remove-defence-access");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.progression.remove-defence-access").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.initiate-court-proceedings")
  public void postInitiatecourtproceedingsprogressionInitiateCourtProceedings(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/initiatecourtproceedings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.initiate-court-proceedings");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.initiate-court-proceedings").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.initiate-court-proceedings-for-group-cases")
  public void postInitiatecourtproceedingsprogressionInitiateCourtProceedingsForGroupCases(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/initiatecourtproceedings";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.initiate-court-proceedings-for-group-cases");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.initiate-court-proceedings-for-group-cases").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.send-notification-for-application")
  public void postSendNotificationForApplicationprogressionSendNotificationForApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/send-notification-for-application";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.send-notification-for-application");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.send-notification-for-application").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.list-new-hearing")
  public void postListnewhearingprogressionListNewHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/listnewhearing";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.list-new-hearing");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.list-new-hearing").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-defendant-for-prosecution-case")
  public void postProsecutioncasesProsecutionCaseIdDefendantsIdProgressionUpdateDefendantForProsecutionCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/defendants/{id}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-defendant-for-prosecution-case");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-defendant-for-prosecution-case").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-offences-for-prosecution-case")
  public void postProsecutioncasesProsecutionCaseIdDefendantsIdProgressionUpdateOffencesForProsecutionCase(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/defendants/{id}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-offences-for-prosecution-case");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-offences-for-prosecution-case").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-master-defendant")
  public void postProsecutioncasesProsecutionCaseIdDefendantsIdProgressionUpdateMasterDefendant(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/defendants/{id}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-master-defendant");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-master-defendant").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-defendant-offences")
  public void postProsecutioncasesProsecutionCaseIdDefendantsprogressionUpdateDefendantOffences(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/defendants";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-defendant-offences");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-defendant-offences").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-case-markers")
  public void postProsecutioncasesProsecutionCaseIdProgressionUpdateCaseMarkers(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-case-markers");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-case-markers").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-cps-prosecutor-details")
  public void postProsecutioncasesProsecutionCaseIdProgressionUpdateCpsProsecutorDetails(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-cps-prosecutor-details");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-cps-prosecutor-details").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.remove-case-from-group-cases")
  public void postProsecutioncasesProsecutionCaseIdProgressionRemoveCaseFromGroupCases(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.remove-case-from-group-cases");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.remove-case-from-group-cases").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-related-reference")
  public void postProsecutioncasesProsecutionCaseIdProgressionAddRelatedReference(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-related-reference");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-related-reference").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.delete-related-reference")
  public void postProsecutioncasesProsecutionCaseIdProgressionDeleteRelatedReference(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.delete-related-reference");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.delete-related-reference").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.insert-case-bdf")
  public void postProsecutioncasesProsecutionCaseIdProgressionInsertCaseBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.insert-case-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.insert-case-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.initiate-court-proceedings-for-application")
  public void postInitiateApplicationprogressionInitiateCourtProceedingsForApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/initiate-application";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.initiate-court-proceedings-for-application");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.initiate-court-proceedings-for-application").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.edit-court-proceedings-for-application")
  public void postInitiateApplicationprogressionEditCourtProceedingsForApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/initiate-application";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.edit-court-proceedings-for-application");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.edit-court-proceedings-for-application").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-breach-application")
  public void postAddBreachApplicationprogressionAddBreachApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/add-breach-application";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-breach-application");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-breach-application").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.eject-case-or-application")
  public void postEjectprogressionEjectCaseOrApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/eject";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.eject-case-or-application");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.eject-case-or-application").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.eject-case-via-bdf")
  public void postEjectprogressionEjectCaseViaBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/eject";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.eject-case-via-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.eject-case-via-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.delete-financial-means")
  public void postCasesCaseIdDefendantsDefendantIdFinancialMeansprogressionDeleteFinancialMeans(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}/defendants/{defendantId}/financial-means";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.delete-financial-means");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.delete-financial-means").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-case-note")
  public void postCasesCaseIdNotesprogressionAddCaseNote(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}/notes";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-case-note");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-case-note").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.edit-case-note")
  public void postCasesCaseIdNotesCaseNoteIdProgressionEditCaseNote(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}/notes/{caseNoteId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.edit-case-note");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.edit-case-note").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.add-application-note")
  public void postApplicationsApplicationIdNotesprogressionCommandAddApplicationNote(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}/notes";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.add-application-note");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.add-application-note").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.edit-application-note")
  public void postApplicationsApplicationIdNotesApplicationNoteIdProgressionCommandEditApplicationNote(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}/notes/{applicationNoteId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.edit-application-note");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.edit-application-note").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.patch-update-applications-status")
  public void postApplicationsPatchprogressionPatchUpdateApplicationsStatus(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/patch";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.patch-update-applications-status");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.patch-update-applications-status").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.remove-application-bdf")
  public void postApplicationsApplicationIdProgressionCommandRemoveApplicationBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/applications/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.remove-application-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.remove-application-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.record-laareference-for-offence")
  public void postLaaReferenceCasesCaseIdDefendantsDefendantIdOffencesOffenceIdProgressionCommandRecordLaareferenceForOffence(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/laaReference/cases/{caseId}/defendants/{defendantId}/offences/{offenceId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.record-laareference-for-offence");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.record-laareference-for-offence").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.record-laareference-for-application")
  public void postLaaReferenceApplicationsApplicationIdSubjectSubjectIdOffencesOffenceIdProgressionCommandRecordLaareferenceForApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/laaReference/applications/{applicationId}/subject/{subjectId}/offences/{offenceId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.record-laareference-for-application");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.record-laareference-for-application").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.resend-laa-outcome-concluded")
  public void postLaaCaseOutcomeprogressionCommandResendLaaOutcomeConcluded(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/laa/caseOutcome";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.resend-laa-outcome-concluded");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.resend-laa-outcome-concluded").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.patch-and-resend-laa-outcome-concluded")
  public void postLaaCaseOutcomeprogressionCommandPatchAndResendLaaOutcomeConcluded(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/laa/caseOutcome";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.patch-and-resend-laa-outcome-concluded");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.patch-and-resend-laa-outcome-concluded").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.record-laareference-for-application-on-application")
  public void postLaaReferenceApplicationsApplicationIdProgressionCommandRecordLaareferenceForApplicationOnApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/laaReference/applications/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.record-laareference-for-application-on-application");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.record-laareference-for-application-on-application").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.update-hearing-details-in-unified-search")
  public void postUnifiedSearchprogressionCommandUpdateHearingDetailsInUnifiedSearch(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/unifiedSearch";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.update-hearing-details-in-unified-search");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.update-hearing-details-in-unified-search").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.receive-representationorder-for-defendant")
  public void postRepresentationOrderCasesProsecutionCaseIdDefendantsDefendantIdOffencesOffenceIdProgressionCommandReceiveRepresentationorderForDefendant(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/representationOrder/cases/{prosecutionCaseId}/defendants/{defendantId}/offences/{offenceId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.receive-representationorder-for-defendant");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.receive-representationorder-for-defendant").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.receive-representationorder-for-application")
  public void postRepresentationOrderApplicationsApplicationIdSubjectSubjectIdOffencesOffenceIdProgressionCommandReceiveRepresentationorderForApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/representationOrder/applications/{applicationId}/subject/{subjectId}/offences/{offenceId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.receive-representationorder-for-application");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.receive-representationorder-for-application").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.receive-representationorder-for-application-on-application")
  public void postRepresentationOrderApplicationsApplicationIdProgressionCommandReceiveRepresentationorderForApplicationOnApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/representationOrder/applications/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.receive-representationorder-for-application-on-application");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.receive-representationorder-for-application-on-application").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.share-court-document")
  public void postSharecourtdocumentprogressionShareCourtDocument(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/sharecourtdocument";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.share-court-document");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.share-court-document").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.share-all-court-documents")
  public void postShareallcourtdocumentsprogressionShareAllCourtDocuments(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/shareallcourtdocuments";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.share-all-court-documents");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.share-all-court-documents").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.match-defendant")
  public void postProsecutioncasesProsecutionCaseIdDefendantsDefendantIdMatchprogressionMatchDefendant(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/defendants/{defendantId}/match";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.match-defendant");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.match-defendant").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.unmatch-defendant")
  public void postProsecutioncasesProsecutionCaseIdDefendantsDefendantIdMatchprogressionUnmatchDefendant(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/defendants/{defendantId}/match";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.unmatch-defendant");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.unmatch-defendant").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.link-cases")
  public void postProsecutioncasesProsecutionCaseIdLinkprogressionLinkCases(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/link";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.link-cases");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.link-cases").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.unlink-cases")
  public void postProsecutioncasesProsecutionCaseIdLinkprogressionUnlinkCases(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{prosecutionCaseId}/link";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.unlink-cases");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.unlink-cases").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-now-document-request")
  public void postNowsprogressionAddNowDocumentRequest(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/nows";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-now-document-request");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-now-document-request").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-court-register")
  public void postCourtRegisterprogressionAddCourtRegister(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/court-register";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-court-register");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-court-register").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-prison-court-register")
  public void postPrisonCourtRegisterprogressionAddPrisonCourtRegister(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prison-court-register";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-prison-court-register");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-prison-court-register").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.generate-court-register")
  public void postCourtRegisterGenerateprogressionGenerateCourtRegister(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/court-register/generate";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.generate-court-register");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.generate-court-register").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.generate-court-register-by-date")
  public void postCourtRegisterGenerateprogressionGenerateCourtRegisterByDate(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/court-register/generate";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.generate-court-register-by-date");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.generate-court-register-by-date").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.create-form")
  public void postProsecutioncasesCaseIdFormprogressionCreateForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/form";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.create-form");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.create-form").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-form")
  public void postProsecutioncasesCaseIdFormCourtFormIdProgressionUpdateForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/form/{courtFormId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-form");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-form").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.finalise-form")
  public void postProsecutioncasesCaseIdFormCourtFormIdProgressionFinaliseForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/form/{courtFormId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.finalise-form");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.finalise-form").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-form-defendants")
  public void postProsecutioncasesCaseIdFormCourtFormIdProgressionUpdateFormDefendants(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/form/{courtFormId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-form-defendants");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-form-defendants").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.request-edit-form")
  public void postProsecutioncasesCaseIdFormCourtFormIdProgressionRequestEditForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/prosecutioncases/{caseId}/form/{courtFormId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.request-edit-form");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.request-edit-form").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.create-cotr")
  public void postCotrprogressionCreateCotr(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cotr";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.create-cotr");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.create-cotr").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.serve-prosecution-cotr")
  public void postCotrCotrIdProgressionServeProsecutionCotr(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cotr/{cotrId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.serve-prosecution-cotr");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.serve-prosecution-cotr").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.archive-cotr")
  public void postCotrCotrIdProgressionArchiveCotr(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cotr/{cotrId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.archive-cotr");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.archive-cotr").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.serve-defendant-cotr")
  public void postCotrCotrIdProgressionServeDefendantCotr(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cotr/{cotrId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.serve-defendant-cotr");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.serve-defendant-cotr").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.change-defendants-cotr")
  public void postCotrCotrIdProgressionChangeDefendantsCotr(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cotr/{cotrId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.change-defendants-cotr");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.change-defendants-cotr").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-further-info-prosecution-cotr")
  public void postCotrCotrIdProgressionAddFurtherInfoProsecutionCotr(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cotr/{cotrId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-further-info-prosecution-cotr");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-further-info-prosecution-cotr").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-further-info-defence-cotr")
  public void postCotrCotrIdProgressionAddFurtherInfoDefenceCotr(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cotr/{cotrId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-further-info-defence-cotr");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-further-info-defence-cotr").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-review-notes")
  public void postCotrCotrIdProgressionUpdateReviewNotes(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cotr/{cotrId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-review-notes");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-review-notes").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.reapply-media-reporting-restrictions")
  public void postMidataReportingRestrictionsprogressionCommandReapplyMediaReportingRestrictions(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/midata/reportingRestrictions";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.reapply-media-reporting-restrictions");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.reapply-media-reporting-restrictions").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.audit-court-document")
  public void postCourtdocumentsCourtDocumentIdMaterialsMaterialIdAuditprogressionAuditCourtDocument(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/courtdocuments/{courtDocumentId}/materials/{materialId}/audit";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.audit-court-document");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.audit-court-document").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-defendant-listing-status")
  public void postHearingHearingIdProgressionUpdateDefendantListingStatus(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-defendant-listing-status");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-defendant-listing-status").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-listing-number")
  public void postHearingHearingIdProgressionUpdateListingNumber(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-listing-number");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-listing-number").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-index-for-bdf")
  public void postHearingHearingIdProgressionUpdateIndexForBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-index-for-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-index-for-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.remove-deleted-hearing-child-entries-bdf")
  public void postHearingHearingIdProgressionCommandRemoveDeletedHearingChildEntriesBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.remove-deleted-hearing-child-entries-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.remove-deleted-hearing-child-entries-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-case-to-hearing-bdf")
  public void postHearingHearingIdProgressionAddCaseToHearingBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-case-to-hearing-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-case-to-hearing-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.remove-duplicate-application-bdf")
  public void postHearingHearingIdProgressionCommandRemoveDuplicateApplicationBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.remove-duplicate-application-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.remove-duplicate-application-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.split-hearing")
  public void postHearingHearingIdSplitprogressionSplitHearing(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}/split";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.split-hearing");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.split-hearing").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.add-hearing-defence-counsel")
  public void postHearingHearingIdDefenceCounselprogressionAddHearingDefenceCounsel(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}/defence-counsel";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.add-hearing-defence-counsel");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.add-hearing-defence-counsel").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-hearing-defence-counsel")
  public void postHearingHearingIdDefenceCounselprogressionUpdateHearingDefenceCounsel(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}/defence-counsel";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-hearing-defence-counsel");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-hearing-defence-counsel").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.remove-hearing-defence-counsel")
  public void postHearingHearingIdDefenceCounselprogressionRemoveHearingDefenceCounsel(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}/defence-counsel";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.remove-hearing-defence-counsel");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.remove-hearing-defence-counsel").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-hearing-offence-plea")
  public void postHearingHearingIdPleaprogressionUpdateHearingOffencePlea(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}/plea";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-hearing-offence-plea");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-hearing-offence-plea").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-hearing-offence-verdict")
  public void postHearingHearingIdVerdictprogressionUpdateHearingOffenceVerdict(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearing/{hearingId}/verdict";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-hearing-offence-verdict");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-hearing-offence-verdict").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.create-pet-form")
  public void postPetprogressionCreatePetForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/pet";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.create-pet-form");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.create-pet-form").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-pet-form")
  public void postPetPetIdProgressionUpdatePetForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/pet/{petId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-pet-form");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-pet-form").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.finalise-pet-form")
  public void postPetPetIdProgressionFinalisePetForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/pet/{petId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.finalise-pet-form");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.finalise-pet-form").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-pet-detail")
  public void postPetPetIdProgressionUpdatePetDetail(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/pet/{petId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-pet-detail");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-pet-detail").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.release-pet-form")
  public void postPetPetIdProgressionReleasePetForm(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/pet/{petId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.release-pet-form");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.release-pet-form").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-pet-form-for-defendant")
  public void postDefendantDefendantIdUpdatePetFormprogressionUpdatePetFormForDefendant(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/defendant/{defendantId}/update-pet-form";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-pet-form-for-defendant");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-pet-form-for-defendant").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.plead-online")
  public void postCasesCaseIdDefendantsDefendantIdPleadOnlineprogressionPleadOnline(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}/defendants/{defendantId}/plead-online";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.plead-online");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.plead-online").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.plead-online-pcq-visited")
  public void postCasesCaseIdDefendantsDefendantIdPleadOnlinePcqVisitedprogressionPleadOnlinePcqVisited(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/{caseId}/defendants/{defendantId}/plead-online-pcq-visited";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.plead-online-pcq-visited");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.plead-online-pcq-visited").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-civil-fees")
  public void postCasesUpdateCivilFeesprogressionUpdateCivilFees(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/cases/update-civil-fees";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-civil-fees");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-civil-fees").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.edit-court-fee-for-civil-application")
  public void postEditApplicationFeeprogressionEditCourtFeeForCivilApplication(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/edit-application-fee";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.edit-court-fee-for-civil-application");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.edit-court-fee-for-civil-application").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.create-hearing-event-log-document")
  public void postHearingeventlogCaseIdProgressionCreateHearingEventLogDocument(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearingeventlog/{caseId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.create-hearing-event-log-document");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.create-hearing-event-log-document").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.create-aaag-hearing-event-log-document")
  public void postHearingeventlogCaseCaseIdApplicationApplicationIdProgressionCreateAaagHearingEventLogDocument(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearingeventlog/case/{caseId}/application/{applicationId}";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.create-aaag-hearing-event-log-document");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.create-aaag-hearing-event-log-document").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.request-opa-public-list-notice")
  public void postOpaNoticeRequestprogressionRequestOpaPublicListNotice(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/opa-notice/request";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.request-opa-public-list-notice");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.request-opa-public-list-notice").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.request-opa-press-list-notice")
  public void postOpaNoticeRequestprogressionRequestOpaPressListNotice(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/opa-notice/request";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.request-opa-press-list-notice");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.request-opa-press-list-notice").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.request-opa-result-list-notice")
  public void postOpaNoticeRequestprogressionRequestOpaResultListNotice(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/opa-notice/request";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.request-opa-result-list-notice");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.request-opa-result-list-notice").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.result-hearing-bdf")
  public void postHearingsHearingIdResultBdfprogressionResultHearingBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearings/{hearingId}/result-bdf";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.result-hearing-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.result-hearing-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.api-update-hearing-bdf")
  public void postHearingsHearingIdUpdateHearingBdfprogressionCommandApiUpdateHearingBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearings/{hearingId}/update-hearing-bdf";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.api-update-hearing-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.api-update-hearing-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.command.api-stop-ctl-bdf")
  public void postHearingsHearingIdStopCtlBdfprogressionCommandApiStopCtlBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/hearings/{hearingId}/stop-ctl-bdf";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.command.api-stop-ctl-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.command.api-stop-ctl-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.delete-notification-info")
  public void postDeleteNotificationInfoprogressionDeleteNotificationInfo(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/delete-notification-info";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.delete-notification-info");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.delete-notification-info").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.inactive-case-bdf")
  public void postInactiveCaseBdfprogressionInactiveCaseBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/inactive-case-bdf";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.inactive-case-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.inactive-case-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-case-status-bdf")
  public void postUpdateCaseStatusBdfprogressionUpdateCaseStatusBdf(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/update-case-status-bdf";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-case-status-bdf");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-case-status-bdf").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.send.email")
  public void postNotificationprogressionSendEmail(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/notification";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.send.email");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.send.email").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.send.print")
  public void postNotificationprogressionSendPrint(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/notification";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.send.print");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.send.print").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }

  @Handles("progression.update-send-to-cps-flag")
  public void postNotificationprogressionUpdateSendToCpsFlag(final JsonEnvelope envelope) {
    traceLogger.trace(LOGGER, () -> String.format("Handling remote request: %s", envelope));
    final String path = "/notification";
    final Set<String> pathParams = restClientHelper.extractPathParametersFromPath(path);
    final Set<QueryParam> queryParams = new HashSet<QueryParam>();
    final EndpointDefinition def = new EndpointDefinition(BASE_URI, path, pathParams, queryParams, "progression.update-send-to-cps-flag");
    final JsonEnvelope outputEnvelope = enveloper.withMetadataFrom(envelope, "progression.update-send-to-cps-flag").apply(envelope.payload());
    restClientProcessor.post(def, outputEnvelope);
  }
}
