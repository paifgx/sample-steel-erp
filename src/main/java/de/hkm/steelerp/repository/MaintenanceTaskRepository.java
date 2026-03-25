package de.hkm.steelerp.repository;

import de.hkm.steelerp.model.MaintenanceTask;
import de.hkm.steelerp.model.MaintenanceTask.Priority;
import de.hkm.steelerp.model.MaintenanceTask.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository fuer Instandhaltungsaufgaben.
 */
@Repository
public interface MaintenanceTaskRepository extends JpaRepository<MaintenanceTask, Long> {

    List<MaintenanceTask> findByStatus(TaskStatus status);

    List<MaintenanceTask> findByEquipmentNameContainingIgnoreCase(String keyword);

    List<MaintenanceTask> findByPriorityAndStatus(Priority priority, TaskStatus status);

    /**
     * Ueberfaellige offene Aufgaben.
     */
    @Query("SELECT mt FROM MaintenanceTask mt "
         + "WHERE mt.status IN ('OFFEN', 'IN_ARBEIT') "
         + "AND mt.dueDate < :today "
         + "ORDER BY mt.priority DESC, mt.dueDate ASC")
    List<MaintenanceTask> findOverdue(@Param("today") LocalDate today);

    /**
     * Aufgaben fuer ein bestimmtes Team in einem Zeitraum.
     */
    List<MaintenanceTask> findByAssignedTeamAndDueDateBetween(
            String assignedTeam, LocalDate from, LocalDate to);

    /**
     * Kritische offene Aufgaben.
     */
    @Query("SELECT mt FROM MaintenanceTask mt "
         + "WHERE mt.priority = 'KRITISCH' AND mt.status = 'OFFEN' "
         + "ORDER BY mt.dueDate ASC")
    List<MaintenanceTask> findCriticalOpen();
}
