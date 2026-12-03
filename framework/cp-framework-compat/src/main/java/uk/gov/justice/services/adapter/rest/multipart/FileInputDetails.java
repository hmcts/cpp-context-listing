// From hmcts/cp-framework-libraries@release-17.104.0
// framework-api/framework-api-rest-adapter/src/main/java/uk/gov/justice/services/adapter/rest/multipart/FileInputDetails.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.adapter.rest.multipart;

import java.io.InputStream;

public interface FileInputDetails {

    String FILE_INPUT_DETAILS_LIST = "fileInputDetailsList";

    String getFileName();

    String getFieldName();

    InputStream getInputStream();
}