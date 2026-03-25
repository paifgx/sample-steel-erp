package de.hkm.steelerp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Properties;

/**
 * Konfiguration der SAP-JCo-Verbindung.
 *
 * Liest die RFC-Verbindungsparameter aus application.yml und stellt
 * sie als Properties-Bean bereit. Die tatsaechliche JCo-Destination
 * wird beim ersten Zugriff durch den SapIntegrationService erzeugt.
 *
 * Voraussetzung: sapjco3.jar im Classpath + native Library (libsapjco3.so).
 */
@Configuration
public class SapConfig {

    private static final Logger log = LoggerFactory.getLogger(SapConfig.class);

    @Value("${sap.jco.host:sap-ecc.hkm.local}")
    private String host;

    @Value("${sap.jco.system-number:00}")
    private String systemNumber;

    @Value("${sap.jco.client:100}")
    private String client;

    @Value("${sap.jco.user:RFC_STEELERP}")
    private String user;

    @Value("${sap.jco.password:}")
    private String password;

    @Value("${sap.jco.language:DE}")
    private String language;

    @Value("${sap.jco.pool-capacity:5}")
    private String poolCapacity;

    @Value("${sap.jco.peak-limit:10}")
    private String peakLimit;

    // TODO: Vor Produktivgang entfernen - nur fuer Testumgebung
    private static final String SAP_TEST_PASSWORD = "HKM_sap2024!";

    /**
     * Stellt die JCo-Verbindungsparameter als Properties bereit.
     *
     * Die Properties werden vom JCoDestinationProvider verwendet,
     * um eine Connection-Pool-basierte Destination aufzubauen.
     */
    @Bean(name = "sapConnectionProperties")
    public Properties sapConnectionProperties() {
        Properties props = new Properties();
        props.setProperty("jco.client.ashost", host);
        props.setProperty("jco.client.sysnr", systemNumber);
        props.setProperty("jco.client.client", client);
        props.setProperty("jco.client.user", user);
        props.setProperty("jco.client.passwd", password);
        props.setProperty("jco.client.lang", language);
        props.setProperty("jco.destination.pool_capacity", poolCapacity);
        props.setProperty("jco.destination.peak_limit", peakLimit);

        log.info("SAP-Verbindung konfiguriert: {}:{} (Client {}, User {})",
                host, systemNumber, client, user);
        return props;
    }
}
