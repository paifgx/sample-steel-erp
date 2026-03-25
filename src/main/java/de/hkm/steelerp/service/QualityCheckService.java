package de.hkm.steelerp.service;

import de.hkm.steelerp.exception.QualityThresholdExceededException;
import de.hkm.steelerp.model.QualityMeasurement;
import de.hkm.steelerp.model.QualityMeasurement.QualityResult;
import de.hkm.steelerp.repository.QualityMeasurementRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Fuehrt Qualitaetspruefungen an Brammen (Slabs) durch.
 *
 * Prueft Dicke, Oberflaechenqualitaet und chemische Zusammensetzung
 * gegen die konfigurierten Grenzwerte. Bei Ueberschreitung wird die
 * Bramme als NACHARBEIT oder AUSSCHUSS klassifiziert.
 */
@Service
public class QualityCheckService {

    private static final Logger log = LoggerFactory.getLogger(QualityCheckService.class);

    @Value("${quality.slab.min-thickness-mm:200}")
    private double minThicknessMm;

    @Value("${quality.slab.max-thickness-mm:260}")
    private double maxThicknessMm;

    @Value("${quality.slab.surface-score-min:7.0}")
    private double surfaceScoreMin;

    @Value("${quality.chemical.carbon-max-percent:0.25}")
    private double carbonMaxPercent;

    @Value("${quality.chemical.sulfur-max-percent:0.035}")
    private double sulfurMaxPercent;

    @Value("${quality.chemical.phosphorus-max-percent:0.04}")
    private double phosphorusMaxPercent;

    @Autowired
    private QualityMeasurementRepository repository;

    @Autowired
    private AlarmNotificationService alarmService;

    /**
     * Fuehrt die vollstaendige Qualitaetspruefung fuer eine Bramme durch.
     *
     * @param measurement die Messwerte der Bramme
     * @return das aktualisierte QualityMeasurement mit Ergebnis
     * @throws QualityThresholdExceededException wenn kritische Grenzwerte
     *         mehrfach ueberschritten werden (Produktionsstopp erforderlich)
     */
    @Transactional
    public QualityMeasurement performFullCheck(QualityMeasurement measurement) {
        List<String> violations = new ArrayList<>();

        // 1. Dickenpruefung
        checkThickness(measurement, violations);

        // 2. Oberflaechenpruefung
        checkSurfaceQuality(measurement, violations);

        // 3. Chemische Analyse
        checkChemicalComposition(measurement, violations);

        // 4. Ergebnis bestimmen
        QualityResult result = determineResult(violations);
        measurement.setResult(result);

        if (!violations.isEmpty()) {
            String report = String.join("; ", violations);
            measurement.setRemarks(report);
            log.warn("Bramme {} - Qualitaetsmaengel: {}", measurement.getSlabId(), report);

            if (result == QualityResult.AUSSCHUSS) {
                alarmService.sendQualityAlarm(measurement.getSlabId(), report);
            }
        } else {
            log.info("Bramme {} - Qualitaetspruefung bestanden", measurement.getSlabId());
        }

        return repository.save(measurement);
    }

    /**
     * Prueft die Brammendicke gegen Min- und Max-Grenzwerte.
     */
    private void checkThickness(QualityMeasurement m, List<String> violations) {
        if (m.getThicknessMm() == null) {
            violations.add("Dicke nicht gemessen");
            return;
        }
        double thickness = m.getThicknessMm();
        if (thickness <= minThicknessMm) {
            violations.add(String.format("Dicke %.1f mm unter Minimum %.1f mm",
                    thickness, minThicknessMm));
        } else if (thickness > maxThicknessMm) {
            violations.add(String.format("Dicke %.1f mm ueber Maximum %.1f mm",
                    thickness, maxThicknessMm));
        }
    }

    /**
     * Prueft die Oberflaechenqualitaet (Score 1-10).
     * Unter 5.0 gilt als Ausschuss, unter surfaceScoreMin als Nacharbeit.
     */
    private void checkSurfaceQuality(QualityMeasurement m, List<String> violations) {
        if (m.getSurfaceScore() == null) {
            violations.add("Oberflaechenscore nicht erfasst");
            return;
        }
        double score = m.getSurfaceScore();
        if (score < 5.0) {
            violations.add(String.format(
                    "Oberflaechenscore %.1f unter Ausschuss-Grenze 5.0", score));
        } else if (score < surfaceScoreMin) {
            violations.add(String.format(
                    "Oberflaechenscore %.1f unter Mindestanforderung %.1f", score, surfaceScoreMin));
        }
    }

    /**
     * Prueft die chemische Zusammensetzung (C, S, P).
     * Ueberschreitungen fuehren zu Qualitaetseinbussen und koennen
     * bei Stahlsorten mit strengen Normen (z.B. S355J2) zum
     * Ausschuss fuehren.
     */
    private void checkChemicalComposition(QualityMeasurement m, List<String> violations) {
        if (m.getCarbonPercent() != null && m.getCarbonPercent() > carbonMaxPercent) {
            violations.add(String.format("C-Gehalt %.3f%% > %.3f%%",
                    m.getCarbonPercent(), carbonMaxPercent));
        }
        if (m.getSulfurPercent() != null && m.getSulfurPercent() > sulfurMaxPercent) {
            violations.add(String.format("S-Gehalt %.4f%% > %.4f%%",
                    m.getSulfurPercent(), sulfurMaxPercent));
        }
        if (m.getPhosphorusPercent() != null && m.getPhosphorusPercent() > phosphorusMaxPercent) {
            violations.add(String.format("P-Gehalt %.4f%% > %.4f%%",
                    m.getPhosphorusPercent(), phosphorusMaxPercent));
        }
    }

    /**
     * Bestimmt das Gesamtergebnis anhand der Anzahl und Schwere der Maengel.
     */
    private QualityResult determineResult(List<String> violations) {
        if (violations.isEmpty()) {
            return QualityResult.BESTANDEN;
        }
        // Mehr als 2 Maengel oder Ausschuss-relevante Keywords -> AUSSCHUSS
        boolean hasScrapKeyword = violations.stream()
                .anyMatch(v -> v.contains("Ausschuss") || v.contains("nicht gemessen"));
        if (violations.size() > 2 || hasScrapKeyword) {
            return QualityResult.AUSSCHUSS;
        }
        return QualityResult.NACHARBEIT;
    }

    /**
     * Ermittelt die Ausschussquote fuer einen Zeitraum.
     *
     * @return Ausschussquote als Dezimalzahl (z.B. 0.03 = 3%)
     */
    public double getScrapRate(LocalDateTime from, LocalDateTime to) {
        long totalCount = repository.count();
        if (totalCount == 0) return 0.0;

        Long scrapCount = repository.countScrapInPeriod(from, to);
        return scrapCount.doubleValue() / totalCount;
    }
}
