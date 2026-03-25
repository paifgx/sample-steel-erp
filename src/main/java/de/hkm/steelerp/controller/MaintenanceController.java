package de.hkm.steelerp.controller;

import de.hkm.steelerp.model.MaintenanceTask;
import de.hkm.steelerp.model.MaintenanceTask.Priority;
import de.hkm.steelerp.model.MaintenanceTask.TaskStatus;
import de.hkm.steelerp.model.MaintenanceTask.TaskType;
import de.hkm.steelerp.repository.MaintenanceTaskRepository;
import de.hkm.steelerp.service.MaintenanceScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * REST-Controller fuer Instandhaltungsaufgaben.
 *
 * Stellt Endpunkte bereit zum Anlegen, Abfragen und Abschliessen
 * von Wartungs- und Reparaturaufgaben. Wird vom IH-Team ueber
 * Tablets in der Anlage und vom Buero-Client genutzt.
 */
@RestController
@RequestMapping("/api/v1/maintenance")
public class MaintenanceController {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceController.class);

    @Autowired
    private MaintenanceTaskRepository repository;

    @Autowired
    private MaintenanceScheduler scheduler;

    /**
     * Alle Aufgaben, optional nach Status gefiltert.
     * GET /api/v1/maintenance/tasks?status=OFFEN
     */
    @GetMapping("/tasks")
    public ResponseEntity<List<MaintenanceTask>> getTasks(
            @RequestParam(required = false) TaskStatus status) {
        List<MaintenanceTask> tasks = (status != null)
                ? repository.findByStatus(status)
                : repository.findAll();
        return ResponseEntity.ok(tasks);
    }

    /**
     * Aufgabe per ID abrufen.
     * GET /api/v1/maintenance/tasks/7
     */
    @GetMapping("/tasks/{id}")
    public ResponseEntity<MaintenanceTask> getById(@PathVariable Long id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Neue Aufgabe anlegen.
     * POST /api/v1/maintenance/tasks
     */
    @PostMapping("/tasks")
    public ResponseEntity<MaintenanceTask> createTask(
            @RequestParam String equipmentName,
            @RequestParam String description,
            @RequestParam(defaultValue = "CORRECTIVE") TaskType type,
            @RequestParam(defaultValue = "NORMAL") Priority priority,
            @RequestParam LocalDate dueDate) {
        MaintenanceTask task = scheduler.createTask(
                equipmentName, description, type, priority, dueDate);
        return ResponseEntity.status(HttpStatus.CREATED).body(task);
    }

    /**
     * Aufgabe abschliessen.
     * POST /api/v1/maintenance/tasks/7/complete?actualHours=4.5
     */
    @PostMapping("/tasks/{id}/complete")
    public ResponseEntity<MaintenanceTask> completeTask(
            @PathVariable Long id,
            @RequestParam double actualHours) {
        try {
            MaintenanceTask task = scheduler.completeTask(id, actualHours);
            return ResponseEntity.ok(task);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Aufgaben fuer ein bestimmtes Aggregat suchen.
     * GET /api/v1/maintenance/tasks/equipment?keyword=Hochofen
     */
    @GetMapping("/tasks/equipment")
    public ResponseEntity<List<MaintenanceTask>> searchByEquipment(
            @RequestParam String keyword) {
        List<MaintenanceTask> tasks =
                repository.findByEquipmentNameContainingIgnoreCase(keyword);
        return ResponseEntity.ok(tasks);
    }

    /**
     * Kritische offene Aufgaben (fuer Dashboard-Widget).
     * GET /api/v1/maintenance/tasks/critical
     */
    @GetMapping("/tasks/critical")
    public ResponseEntity<List<MaintenanceTask>> getCriticalTasks() {
        return ResponseEntity.ok(scheduler.getCriticalOpenTasks());
    }

    /**
     * Ueberfaellige Aufgaben.
     * GET /api/v1/maintenance/tasks/overdue
     */
    @GetMapping("/tasks/overdue")
    public ResponseEntity<List<MaintenanceTask>> getOverdueTasks() {
        List<MaintenanceTask> overdue = repository.findOverdue(LocalDate.now());
        return ResponseEntity.ok(overdue);
    }
}
