package uk.gov.moj.cpp.listing.common.xhibit;

import org.springframework.beans.factory.annotation.Value;

import jakarta.inject.Inject;

public class XhibitSessionConnectionParameters {

    @Value("${webdav.outbound.url:http://localhost:8080/xhibit-gateway/send-to-xhibit/}")
    private String outboundUrl;

    @Value("${webdav.user:listing}")
    private String user;

    @Value("${webdav.password:listing}")
    private String password;

    public String getOutboundUrl() {
        return outboundUrl;
    }

    public String getUser() {
        return user;
    }

    public String getPassword() {
        return password;
    }
}
