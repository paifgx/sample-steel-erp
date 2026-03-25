package de.hkm.steelerp.exception;

/**
 * Wird geworfen, wenn die Kommunikation mit dem SAP-System fehlschlaegt.
 *
 * Moegliche Ursachen:
 * - SAP-System nicht erreichbar (Netzwerk, Wartungsfenster)
 * - RFC-Anmeldung fehlgeschlagen (Credentials, Berechtigungen)
 * - BAPI-Aufruf liefert Fehler (z.B. ungueltige Materialnummer)
 *
 * Die Exception wird vom SapIntegrationService geworfen und sollte
 * vom aufrufenden Code behandelt werden, z.B. durch Retry oder
 * Ablage in einer Wiedervorlage-Queue.
 */
public class SapConnectionException extends RuntimeException {

    private String sapMessageId;
    private String sapMessageType;

    public SapConnectionException(String message) {
        super(message);
    }

    public SapConnectionException(String message, Throwable cause) {
        super(message, cause);
    }

    public SapConnectionException(String message, String sapMessageId, String sapMessageType) {
        super(message);
        this.sapMessageId = sapMessageId;
        this.sapMessageType = sapMessageType;
    }

    /** SAP-Message-ID (z.B. "M7021") */
    public String getSapMessageId() {
        return sapMessageId;
    }

    /** SAP-Message-Typ (E=Error, W=Warning, I=Info) */
    public String getSapMessageType() {
        return sapMessageType;
    }
}
