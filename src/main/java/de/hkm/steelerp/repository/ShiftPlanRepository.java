package de.hkm.steelerp.repository;

import de.hkm.steelerp.model.ShiftPlan;
import de.hkm.steelerp.model.ShiftPlan.ShiftType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository fuer Schichtplaene.
 */
@Repository
public interface ShiftPlanRepository extends JpaRepository<ShiftPlan, Long>,
        ShiftPlanCustomRepository {

    List<ShiftPlan> findByDateAndDepartment(LocalDate date, String department);

    List<ShiftPlan> findByDateAndShiftType(LocalDate date, ShiftType shiftType);

    /**
     * Schichtplan fuer eine komplette Woche und Abteilung.
     */
    List<ShiftPlan> findByDateBetweenAndDepartmentOrderByDateAscStartTimeAsc(
            LocalDate from, LocalDate to, String department);

    /**
     * Schichten mit Unterbesetzung (actual < planned).
     */
    @Query("SELECT sp FROM ShiftPlan sp "
         + "WHERE sp.date >= :from AND sp.date <= :to "
         + "AND sp.actualHeadcount < sp.plannedHeadcount "
         + "ORDER BY sp.date ASC")
    List<ShiftPlan> findUnderstaffed(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);
}
