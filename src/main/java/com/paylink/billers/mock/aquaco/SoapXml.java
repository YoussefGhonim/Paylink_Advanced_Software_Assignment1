package com.paylink.billers.mock.aquaco;

import org.w3c.dom.Element;

import java.util.Map;

/**
 * Small helper for SOAP-style XML: reads the message inside the Body and
 * writes an Envelope around an answer. Shared by the fake AquaCo and the
 * AquaCo adapter. Doctypes are refused, so a message cannot make the parser
 * read files or URLs (XXE).
 */
public final class SoapXml {

    private static final String SOAP_NS = "http://schemas.xmlsoap.org/soap/envelope/";

    private SoapXml() {
    }

    /** The first element inside soap:Body (or the root when there is no envelope). */
    public static Element readBody(String xml) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Text of a direct child element, or null when it is missing. */
    public static String text(Element parent, String childName) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** A SOAP envelope holding one element with the given children, in order. */
    public static String envelope(String elementName, Map<String, String> children) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
