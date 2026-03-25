package de.hkm.steelerp.exception;

/**
 * Wird geworfen, wenn bei der Qualitaetspruefung ein kritischer
 * Schwellwert mehrfach hintereinander ueberschritten wird.
 *
 * Dies deutet auf ein systematisches Produktionsproblem hin
 * (z.B. Fehlchargen, defekte Sensorik) und erfordert einen
 * manuellen Eingriff durch die Produktionsleitung.
 *
 * Bei Auftreten wird zusaetzlich ein Alarm an den Leitstand gesendet.
 */
public class QualityThresholdExceededException extends RuntimeException {

    private final String slabId;
    private final String parameter;
    private final double actualValue;
    private final double threshold;
    private final int consecutiveViolations;

    /**
     * @param slabId                  Brammen-ID
     * @param parameter               ueberschrittener Parameter (z.B. "carbonPercent")
     * @param actualValue             gemessener Wert
     * @param threshold               erlaubter Grenzwert
     * @param consecutiveViolations   Anzahl aufeinanderfolgender Ueberschreitungen
     */
    public QualityThresholdExceededException(String slabId, String parameter,
                                              double actualValue, double threshold,
                                              int consecutiveViolations) {
        super(String.format(
                "Qualitaetsschwellwert ueberschritten bei Bramme %s: "
                + "%s = %.4f (Grenze: %.4f), %d aufeinanderfolgende Ueberschreitungen",
                slabId, parameter, actualValue, threshold, consecutiveViolations));
        this.slabId = slabId;
        this.parameter = parameter;
        this.actualValue = actualValue;
        this.threshold = threshold;
        this.consecutiveViolations = consecutiveViolations;
    }

    public String getSlabId() { return slabId; }
    public String getParameter() { return parameter; }
    public double getActualValue() { return actualValue; }
    public double getThreshold() { return threshold; }
    public int getConsecutiveViolations() { return consecutiveViolations; }
}
