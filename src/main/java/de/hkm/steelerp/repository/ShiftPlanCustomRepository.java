package de.hkm.steelerp.repository;

import de.hkm.steelerp.model.ShiftPlan;

import java.util.List;

/**
 * Benutzerdefinierte Abfragen fuer den Schichtplan,
 * die ueber die Spring-Data-Standardmethoden hinausgehen.
 */
public interface ShiftPlanCustomRepository {

    /**
     * Sucht Schichtplaene nach Schichtleiter-Name (Freitext-Suche).
     * Wird vom Leitstand fuer die Personaleinsatzplanung verwendet.
     */
    List<ShiftPlan> findByShiftLeader(String leaderName);
}
