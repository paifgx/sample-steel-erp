package de.hkm.steelerp.service;

import de.hkm.steelerp.model.BlastFurnaceReading;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit-Tests fuer den BlastFurnaceMonitorService.
 *
 * Testet die Schwellwert-Logik fuer Temperatur und Druck
 * isoliert von der tatsaechlichen Sensor-Anbindung.
 */
@ExtendWith(MockitoExtension.class)
class BlastFurnaceMonitorServiceTest {

    @InjectMocks
    private BlastFurnaceMonitorService monitorService;

    @Mock
    private AlarmNotificationService alarmService;

    @BeforeEach
    void setUp() {
        // Schwellwerte setzen (normalerweise aus application.yml)
        ReflectionTestUtils.setField(monitorService, "temperatureWarningThreshold", 1480.0);
        ReflectionTestUtils.setField(monitorService, "temperatureCriticalThreshold", 1520.0);
        ReflectionTestUtils.setField(monitorService, "temperatureMaxAllowed", 1550.0);
        ReflectionTestUtils.setField(monitorService, "pressureWarningThreshold", 3.2);
        ReflectionTestUtils.setField(monitorService, "pressureCriticalThreshold", 3.8);
    }

    @Test
    @DisplayName("Normale Temperatur - kein Alarm")
    void normalTemperature_noAlarm() {
        BlastFurnaceReading reading = createReading(1, 1400.0, 2.5);

        monitorService.evaluateThresholds(reading);

        verifyNoInteractions(alarmService);
    }

    @Test
    @DisplayName("Temperatur im Warnbereich - Warnung wird gesendet")
    void warningTemperature_sendsWarning() {
        BlastFurnaceReading reading = createReading(2, 1490.0, 2.5);

        monitorService.evaluateThresholds(reading);

        verify(alarmService).sendWarningAlarm(eq(2), contains("Temperatur"));
        verify(alarmService, never()).sendCriticalAlarm(anyInt(), anyString());
    }

    @Test
    @DisplayName("Kritische Temperatur - kritischer Alarm wird gesendet")
    void criticalTemperature_sendsCriticalAlarm() {
        BlastFurnaceReading reading = createReading(1, 1530.0, 2.5);

        monitorService.evaluateThresholds(reading);

        verify(alarmService).sendCriticalAlarm(eq(1), contains("Temperatur"));
    }

    @Test
    @DisplayName("Temperatur ueber Maximum - Notfall-Alarm")
    void maxTemperatureExceeded_sendsEmergencyAlarm() {
        BlastFurnaceReading reading = createReading(3, 1560.0, 2.5);

        monitorService.evaluateThresholds(reading);

        verify(alarmService).sendCriticalAlarm(eq(3), contains("Maximum"));
    }

    @Test
    @DisplayName("Kritischer Druck - Alarm wird gesendet")
    void criticalPressure_sendsCriticalAlarm() {
        BlastFurnaceReading reading = createReading(1, 1400.0, 4.0);

        monitorService.evaluateThresholds(reading);

        verify(alarmService).sendCriticalAlarm(eq(1), contains("Druck"));
    }

    @Test
    @DisplayName("Temperatur und Druck kritisch - beide Alarme")
    void criticalTempAndPressure_sendsBothAlarms() {
        BlastFurnaceReading reading = createReading(2, 1530.0, 4.0);

        monitorService.evaluateThresholds(reading);

        verify(alarmService, atLeast(2)).sendCriticalAlarm(anyInt(), anyString());
    }

    // --- Hilfsmethode ---

    private BlastFurnaceReading createReading(int furnaceId, double temp, double pressure) {
        BlastFurnaceReading reading = new BlastFurnaceReading();
        reading.setFurnaceId(furnaceId);
        reading.setTemperatureCelsius(temp);
        reading.setPressureBar(pressure);
        return reading;
    }
}
