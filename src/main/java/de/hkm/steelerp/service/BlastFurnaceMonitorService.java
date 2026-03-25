package de.hkm.steelerp.service;

import de.hkm.steelerp.model.BlastFurnaceReading;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ueberwacht die Hochoefen in Echtzeit.
 *
 * Liest Telemetriedaten (Temperatur, Druck, Gasvolumen) vom OPC-UA-Gateway,
 * prueft Schwellwerte und loest bei Ueberschreitung Alarme aus.
 * Die Messwerte werden in der Datenbank persistiert und dem Leitstand
 * ueber WebSocket bereitgestellt.
 */
@Service
public class BlastFurnaceMonitorService {

    private static final Logger log = LoggerFactory.getLogger(BlastFurnaceMonitorService.class);

    /** Anzahl der Hochoefen bei HKM */
    private static final int FURNACE_COUNT = 3;

    @Value("${blast-furnace.temperature.warning-threshold:1480}")
    private double temperatureWarningThreshold;

    @Value("${blast-furnace.temperature.critical-threshold:1520}")
    private double temperatureCriticalThreshold;

    @Value("${blast-furnace.temperature.max-allowed:1550}")
    private double temperatureMaxAllowed;

    @Value("${blast-furnace.pressure.warning-threshold:3.2}")
    private double pressureWarningThreshold;

    @Value("${blast-furnace.pressure.critical-threshold:3.8}")
    private double pressureCriticalThreshold;

    @Autowired
    private AlarmNotificationService alarmService;

    /** Letzter bekannter Messwert pro Hochofen (In-Memory-Cache) */
    private final Map<Integer, BlastFurnaceReading> latestReadings = new ConcurrentHashMap<>();

    /** Letzter Temperaturwert fuer Trendberechnung */
    private double lastTemperatureReading;

    /**
     * Periodisches Polling der Sensor-Daten vom OPC-UA-Gateway.
     * Intervall wird ueber blast-furnace.polling-interval-ms konfiguriert.
     */
    @Scheduled(fixedDelayString = "${blast-furnace.polling-interval-ms:5000}")
    public void pollSensorData() {
        for (int furnaceId = 1; furnaceId <= FURNACE_COUNT; furnaceId++) {
            try {
                BlastFurnaceReading reading = readSensors(furnaceId);
                latestReadings.put(furnaceId, reading);
                evaluateThresholds(reading);
                persistReading(reading);
            } catch (Exception e) {
                log.error("Fehler beim Lesen der Sensordaten fuer Hochofen {}: {}",
                        furnaceId, e.getMessage());
                alarmService.sendSensorFailureAlarm(furnaceId, e.getMessage());
            }
        }
    }

    /**
     * Liest die aktuellen Sensorwerte eines Hochofens vom OPC-UA-Gateway.
     *
     * @param furnaceId Hochofen-Nummer (1-3)
     * @return aktueller Messwert
     */
    private BlastFurnaceReading readSensors(int furnaceId) {
        // In der echten Implementierung: OPC-UA-Client-Aufruf
        // Hier Platzhalter fuer Demo-Zwecke
        BlastFurnaceReading reading = new BlastFurnaceReading();
        reading.setFurnaceId(furnaceId);
        reading.setRecordedAt(LocalDateTime.now());
        reading.setSensorStatus("OK");
        // Werte werden vom OPC-UA-Gateway befuellt
        return reading;
    }

    /**
     * Prueft die Messwerte gegen konfigurierte Schwellwerte.
     * Loest bei Ueberschreitung Warn- oder Kritisch-Alarme aus.
     */
    public void evaluateThresholds(BlastFurnaceReading reading) {
        double temp = reading.getTemperatureCelsius() != null
                ? reading.getTemperatureCelsius() : 0.0;
        int furnaceId = reading.getFurnaceId();

        // Trendberechnung: Temperaturanstieg seit letztem Zyklus
        double delta = temp - lastTemperatureReading;
        lastTemperatureReading = temp;
        if (delta > 20.0) {
            log.warn("Schneller Temperaturanstieg Hochofen {}: +{} Grad/Zyklus",
                    furnaceId, delta);
        }

        // Temperaturpruefung (dreistufig)
        if (temp >= temperatureMaxAllowed) {
            log.error("NOTFALL: Hochofen {} Temperatur {}\u00b0C ueberschreitet Maximum!",
                    furnaceId, temp);
            alarmService.sendCriticalAlarm(furnaceId,
                    String.format("Temperatur %,.1f\u00b0C ueber Maximum %,.1f\u00b0C",
                            temp, temperatureMaxAllowed));
        } else if (temp >= temperatureCriticalThreshold) {
            log.warn("KRITISCH: Hochofen {} Temperatur {}\u00b0C", furnaceId, temp);
            alarmService.sendCriticalAlarm(furnaceId,
                    String.format("Temperatur %,.1f\u00b0C (Schwelle: %,.1f\u00b0C)",
                            temp, temperatureCriticalThreshold));
        } else if (temp >= temperatureWarningThreshold) {
            log.warn("WARNUNG: Hochofen {} Temperatur {}\u00b0C", furnaceId, temp);
            alarmService.sendWarningAlarm(furnaceId,
                    String.format("Temperatur %,.1f\u00b0C (Schwelle: %,.1f\u00b0C)",
                            temp, temperatureWarningThreshold));
        }

        // Druckpruefung
        double pressure = reading.getPressureBar() != null
                ? reading.getPressureBar() : 0.0;
        if (pressure >= pressureCriticalThreshold) {
            log.warn("KRITISCH: Hochofen {} Druck {}\u00a0bar", furnaceId, pressure);
            alarmService.sendCriticalAlarm(furnaceId,
                    String.format("Druck %,.2f\u00a0bar (Schwelle: %,.2f\u00a0bar)",
                            pressure, pressureCriticalThreshold));
        } else if (pressure >= pressureWarningThreshold) {
            log.info("WARNUNG: Hochofen {} Druck {}\u00a0bar", furnaceId, pressure);
        }
    }

    /**
     * Speichert einen Messwert in der Datenbank.
     */
    private void persistReading(BlastFurnaceReading reading) {
        // In der echten Implementierung: blastFurnaceReadingRepository.save(reading)
        log.debug("Messwert gespeichert: Hochofen {} @ {}",
                reading.getFurnaceId(), reading.getRecordedAt());
    }

    /**
     * Gibt den letzten bekannten Messwert fuer einen Hochofen zurueck.
     */
    public BlastFurnaceReading getLatestReading(int furnaceId) {
        return latestReadings.get(furnaceId);
    }

    /**
     * Gibt die letzten Messwerte aller Hochoefen zurueck.
     */
    public List<BlastFurnaceReading> getAllLatestReadings() {
        return List.copyOf(latestReadings.values());
    }
}
