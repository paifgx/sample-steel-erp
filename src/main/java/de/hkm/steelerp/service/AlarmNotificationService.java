package de.hkm.steelerp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Versendet Alarm-Benachrichtigungen an Schichtleiter und Leitstand.
 *
 * Unterstuetzt E-Mail und SMS (ueber die HKM-SMS-Gateway-API).
 * Alarme werden nach Schweregrad klassifiziert:
 *   - WARNUNG:   nur protokolliert + E-Mail
 *   - KRITISCH:  E-Mail + SMS an Schichtleiter
 *   - NOTFALL:   E-Mail + SMS + akustischer Alarm im Leitstand
 */
@Service
public class AlarmNotificationService {

    private static final Logger log = LoggerFactory.getLogger(AlarmNotificationService.class);
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    @Value("${alarm.email.enabled:true}")
    private boolean emailEnabled;

    @Value("${alarm.email.recipients:schichtleiter@hkm.de}")
    private String emailRecipients;

    @Value("${alarm.sms.enabled:false}")
    private boolean smsEnabled;

    /**
     * Sendet einen Warnungs-Alarm (niedriger Schweregrad).
     *
     * @param furnaceId  betroffener Hochofen
     * @param message    Alarmbeschreibung
     */
    public void sendWarningAlarm(int furnaceId, String message) {
        String subject = String.format("[WARNUNG] Hochofen %d - %s", furnaceId, message);
        log.warn(subject);

        if (emailEnabled) {
            sendEmail(subject, buildAlarmBody("WARNUNG", furnaceId, message));
        }
    }

    /**
     * Sendet einen kritischen Alarm (hoher Schweregrad).
     * Geht per E-Mail und -- falls aktiviert -- per SMS raus.
     */
    public void sendCriticalAlarm(int furnaceId, String message) {
        String subject = String.format("[KRITISCH] Hochofen %d - %s", furnaceId, message);
        log.error(subject);

        if (emailEnabled) {
            sendEmail(subject, buildAlarmBody("KRITISCH", furnaceId, message));
        }
        if (smsEnabled) {
            sendSms(String.format("KRITISCH HO%d: %s", furnaceId, message));
        }
    }

    /**
     * Sendet einen Alarm bei Sensor-Ausfall.
     */
    public void sendSensorFailureAlarm(int furnaceId, String errorMessage) {
        String subject = String.format("[SENSOR] Hochofen %d - Kommunikationsfehler", furnaceId);
        log.error("{}: {}", subject, errorMessage);

        if (emailEnabled) {
            sendEmail(subject, buildAlarmBody("SENSOR-STOERUNG", furnaceId, errorMessage));
        }
    }

    /**
     * Sendet einen Qualitaetsalarm bei Ausschuss.
     */
    public void sendQualityAlarm(String slabId, String violations) {
        String subject = String.format("[QUALITAET] Bramme %s - Ausschuss", slabId);
        String body = String.format("Bramme: %s\nZeitpunkt: %s\nMaengel:\n%s",
                slabId, TS_FORMAT.format(LocalDateTime.now()), violations);
        log.warn(subject);

        if (emailEnabled) {
            sendEmail(subject, body);
        }
    }

    /**
     * Sendet einen Alarm fuer kritische Instandhaltungsaufgaben.
     */
    public void sendMaintenanceAlarm(String equipmentName, String description) {
        String subject = String.format("[INSTANDHALTUNG] %s", equipmentName);
        log.warn("{}: {}", subject, description);

        if (emailEnabled) {
            sendEmail(subject, description);
        }
    }

    // --- Private Hilfsmethoden ---

    private String buildAlarmBody(String severity, int furnaceId, String message) {
        return String.format(
                "Schweregrad: %s\nHochofen: %d\nZeitpunkt: %s\n\n%s\n\n"
                + "-- Automatische Benachrichtigung des HKM Steel-ERP --",
                severity, furnaceId, TS_FORMAT.format(LocalDateTime.now()), message);
    }

    private void sendEmail(String subject, String body) {
        // In der echten Implementierung: JavaMailSender verwenden
        log.info("E-Mail gesendet an {}: {}", emailRecipients, subject);
    }

    private void sendSms(String message) {
        // In der echten Implementierung: HKM-SMS-Gateway-API aufrufen
        log.info("SMS gesendet: {}", message);
    }
}
