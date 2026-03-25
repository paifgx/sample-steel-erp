package de.hkm.steelerp.service;

import de.hkm.steelerp.model.ShiftPlan;
import de.hkm.steelerp.model.ShiftPlan.ShiftType;
import de.hkm.steelerp.repository.ShiftPlanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Verwaltet die Schichtplaene fuer alle Produktionsbereiche.
 *
 * HKM arbeitet im Konti-3-Schicht-Betrieb:
 *   - Fruehschicht:  06:00 - 14:00
 *   - Spaetschicht:  14:00 - 22:00
 *   - Nachtschicht:  22:00 - 06:00
 *
 * Der Plan wird woechentlich aus SAP HR uebernommen und kann
 * vom Schichtleiter bei Bedarf angepasst werden.
 */
@Service
public class ShiftPlanService {

    private static final Logger log = LoggerFactory.getLogger(ShiftPlanService.class);

    private static final LocalTime FRUEH_START = LocalTime.of(6, 0);
    private static final LocalTime SPAET_START = LocalTime.of(14, 0);
    private static final LocalTime NACHT_START = LocalTime.of(22, 0);

    @Autowired
    private ShiftPlanRepository repository;

    /**
     * Gibt den Schichtplan fuer ein Datum und eine Abteilung zurueck.
     */
    public List<ShiftPlan> getShiftsForDay(LocalDate date, String department) {
        return repository.findByDateAndDepartment(date, department);
    }

    /**
     * Gibt den Wochenplan fuer eine Abteilung zurueck.
     */
    public List<ShiftPlan> getWeekPlan(LocalDate weekStart, String department) {
        LocalDate weekEnd = weekStart.plusDays(6);
        return repository.findByDateBetweenAndDepartmentOrderByDateAscStartTimeAsc(
                weekStart, weekEnd, department);
    }

    /**
     * Ermittelt die aktuell laufende Schicht.
     */
    public ShiftType getCurrentShiftType() {
        LocalTime now = LocalTime.now();
        if (now.isBefore(FRUEH_START) || !now.isBefore(NACHT_START)) {
            return ShiftType.NACHT;
        } else if (now.isBefore(SPAET_START)) {
            return ShiftType.FRUEH;
        } else {
            return ShiftType.SPAET;
        }
    }

    /**
     * Meldet die tatsaechliche Anwesenheit fuer eine Schicht.
     *
     * @param shiftId           ID des Schichtplan-Eintrags
     * @param actualHeadcount   Anzahl anwesender Mitarbeiter
     */
    public ShiftPlan reportActualHeadcount(Long shiftId, int actualHeadcount) {
        ShiftPlan plan = repository.findById(shiftId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Schichtplan-Eintrag nicht gefunden: " + shiftId));

        plan.setActualHeadcount(actualHeadcount);

        if (actualHeadcount < plan.getPlannedHeadcount()) {
            int deficit = plan.getPlannedHeadcount() - actualHeadcount;
            log.warn("Unterbesetzung: {} {} {} -- {} MA fehlen",
                    plan.getDate(), plan.getShiftType(), plan.getDepartment(), deficit);
        }

        return repository.save(plan);
    }

    /**
     * Sucht Schichten mit Unterbesetzung im angegebenen Zeitraum.
     * Wird fuer das Personalcontrolling-Dashboard verwendet.
     */
    public List<ShiftPlan> findUnderstaffedShifts(LocalDate from, LocalDate to) {
        return repository.findUnderstaffed(from, to);
    }
}
