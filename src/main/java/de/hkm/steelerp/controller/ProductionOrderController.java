package de.hkm.steelerp.controller;

import de.hkm.steelerp.model.ProductionOrder;
import de.hkm.steelerp.model.ProductionOrder.OrderStatus;
import de.hkm.steelerp.repository.ProductionOrderRepository;
import de.hkm.steelerp.service.ProductionReportService;
import de.hkm.steelerp.service.SapIntegrationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * REST-Controller fuer Fertigungsauftraege.
 *
 * Stellt Endpunkte bereit zum Abfragen, Starten und Abschliessen
 * von Produktionsauftraegen. Wird vom Leitstand-Dashboard und
 * der mobilen Schichtleiter-App genutzt.
 */
@RestController
@RequestMapping("/api/v1/production-orders")
public class ProductionOrderController {

    private static final Logger log = LoggerFactory.getLogger(ProductionOrderController.class);

    @Autowired
    private ProductionOrderRepository repository;

    @Autowired
    private SapIntegrationService sapService;

    @Autowired
    private ProductionReportService reportService;

    /**
     * Alle Auftraege mit optionalem Status-Filter.
     * GET /api/v1/production-orders?status=IN_PRODUKTION
     */
    @GetMapping
    public ResponseEntity<List<ProductionOrder>> getAll(
            @RequestParam(required = false) OrderStatus status) {
        List<ProductionOrder> orders = (status != null)
                ? repository.findByStatus(status)
                : repository.findAll();
        return ResponseEntity.ok(orders);
    }

    /**
     * Einzelnen Auftrag per ID abrufen.
     * GET /api/v1/production-orders/42
     */
    @GetMapping("/{id}")
    public ResponseEntity<ProductionOrder> getById(@PathVariable Long id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Auftrag per SAP-Nummer suchen.
     * GET /api/v1/production-orders/sap/FA-2025-003471
     */
    @GetMapping("/sap/{sapOrderNumber}")
    public ResponseEntity<ProductionOrder> getBySapNumber(
            @PathVariable String sapOrderNumber) {
        return repository.findBySapOrderNumber(sapOrderNumber)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Auftrag starten (Status: GEPLANT -> IN_PRODUKTION).
     * POST /api/v1/production-orders/42/start
     */
    @PostMapping("/{id}/start")
    public ResponseEntity<ProductionOrder> startProduction(@PathVariable Long id) {
        return repository.findById(id)
                .map(order -> {
                    if (order.getStatus() != OrderStatus.GEPLANT) {
                        return ResponseEntity.badRequest().<ProductionOrder>build();
                    }
                    order.setStatus(OrderStatus.IN_PRODUKTION);
                    order.setActualStart(LocalDateTime.now());
                    order.setUpdatedAt(LocalDateTime.now());
                    repository.save(order);
                    log.info("Auftrag {} gestartet", order.getSapOrderNumber());
                    return ResponseEntity.ok(order);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Auftrag abschliessen und an SAP rueckmelden.
     * POST /api/v1/production-orders/42/complete?actualTonnage=850.5
     */
    @PostMapping("/{id}/complete")
    public ResponseEntity<?> completeProduction(
            @PathVariable Long id,
            @RequestParam double actualTonnage) {
        return repository.findById(id)
                .map(order -> {
                    if (order.getStatus() != OrderStatus.IN_PRODUKTION) {
                        return ResponseEntity.badRequest()
                                .body("Auftrag muss Status IN_PRODUKTION haben");
                    }
                    order.setStatus(OrderStatus.ABGESCHLOSSEN);
                    order.setActualTonnage(actualTonnage);
                    order.setActualEnd(LocalDateTime.now());
                    order.setUpdatedAt(LocalDateTime.now());
                    repository.save(order);

                    // SAP-Rueckmeldung
                    try {
                        sapService.postProductionConfirmation(order);
                    } catch (Exception e) {
                        log.error("SAP-Rueckmeldung fehlgeschlagen: {}", e.getMessage());
                        // Auftrag trotzdem abgeschlossen, SAP-Sync wird nachgeholt
                    }

                    log.info("Auftrag {} abgeschlossen ({} t)",
                            order.getSapOrderNumber(), actualTonnage);
                    return ResponseEntity.ok(order);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Tagesbericht als JSON.
     * GET /api/v1/production-orders/report/daily?date=2025-08-15T00:00:00
     */
    @GetMapping("/report/daily")
    public ResponseEntity<Map<String, Object>> getDailyReport(
            @RequestParam LocalDateTime date) {
        Map<String, Object> report = reportService.generateDailyReport(date);
        return ResponseEntity.ok(report);
    }
}
