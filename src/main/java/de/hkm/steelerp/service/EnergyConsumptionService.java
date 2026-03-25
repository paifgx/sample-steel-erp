package de.hkm.steelerp.service;

import de.hkm.steelerp.model.EnergyReading;
import de.hkm.steelerp.repository.EnergyReadingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Erfasst und aggregiert den Energieverbrauch aller Produktionsbereiche.
 *
 * Dient dem Energiemanagement nach ISO 50001. Die Messwerte werden
 * in 15-Minuten-Intervallen vom Energiemanagementsystem (EMS) gelesen
 * und fuer die SAP-CO-Buchung aufbereitet.
 */
@Service
public class EnergyConsumptionService {

    private static final Logger log = LoggerFactory.getLogger(EnergyConsumptionService.class);

    /** Zuordnung Bereich -> SAP-Kostenstelle */
    private static final Map<String, String> AREA_COST_CENTER_MAP = Map.of(
            "Hochofen 1",          "4711-HO1",
            "Hochofen 2",          "4711-HO2",
            "Stahlwerk",           "4712-STW",
            "Strangguss Linie A",  "4713-SGA",
            "Strangguss Linie B",  "4713-SGB",
            "Warmwalzwerk",        "4714-WWW",
            "Druckluftstation",    "4715-DLS",
            "Wasseraufbereitung",  "4716-WAB"
    );

    @Autowired
    private EnergyReadingRepository repository;

    @Autowired
    private SapIntegrationService sapService;

    /**
     * Speichert einen neuen Energiemesswert.
     */
    @Transactional
    public EnergyReading recordReading(EnergyReading reading) {
        // Kostenstelle automatisch zuordnen
        if (reading.getCostCenter() == null || reading.getCostCenter().isEmpty()) {
            String costCenter = AREA_COST_CENTER_MAP.get(reading.getAreaName());
            reading.setCostCenter(costCenter != null ? costCenter : "4799-SONSTIGE");
        }
        return repository.save(reading);
    }

    /**
     * Aggregiert den Stromverbrauch aller Bereiche fuer einen Tag.
     *
     * @return Map: Bereichsname -> Gesamtverbrauch kWh
     */
    public Map<String, Double> getDailyElectricitySummary(LocalDateTime date) {
        LocalDateTime dayStart = date.toLocalDate().atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);

        List<Object[]> rows = repository.sumElectricityByArea(dayStart, dayEnd);
        Map<String, Double> summary = new HashMap<>();
        for (Object[] row : rows) {
            String area = (String) row[0];
            Double kwh = (Double) row[1];
            summary.put(area, kwh);
        }
        log.info("Tages-Stromverbrauch fuer {}: {} Bereiche", date.toLocalDate(), summary.size());
        return summary;
    }

    /**
     * Ermittelt den Spitzenverbrauch (Peak) eines Bereichs im Zeitraum.
     * Wird fuer die Netzentgeltoptimierung benoetigt.
     */
    public Double getPeakElectricity(String areaName, LocalDateTime from, LocalDateTime to) {
        Double peak = repository.findPeakElectricity(areaName, from, to);
        log.info("Spitzenverbrauch {}: {} kWh (Zeitraum {} - {})",
                areaName, peak, from, to);
        return peak;
    }

    /**
     * Bucht die Energiekosten eines Monats nach SAP CO.
     * Wird am 1. des Folgemonats um 02:00 Uhr ausgefuehrt.
     */
    @Scheduled(cron = "0 0 2 1 * *")
    @Transactional
    public void postMonthlyEnergyCostsToSap() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime monthStart = now.minusMonths(1).withDayOfMonth(1).toLocalDate().atStartOfDay();
        LocalDateTime monthEnd = now.withDayOfMonth(1).toLocalDate().atStartOfDay();

        log.info("Starte monatliche Energiekostenbuchung fuer {} ...",
                monthStart.toLocalDate().getMonth());

        List<Object[]> gasSummary = repository.sumGasByCostCenter(monthStart, monthEnd);
        for (Object[] row : gasSummary) {
            String costCenter = (String) row[0];
            Double naturalGas = (Double) row[1];
            Double bfGas = (Double) row[2];

            if (naturalGas != null && naturalGas > 0) {
                sapService.postEnergyCostToCO(costCenter, "ERDGAS", naturalGas, "M3");
            }
            if (bfGas != null && bfGas > 0) {
                sapService.postEnergyCostToCO(costCenter, "GICHTGAS", bfGas, "M3");
            }
        }
        log.info("Energiekostenbuchung abgeschlossen.");
    }
}
