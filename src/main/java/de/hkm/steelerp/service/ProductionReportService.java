package de.hkm.steelerp.service;

import de.hkm.steelerp.model.ProductionOrder;
import de.hkm.steelerp.model.ProductionOrder.OrderStatus;
import de.hkm.steelerp.repository.ProductionOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Erstellt Produktionsberichte und KPI-Auswertungen.
 *
 * Liefert Tages-, Wochen- und Monatsberichte fuer die
 * Produktionsleitung und das Controlling. Die Berichte
 * umfassen Tonnage pro Stahlsorte, Auslastung der Hochoefen,
 * Ausschussquote und Termintreue.
 */
@Service
public class ProductionReportService {

    private static final Logger log = LoggerFactory.getLogger(ProductionReportService.class);

    @Autowired
    private ProductionOrderRepository orderRepository;

    @Autowired
    private QualityCheckService qualityService;

    @Autowired
    private EnergyConsumptionService energyService;

    /**
     * Erzeugt einen Tagesbericht fuer ein bestimmtes Datum.
     *
     * @return Map mit KPIs (tonnage_total, order_count, scrap_rate, etc.)
     */
    public Map<String, Object> generateDailyReport(LocalDateTime date) {
        LocalDateTime dayStart = date.toLocalDate().atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);

        Map<String, Object> report = new HashMap<>();
        report.put("date", date.toLocalDate().toString());

        // Abgeschlossene Auftraege
        List<ProductionOrder> completedOrders =
                orderRepository.findByPlannedPeriod(dayStart, dayEnd).stream()
                        .filter(o -> o.getStatus() == OrderStatus.ABGESCHLOSSEN)
                        .toList();
        report.put("completed_orders", completedOrders.size());

        // Gesamttonnage
        double totalTonnage = completedOrders.stream()
                .mapToDouble(o -> o.getActualTonnage() != null ? o.getActualTonnage() : 0.0)
                .sum();
        report.put("total_tonnage_tons", totalTonnage);

        // Tonnage pro Stahlsorte
        List<Object[]> tonnageByGrade = orderRepository.sumTonnageBySteelGrade(dayStart, dayEnd);
        Map<String, Double> gradeBreakdown = new HashMap<>();
        for (Object[] row : tonnageByGrade) {
            gradeBreakdown.put((String) row[0], (Double) row[1]);
        }
        report.put("tonnage_by_grade", gradeBreakdown);

        // Ausschussquote
        double scrapRate = qualityService.getScrapRate(dayStart, dayEnd);
        report.put("scrap_rate_percent", scrapRate * 100);

        // Energieverbrauch
        Map<String, Double> energySummary = energyService.getDailyElectricitySummary(date);
        double totalEnergy = energySummary.values().stream().mapToDouble(d -> d).sum();
        report.put("total_electricity_kwh", totalEnergy);

        // Spezifischer Energieverbrauch (kWh pro Tonne)
        if (totalTonnage > 0) {
            report.put("specific_energy_kwh_per_ton", totalEnergy / totalTonnage);
        }

        log.info("Tagesbericht {}: {} Auftraege, {:.0f} t, Ausschuss {:.1f}%%",
                date.toLocalDate(), completedOrders.size(), totalTonnage, scrapRate * 100);

        return report;
    }

    /**
     * Ermittelt die Termintreue: Anteil der Auftraege, die innerhalb
     * der geplanten Zeit abgeschlossen wurden.
     *
     * @return Termintreue als Dezimalzahl (z.B. 0.87 = 87%)
     */
    public double getOnTimeDeliveryRate(LocalDateTime from, LocalDateTime to) {
        List<ProductionOrder> orders = orderRepository.findByPlannedPeriod(from, to).stream()
                .filter(o -> o.getStatus() == OrderStatus.ABGESCHLOSSEN)
                .toList();

        if (orders.isEmpty()) return 1.0;

        long onTime = orders.stream()
                .filter(o -> o.getActualEnd() != null && o.getPlannedEnd() != null
                        && !o.getActualEnd().isAfter(o.getPlannedEnd()))
                .count();

        return (double) onTime / orders.size();
    }
}
