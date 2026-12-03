package uk.gov.moj.cpp.listing.it.jmxshim;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.UUID;

import javax.management.Attribute;
import javax.management.AttributeList;
import javax.management.DynamicMBean;
import javax.management.MBeanInfo;
import javax.management.MBeanOperationInfo;
import javax.management.MBeanParameterInfo;
import javax.management.ObjectName;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

/**
 * TEST ENVIRONMENT ONLY (tools/it/run-integration-tests.sh). On WildFly the listing WAR registered the framework's
 * {@code SystemCommanderMBean}; listing-integration-test's feature stubbing ({@code FeatureStubber}) calls its
 * {@code REFRESH_FEATURE_CACHE} over WildFly's management JMX. The Spring Boot listing-service has no feature-
 * controlled handler and no JMX system commands (doc/DESIGN.md §9 P13), so this WAR — deployed next to wiremock in
 * the IT stack's WildFly — registers the same MBean name and accepts the call as a no-op.
 */
@WebListener
public class SystemCommanderShim implements ServletContextListener, DynamicMBean {

    private static final String DOMAIN = "uk.gov.justice.services.framework.management";
    private static final String TYPE = "listing-system-command-handler-mbean";

    @Override
    public void contextInitialized(final ServletContextEvent event) {
        try {
            ManagementFactory.getPlatformMBeanServer().registerMBean(this, new ObjectName(DOMAIN, "type", TYPE));
        } catch (final Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void contextDestroyed(final ServletContextEvent event) {
        try {
            ManagementFactory.getPlatformMBeanServer().unregisterMBean(new ObjectName(DOMAIN, "type", TYPE));
        } catch (final Exception ignored) {
            // undeploying
        }
    }

    @Override
    public Object invoke(final String actionName, final Object[] params, final String[] signature) {
        switch (actionName) {
            case "call":
                return UUID.randomUUID();
            case "listCommands":
                return new ArrayList<>();
            default:
                return null;
        }
    }

    @Override
    public MBeanInfo getMBeanInfo() {
        final MBeanParameterInfo command = new MBeanParameterInfo("commandName", String.class.getName(), "command");
        return new MBeanInfo(getClass().getName(), "listing system commands (IT stand-in)", null, null,
                new MBeanOperationInfo[]{
                        new MBeanOperationInfo("call", "run a system command", new MBeanParameterInfo[]{command}, UUID.class.getName(), MBeanOperationInfo.ACTION),
                        new MBeanOperationInfo("listCommands", "commands", new MBeanParameterInfo[0], "java.util.List", MBeanOperationInfo.INFO)},
                null);
    }

    @Override
    public Object getAttribute(final String attribute) {
        return null;
    }

    @Override
    public void setAttribute(final Attribute attribute) {
        // none
    }

    @Override
    public AttributeList getAttributes(final String[] attributes) {
        return new AttributeList();
    }

    @Override
    public AttributeList setAttributes(final AttributeList attributes) {
        return new AttributeList();
    }
}
