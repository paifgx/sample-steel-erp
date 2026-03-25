package de.hkm.steelerp.service;

import de.hkm.steelerp.model.Coil;
import de.hkm.steelerp.model.Coil.CoilStatus;
import de.hkm.steelerp.model.ProductionOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Verwaltung und Nachverfolgung von Coils (Warmband-Rollen).
 *
 * Ein Coil durchlaeuft nach der Produktion auf der Warmwalzstrasse
 * die Stationen: Produktion -> Pruefung -> Einlagerung -> Versand.
 * Die Coil-Nummer wird als Barcode auf dem Coil aufgebracht und
 * dient als Rueckverfolgbarkeits-ID bis zum Endkunden.
 */
@Service
public class CoilTrackingService {

    private static final Logger log = LoggerFactory.getLogger(CoilTrackingService.class);
    private static final DateTimeFormatter COIL_FORMAT = DateTimeFormatter.ofPattern("yyyy");

    private final AtomicLong coilSequence = new AtomicLong(1);

    /**
     * Registriert ein neu produziertes Coil im System.
     *
     * @param slabId           Brammen-ID, aus der das Coil gewalzt wurde
     * @param productionOrder  zugehoeriger Fertigungsauftrag
     * @param weightTons       Gewicht in Tonnen
     * @param widthMm          Breite in mm
     * @param thicknessMm      Dicke in mm
     * @return das angelegte Coil mit generierter Coil-Nummer
     */
    @Transactional
    public Coil registerNewCoil(String slabId, ProductionOrder productionOrder,
                                 double weightTons, double widthMm, double thicknessMm) {
        Coil coil = new Coil();
        coil.setCoilNumber(generateCoilNumber());
        coil.setSlabId(slabId);
        coil.setProductionOrder(productionOrder);
        coil.setSteelGrade(productionOrder.getSteelGrade());
        coil.setWeightTons(weightTons);
        coil.setWidthMm(widthMm);
        coil.setThicknessMm(thicknessMm);
        coil.setStatus(CoilStatus.PRODUZIERT);
        coil.setProducedAt(LocalDateTime.now());

        log.info("Neues Coil registriert: {} (Bramme: {}, {}\u00a0t, {}x{}\u00a0mm)",
                coil.getCoilNumber(), slabId, weightTons, widthMm, thicknessMm);

        // In der echten Implementierung: coilRepository.save(coil)
        return coil;
    }

    /**
     * Aktualisiert den Status eines Coils, z.B. nach Qualitaetspruefung
     * oder Einlagerung.
     */
    @Transactional
    public Coil updateStatus(Coil coil, CoilStatus newStatus) {
        CoilStatus oldStatus = coil.getStatus();
        validateStatusTransition(oldStatus, newStatus);

        coil.setStatus(newStatus);

        if (newStatus == CoilStatus.VERSANDT) {
            coil.setShippedAt(LocalDateTime.now());
        }

        log.info("Coil {} Status: {} -> {}", coil.getCoilNumber(), oldStatus, newStatus);
        return coil;
    }

    /**
     * Weist einem Coil einen Lagerplatz im Hochregallager zu.
     */
    @Transactional
    public Coil assignStorageLocation(Coil coil, String storageLocation) {
        coil.setStorageLocation(storageLocation);
        coil.setStatus(CoilStatus.EINGELAGERT);
        log.info("Coil {} eingelagert: {}", coil.getCoilNumber(), storageLocation);
        return coil;
    }

    /**
     * Prueft, ob ein Statusuebergang gueltig ist.
     * Verhindert z.B. direkten Sprung von PRODUZIERT zu VERSANDT.
     */
    private void validateStatusTransition(CoilStatus from, CoilStatus to) {
        boolean valid = switch (from) {
            case PRODUZIERT    -> to == CoilStatus.GEPRUEFT;
            case GEPRUEFT      -> to == CoilStatus.EINGELAGERT || to == CoilStatus.VERSANDBEREIT;
            case EINGELAGERT   -> to == CoilStatus.VERSANDBEREIT;
            case VERSANDBEREIT -> to == CoilStatus.VERSANDT;
            case VERSANDT      -> false;
        };
        if (!valid) {
            throw new IllegalStateException(
                    String.format("Ungueltiger Statusuebergang: %s -> %s", from, to));
        }
    }

    /**
     * Generiert eine eindeutige Coil-Nummer im Format "C-YYYY-NNNNN".
     */
    private String generateCoilNumber() {
        String year = COIL_FORMAT.format(LocalDateTime.now());
        long seq = coilSequence.getAndIncrement();
        return String.format("C-%s-%05d", year, seq);
    }
}
