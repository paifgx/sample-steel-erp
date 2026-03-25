package de.hkm.steelerp.controller;

import de.hkm.steelerp.model.QualityMeasurement;
import de.hkm.steelerp.model.QualityMeasurement.QualityResult;
import de.hkm.steelerp.repository.QualityMeasurementRepository;
import de.hkm.steelerp.service.QualityCheckService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST-Controller fuer Qualitaetsmessungen und -berichte.
 *
 * Wird vom Qualitaetsmanagement und der Labor-Software genutzt,
 * um Messergebnisse einzutragen und auszuwerten.
 */
@RestController
@RequestMapping("/api/v1/quality")
public class QualityReportController {

    private static final Logger log = LoggerFactory.getLogger(QualityReportController.class);

    @Autowired
    private QualityMeasurementRepository repository;

    @Autowired
    private QualityCheckService qualityService;

    /**
     * Neue Qualitaetsmessung erfassen und automatisch pruefen.
     * POST /api/v1/quality/measurements
     */
    @PostMapping("/measurements")
    public ResponseEntity<QualityMeasurement> submitMeasurement(
            @RequestBody QualityMeasurement measurement) {
        try {
            QualityMeasurement result = qualityService.performFullCheck(measurement);
            log.info("Messung fuer Bramme {} erfasst: {}",
                    measurement.getSlabId(), result.getResult());
            return ResponseEntity.status(HttpStatus.CREATED).body(result);
        } catch (Exception e) {
            log.error("Fehler bei Qualitaetspruefung: {}", e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Messung fuer eine bestimmte Bramme abrufen.
     * GET /api/v1/quality/measurements/slab/BRM-2025-08-00471
     */
    @GetMapping("/measurements/slab/{slabId}")
    public ResponseEntity<QualityMeasurement> getBySlabId(@PathVariable String slabId) {
        return repository.findBySlabId(slabId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Alle Messungen mit einem bestimmten Ergebnis.
     * GET /api/v1/quality/measurements?result=AUSSCHUSS
     */
    @GetMapping("/measurements")
    public ResponseEntity<List<QualityMeasurement>> getByResult(
            @RequestParam(required = false) QualityResult result) {
        List<QualityMeasurement> measurements = (result != null)
                ? repository.findByResult(result)
                : repository.findAll();
        return ResponseEntity.ok(measurements);
    }

    /**
     * Qualitaetskennzahlen fuer einen Zeitraum.
     * GET /api/v1/quality/kpis?from=2025-08-01T00:00:00&to=2025-08-31T23:59:59
     */
    @GetMapping("/kpis")
    public ResponseEntity<Map<String, Object>> getQualityKpis(
            @RequestParam LocalDateTime from,
            @RequestParam LocalDateTime to) {
        Map<String, Object> kpis = new HashMap<>();
        kpis.put("period_from", from.toString());
        kpis.put("period_to", to.toString());

        double scrapRate = qualityService.getScrapRate(from, to);
        kpis.put("scrap_rate_percent", scrapRate * 100);

        Long scrapCount = repository.countScrapInPeriod(from, to);
        kpis.put("scrap_count", scrapCount);

        List<QualityMeasurement> lowSurface = repository.findBySurfaceScoreLessThan(7.0);
        kpis.put("low_surface_quality_count", lowSurface.size());

        return ResponseEntity.ok(kpis);
    }
}
