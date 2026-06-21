package com.telecom.campaign.soap;

import com.telecom.campaign.soap.model.PersonInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.NoopHostnameVerifier;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.ssl.SSLContextBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.net.ssl.SSLContext;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * SOAP client for the InterSystems Caché SOAP.Demo.cls service.
 *
 * The remote server (crcind.com) has an expired TLS certificate.
 * When soap.ssl-bypass=true the client accepts any certificate — acceptable
 * for this demo scenario but must NOT be used in production against real data.
 *
 * Endpoint:  http://www.crcind.com/csp/samples/SOAP.Demo.cls
 * Operation: FindPerson(name) → list of Person objects
 */
@Component
@Slf4j
public class FindPersonClient {

    @Value("${soap.url}")
    private String soapUrl;

    @Value("${soap.namespace}")
    private String namespace;

    @Value("${soap.action}")
    private String soapAction;

    @Value("${soap.ssl-bypass:true}")
    private boolean sslBypass;

    /**
     * Calls the SOAP FindPerson operation.
     * Returns an empty list (not an exception) when the service is unreachable,
     * so reward submission can still proceed in "unverified" mode.
     */
    public List<PersonInfo> findPerson(String name) {
        try {
            String envelope = buildEnvelope(name);
            log.debug("SOAP request to {} for name '{}'", soapUrl, name);
            String responseXml = send(envelope);
            log.debug("SOAP response received ({} chars)", responseXml.length());
            return parsePersonList(responseXml);
        } catch (Exception ex) {
            log.warn("SOAP FindPerson failed for '{}': {}", name, ex.getMessage());
            return List.of();
        }
    }

    // ── request building ───────────────────────────────────────────────────

    private String buildEnvelope(String name) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <SOAP-ENV:Envelope
                    xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                    xmlns:ns="%s">
                  <SOAP-ENV:Body>
                    <ns:FindPerson>
                      <ns:name>%s</ns:name>
                    </ns:FindPerson>
                  </SOAP-ENV:Body>
                </SOAP-ENV:Envelope>
                """.formatted(namespace, escapeXml(name));
    }

    // ── HTTP transport ─────────────────────────────────────────────────────

    private String send(String envelope) throws Exception {
        try (CloseableHttpClient client = buildClient()) {
            HttpPost post = new HttpPost(soapUrl);
            post.setHeader("Content-Type", "text/xml;charset=UTF-8");
            post.setHeader("SOAPAction", "\"" + soapAction + "\"");
            post.setEntity(new StringEntity(envelope, ContentType.TEXT_XML));

            return client.execute(post, response ->
                    EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));
        }
    }

    private CloseableHttpClient buildClient() throws Exception {
        if (!sslBypass) {
            return HttpClients.createDefault();
        }
        SSLContext sslCtx = SSLContextBuilder.create()
                .loadTrustMaterial(null, (chain, authType) -> true)
                .build();
        var sslFactory = SSLConnectionSocketFactoryBuilder.create()
                .setSslContext(sslCtx)
                .setHostnameVerifier(NoopHostnameVerifier.INSTANCE)
                .build();
        var cm = PoolingHttpClientConnectionManagerBuilder.create()
                .setSSLSocketFactory(sslFactory)
                .build();
        return HttpClients.custom().setConnectionManager(cm).build();
    }

    // ── response parsing ───────────────────────────────────────────────────

    private List<PersonInfo> parsePersonList(String xml) {
        List<PersonInfo> persons = new ArrayList<>();
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            // Disable external entity processing (XXE protection)
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

            Document doc = factory.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

            NodeList personNodes = doc.getElementsByTagNameNS("*", "Person");
            if (personNodes.getLength() == 0) {
                personNodes = doc.getElementsByTagName("Person");
            }

            for (int i = 0; i < personNodes.getLength(); i++) {
                Element el = (Element) personNodes.item(i);
                PersonInfo p = new PersonInfo();
                p.setName(text(el, "Name"));
                p.setSsn(text(el, "SSN"));
                p.setDob(text(el, "DOB"));

                NodeList homeList = el.getElementsByTagName("Home");
                if (homeList.getLength() > 0) {
                    Element home = (Element) homeList.item(0);
                    p.setHomeStreet(text(home, "Street"));
                    p.setHomeCity(text(home, "City"));
                    p.setHomeState(text(home, "State"));
                    p.setHomeZip(text(home, "Zip"));
                }

                NodeList officeList = el.getElementsByTagName("Office");
                if (officeList.getLength() > 0) {
                    Element office = (Element) officeList.item(0);
                    p.setOfficeCity(text(office, "City"));
                    p.setOfficeState(text(office, "State"));
                }

                persons.add(p);
            }
        } catch (Exception ex) {
            log.error("Failed to parse SOAP response XML: {}", ex.getMessage());
            log.debug("Raw SOAP response: {}", xml);
        }
        return persons;
    }

    // ── helpers ────────────────────────────────────────────────────────────

    private String text(Element parent, String tagName) {
        NodeList nodes = parent.getElementsByTagName(tagName);
        return (nodes.getLength() > 0) ? nodes.item(0).getTextContent().trim() : "";
    }

    private String escapeXml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
