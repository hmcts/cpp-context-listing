// From hmcts/cp-microservice-framework@release-17.104.0
// messaging/messaging-jms/src/main/java/uk/gov/justice/services/messaging/jms/JmsMessagingConfiguration.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.justice.services.messaging.jms;

import static java.lang.Integer.parseInt;


import jakarta.inject.Inject;

public class JmsMessagingConfiguration {

    @org.springframework.beans.factory.annotation.Value("${messaging.jms.oversize.message.threshold.bytes:262144}")
    private String oversizeMessageThresholdBytes;

    public int getOversizeMessageThresholdBytes() {
        return parseInt(oversizeMessageThresholdBytes);
    }
}
