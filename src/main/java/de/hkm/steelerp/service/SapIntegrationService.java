package de.hkm.steelerp.service;

import de.hkm.steelerp.exception.SapConnectionException;
import de.hkm.steelerp.model.ProductionOrder;
import de.hkm.steelerp.repository.ProductionOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Integration mit dem SAP-ECC-System der HKM.
 *
 * Kommuniziert ueber SAP JCo (Java Connector) mit den SAP-Modulen:
 * - PP (Produktionsplanung):  Fertigungsauftraege lesen/rueckmelden
 * - MM (Materialwirtschaft):  Materialstammdaten abfragen
 * - CO (Controlling):         Energiekosten buchen
 * - PM (Instandhaltung):      Auftraege synchronisieren
 *
 * Die RFC-Verbindungsparameter werden in application.yml konfiguriert.
 */
@Service
public class SapIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(SapIntegrationService.class);

    @Value("${sap.jco.host:sap-ecc.hkm.local}")
    private String sapHost;

    @Value("${sap.jco.client:100}")
    private String sapClient;

    @Autowired
    private ProductionOrderRepository orderRepository;

    /**
     * Ruft den Materialstamm (MARA/MARC) fuer eine Materialnummer aus SAP ab.
     *
     * @param materialNumber SAP-Materialnummer, z.B. "MAT-001234"
     * @return Map mit Materialstamm-Feldern (Bezeichnung, ME, Warengruppe etc.)
     * @throws SapConnectionException bei Verbindungsfehlern zum SAP-System
     */
    public Map<String, String> fetchMaterialMaster(String materialNumber) {
        log.info("Materialstamm abrufen: {}", materialNumber);
        try {
            // In der echten Implementierung: JCo RFC-Aufruf an BAPI_MATERIAL_GET_DETAIL
            // JCoDestination destination = JCoDestinationManager.getDestination("HKM_ECC");
            // JCoFunction function = destination.getRepository()
            //         .getFunction("BAPI_MATERIAL_GET_DETAIL");
            // function.getImportParameterList().setValue("MATERIAL", materialNumber);
            // function.execute(destination);

            Map<String, String> result = new HashMap<>();
            result.put("MATNR", materialNumber);
            result.put("MAKTX", "Warmbreitband S355J2 1500x8mm");
            result.put("MEINS", "TO");
            result.put("MATKL", "STAHL-WBB");
            return result;
        } catch (Exception e) {
            log.error("SAP-Fehler beim Lesen des Materialstamms {}: {}",
                    materialNumber, e.getMessage());
            throw new SapConnectionException(
                    "Materialstamm konnte nicht gelesen werden: " + materialNumber, e);
        }
    }

    /**
     * Uebertraegt einen abgeschlossenen Fertigungsauftrag als Rueckmeldung
     * an SAP PP (Transaktion CO11N).
     *
     * @param order der abgeschlossene Fertigungsauftrag
     * @throws SapConnectionException bei Verbindungsfehlern
     */
    @Transactional
    public void postProductionConfirmation(ProductionOrder order) {
        log.info("Fertigungsauftrag {} an SAP rueckmelden (Ist-Menge: {} t)",
                order.getSapOrderNumber(), order.getActualTonnage());
        try {
            // RFC-Aufruf: BAPI_PRODORDCONF_CREATE_TT
            // Yield-Menge, Ausschuss, Personalzeit, Maschinenzeit uebermitteln
            validateOrderForConfirmation(order);

            // Simulation: SAP-Aufruf erfolgreich
            log.info("SAP-Rueckmeldung erfolgreich fuer {}", order.getSapOrderNumber());
        } catch (SapConnectionException e) {
            throw e;
        } catch (Exception e) {
            log.error("SAP-Rueckmeldung fehlgeschlagen fuer {}: {}",
                    order.getSapOrderNumber(), e.getMessage());
            throw new SapConnectionException(
                    "Rueckmeldung fehlgeschlagen: " + order.getSapOrderNumber(), e);
        }
    }

    /**
     * Bucht Energiekosten auf die zugehoerige SAP-Kostenstelle (Modul CO).
     *
     * @param costCenter  SAP-Kostenstelle, z.B. "4711-HO1"
     * @param energyType  Energieart (STROM, ERDGAS, GICHTGAS)
     * @param amount      Verbrauchsmenge
     * @param unit        Einheit (KWH, M3, NM3)
     */
    public void postEnergyCostToCO(String costCenter, String energyType,
                                    double amount, String unit) {
        log.info("Energiebuchung: {} {} {} auf KSt {}", amount, unit, energyType, costCenter);
        try {
            // RFC-Aufruf: BAPI_ACC_ACTIVITY_ALLOC_POST
            // Leistungsart + Menge + Kostenstelle uebermitteln
            log.debug("Energiebuchung an SAP CO gesendet");
        } catch (Exception e) {
            log.error("Energiebuchung fehlgeschlagen: {}", e.getMessage());
            throw new SapConnectionException("Energiebuchung fehlgeschlagen", e);
        }
    }

    /**
     * Synchronisiert neue Fertigungsauftraege aus SAP PP.
     * Wird taeglich um 05:00 Uhr ausgefuehrt (vor Fruehschicht-Beginn).
     */
    @Scheduled(cron = "0 0 5 * * *")
    @Transactional
    public void syncProductionOrdersFromSap() {
        log.info("Starte SAP-Synchronisation der Fertigungsauftraege ...");
        try {
            // RFC-Aufruf: BAPI_PRODORD_GET_LIST
            // Filter: Werk = "1000", Status = "freigegeben"
            List<Map<String, String>> sapOrders = fetchOpenOrdersFromSap();
            int created = 0;
            int updated = 0;

            for (Map<String, String> sapOrder : sapOrders) {
                String sapNumber = sapOrder.get("AUFNR");
                var existing = orderRepository.findBySapOrderNumber(sapNumber);
                if (existing.isEmpty()) {
                    createOrderFromSapData(sapOrder);
                    created++;
                } else {
                    updateOrderFromSapData(existing.get(), sapOrder);
                    updated++;
                }
            }
            log.info("SAP-Sync abgeschlossen: {} neu, {} aktualisiert", created, updated);
        } catch (Exception e) {
            log.error("SAP-Synchronisation fehlgeschlagen: {}", e.getMessage());
            throw new SapConnectionException("Sync fehlgeschlagen", e);
        }
    }

    /**
     * Liest die Materialbezeichnung fuer die Anzeige im Leitstand.
     *
     * @param materialNr SAP-Materialnummer
     * @return lesbare Materialbezeichnung
     */
    public String getMaterialDisplayName(String materialNr) {
        Map<String, String> material = fetchMaterialMaster(materialNr);
        String bezeichnung = material.get("MAKTX").trim();
        String einheit = material.get("MEINS").trim();
        return bezeichnung + " [" + einheit + "]";
    }

    // --- Hilfsmethoden ---

    private void validateOrderForConfirmation(ProductionOrder order) {
        if (order.getActualTonnage() == null || order.getActualTonnage() <= 0) {
            throw new IllegalArgumentException(
                    "Ist-Menge muss > 0 sein fuer Rueckmeldung");
        }
        if (order.getStatus() != ProductionOrder.OrderStatus.ABGESCHLOSSEN) {
            throw new IllegalStateException(
                    "Nur abgeschlossene Auftraege koennen rueckgemeldet werden");
        }
    }

    private List<Map<String, String>> fetchOpenOrdersFromSap() {
        // Platzhalter -- echte Implementierung nutzt JCo
        return List.of();
    }

    private void createOrderFromSapData(Map<String, String> sapData) {
        ProductionOrder order = new ProductionOrder();
        order.setSapOrderNumber(sapData.get("AUFNR"));
        order.setMaterialNumber(sapData.get("MATNR"));
        order.setSteelGrade(sapData.getOrDefault("STEEL_GRADE", "S235JR"));
        order.setTargetTonnage(Double.valueOf(sapData.getOrDefault("GAMNG", "0")));
        order.setPlannedStart(LocalDateTime.now());
        orderRepository.save(order);
    }

    private void updateOrderFromSapData(ProductionOrder order, Map<String, String> sapData) {
        order.setTargetTonnage(Double.valueOf(sapData.getOrDefault("GAMNG", "0")));
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
    }
}
