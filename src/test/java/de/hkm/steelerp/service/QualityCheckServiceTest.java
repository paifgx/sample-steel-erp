package de.hkm.steelerp.service;

import de.hkm.steelerp.model.QualityMeasurement;
import de.hkm.steelerp.model.QualityMeasurement.QualityResult;
import de.hkm.steelerp.repository.QualityMeasurementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit-Tests fuer den QualityCheckService.
 *
 * Testet die Prueflogik fuer Brammendicke, Oberflaechenqualitaet
 * und chemische Zusammensetzung.
 */
@ExtendWith(MockitoExtension.class)
class QualityCheckServiceTest {

    @InjectMocks
    private QualityCheckService qualityService;

    @Mock
    private QualityMeasurementRepository repository;

    @Mock
    private AlarmNotificationService alarmService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(qualityService, "minThicknessMm", 200.0);
        ReflectionTestUtils.setField(qualityService, "maxThicknessMm", 260.0);
        ReflectionTestUtils.setField(qualityService, "surfaceScoreMin", 7.0);
        ReflectionTestUtils.setField(qualityService, "carbonMaxPercent", 0.25);
        ReflectionTestUtils.setField(qualityService, "sulfurMaxPercent", 0.035);
        ReflectionTestUtils.setField(qualityService, "phosphorusMaxPercent", 0.04);

        // Repository save() gibt das Objekt zurueck
        when(repository.save(any(QualityMeasurement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("Bramme mit allen Werten im Normbereich - BESTANDEN")
    void allValuesNormal_resultIsPassed() {
        QualityMeasurement m = createMeasurement(
                "BRM-TEST-001", 230.0, 8.5, 0.18, 0.020, 0.025);

        QualityMeasurement result = qualityService.performFullCheck(m);

        assertEquals(QualityResult.BESTANDEN, result.getResult());
        assertNull(result.getRemarks());
    }

    @Test
    @DisplayName("Bramme zu duenn - NACHARBEIT")
    void tooThin_resultIsRework() {
        QualityMeasurement m = createMeasurement(
                "BRM-TEST-002", 185.0, 8.5, 0.18, 0.020, 0.025);

        QualityMeasurement result = qualityService.performFullCheck(m);

        assertEquals(QualityResult.NACHARBEIT, result.getResult());
        assertTrue(result.getRemarks().contains("unter Minimum"));
    }

    @Test
    @DisplayName("Schlechte Oberflaeche (< 5.0) - AUSSCHUSS")
    void veryBadSurface_resultIsScrap() {
        QualityMeasurement m = createMeasurement(
                "BRM-TEST-003", 230.0, 3.5, 0.18, 0.020, 0.025);

        QualityMeasurement result = qualityService.performFullCheck(m);

        assertEquals(QualityResult.AUSSCHUSS, result.getResult());
        verify(alarmService).sendQualityAlarm(eq("BRM-TEST-003"), anyString());
    }

    @Test
    @DisplayName("Kohlenstoff zu hoch - NACHARBEIT")
    void excessiveCarbon_resultIsRework() {
        QualityMeasurement m = createMeasurement(
                "BRM-TEST-004", 230.0, 8.5, 0.30, 0.020, 0.025);

        QualityMeasurement result = qualityService.performFullCheck(m);

        assertEquals(QualityResult.NACHARBEIT, result.getResult());
        assertTrue(result.getRemarks().contains("C-Gehalt"));
    }

    @Test
    @DisplayName("Mehrere Maengel - AUSSCHUSS")
    void multipleViolations_resultIsScrap() {
        QualityMeasurement m = createMeasurement(
                "BRM-TEST-005", 185.0, 6.0, 0.30, 0.050, 0.025);

        QualityMeasurement result = qualityService.performFullCheck(m);

        assertEquals(QualityResult.AUSSCHUSS, result.getResult());
        verify(alarmService).sendQualityAlarm(eq("BRM-TEST-005"), anyString());
    }

    @Test
    @DisplayName("Fehlende Messwerte - Maengel erkannt")
    void missingValues_violationsDetected() {
        QualityMeasurement m = new QualityMeasurement();
        m.setSlabId("BRM-TEST-006");
        // Keine Messwerte gesetzt (alle null)

        QualityMeasurement result = qualityService.performFullCheck(m);

        assertNotEquals(QualityResult.BESTANDEN, result.getResult());
        assertTrue(result.getRemarks().contains("nicht gemessen")
                || result.getRemarks().contains("nicht erfasst"));
    }

    // --- Hilfsmethode ---

    private QualityMeasurement createMeasurement(String slabId, double thickness,
            double surfaceScore, double carbon, double sulfur, double phosphorus) {
        QualityMeasurement m = new QualityMeasurement();
        m.setSlabId(slabId);
        m.setThicknessMm(thickness);
        m.setSurfaceScore(surfaceScore);
        m.setCarbonPercent(carbon);
        m.setSulfurPercent(sulfur);
        m.setPhosphorusPercent(phosphorus);
        return m;
    }
}
