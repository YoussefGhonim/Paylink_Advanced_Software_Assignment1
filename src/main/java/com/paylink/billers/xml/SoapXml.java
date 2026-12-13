package com.paylink.billers.xml;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.util.Map;

/**
 * Small helper for SOAP-style XML: reads the message inside the Body and
 * writes an Envelope around an answer. Used by both the AquaCo adapter and
 * the fake AquaCo, so it lives in neither of them. Doctypes are refused, so
 * a message cannot make the parser read files or URLs (XXE).
 */
public final class SoapXml {

    private static final String SOAP_NS = "http://schemas.xmlsoap.org/soap/envelope/";

    private SoapXml() {
    }

    /** The first element inside soap:Body (or the root when there is no envelope). */
    public static Element readBody(String xml) {

        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);

            DocumentBuilder builder = factory.newDocumentBuilder();
            // report bad XML only through the exception, never on the console
            builder.setErrorHandler(new DefaultHandler());

            Document document = builder.parse(new InputSource(new StringReader(xml)));
            Element root = document.getDocumentElement();

            NodeList bodies = root.getElementsByTagNameNS(SOAP_NS, "Body");
            Element container = bodies.getLength() > 0 ? (Element) bodies.item(0) : null;

            return container == null ? root : firstChildElement(container);

        } catch (Exception e) {
            throw new IllegalArgumentException("Message is not valid XML", e);
        }
    }

    /** Text of a direct child element, or null when it is missing. */
    public static String text(Element parent, String childName) {

        NodeList children = parent.getChildNodes();

        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);

            if (child instanceof Element element && childName.equals(element.getLocalName())) {
                return element.getTextContent().trim();
            }
        }

        return null;
    }

    /** A SOAP envelope holding one element with the given children, in order. */
    public static String envelope(String elementName, Map<String, String> children) {

        StringBuilder xml = new StringBuilder()
                .append("<soap:Envelope xmlns:soap=\"").append(SOAP_NS).append("\"><soap:Body>")
                .append('<').append(elementName).append('>');

        children.forEach((name, value) -> {
            if (value != null) {
                xml.append('<').append(name).append('>')
                        .append(escape(value))
                        .append("</").append(name).append('>');
            }
        });

        return xml.append("</").append(elementName).append('>')
                .append("</soap:Body></soap:Envelope>")
                .toString();
    }

    private static Element firstChildElement(Element parent) {

        NodeList children = parent.getChildNodes();

        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element element) {
                return element;
            }
        }

        throw new IllegalArgumentException("SOAP Body is empty");
    }

    private static String escape(String value) {

        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
