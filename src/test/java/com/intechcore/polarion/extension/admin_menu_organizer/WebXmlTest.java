package com.intechcore.polarion.extension.admin_menu_organizer;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pins the listeners of the REST webapp descriptor.
 * <p>
 * The generic settings controller reads the user through {@code RequestContextUtil.getUserSubject()}.
 * Only Spring's {@code RequestContextListener} fills that request context. Without it every
 * {@code /rest/api/settings} call with a token answers 409.
 */
class WebXmlTest {

    private static final String WEB_XML = "/webapp/admin-menu-organizer/WEB-INF/web.xml";

    @Test
    void registersSpringRequestContextListener() throws Exception {
        assertThat(listenerClasses()).contains("org.springframework.web.context.request.RequestContextListener");
    }

    private static List<String> listenerClasses() throws Exception {
        try (InputStream stream = WebXmlTest.class.getResourceAsStream(WEB_XML)) {
            assertThat(stream).as(WEB_XML).isNotNull();
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setNamespaceAware(true);
            Document document = factory.newDocumentBuilder().parse(stream);
            NodeList nodes = document.getElementsByTagNameNS("*", "listener-class");
            List<String> classes = new ArrayList<>();
            for (int i = 0; i < nodes.getLength(); i++) {
                classes.add(nodes.item(i).getTextContent().trim());
            }
            return classes;
        }
    }
}
