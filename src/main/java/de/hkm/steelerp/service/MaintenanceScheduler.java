package de.hkm.steelerp.service;

import de.hkm.steelerp.model.MaintenanceTask;
import de.hkm.steelerp.model.MaintenanceTask.Priority;
import de.hkm.steelerp.model.MaintenanceTask.TaskStatus;
import de.hkm.steelerp.model.MaintenanceTask.TaskType;
import de.hkm.steelerp.repository.MaintenanceTaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Plant und verwaltet Instandhaltungsaufgaben.
 *
 * Unterscheidet zwischen vorbeugender Wartung (PREVENTIVE), die nach
 * festen Intervallen geplant wird, und stoerungsbedingter Reparatur
 * (CORRECTIVE), die sofort eingesteuert wird.
 *
 * Ueberfaellige Aufgaben werden eskaliert und dem Schichtleiter gemeldet.
 */
@Service
public class MaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceScheduler.class);

    @Autowired
    private MaintenanceTaskRepository repository;

    @Autowired
    private AlarmNotificationService alarmService;

    /**
     * Erstellt eine neue Instandhaltungsaufgabe.
     *
     * @param equipmentName  Aggregatbezeichnung
     * @param description    Fehlerbeschreibung / Wartungsanweisung
     * @param type           PREVENTIVE oder CORRECTIVE
     * @param priority       Prioritaet
     * @param dueDate        Faelligkeitsdatum
     * @return die angelegte Aufgabe
     */
    @Transactional
    public MaintenanceTask createTask(String equipmentName, String description,
                                       TaskType type, Priority priority, LocalDate dueDate) {
        MaintenanceTask task = new MaintenanceTask();
        task.setEquipmentName(equipmentName);
        task.setDescription(description);
        task.setType(type);
        task.setPriority(priority);
        task.setDueDate(dueDate);
        task.setStatus(TaskStatus.OFFEN);

        task = repository.save(task);
        log.info("Neue IH-Aufgabe #{}: {} (Prioritaet: {}, Typ: {})",
                task.getId(), equipmentName, priority, type);

        if (priority == Priority.KRITISCH) {
            alarmService.sendMaintenanceAlarm(equipmentName, description);
        }

        return task;
    }

    /**
     * Schliesst eine Aufgabe mit der tatsaechlichen Arbeitszeit ab.
     */
    @Transactional
    public MaintenanceTask completeTask(Long taskId, double actualHours) {
        MaintenanceTask task = repository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Aufgabe nicht gefunden: " + taskId));

        task.setStatus(TaskStatus.ABGESCHLOSSEN);
        task.setActualHours(actualHours);
        task.setCompletedAt(LocalDateTime.now());

        log.info("IH-Aufgabe #{} abgeschlossen (Ist: {}\u00a0h, Soll: {}\u00a0h)",
                taskId, actualHours, task.getEstimatedHours());
        return repository.save(task);
    }

    /**
     * Prueft taeglich um 06:00 Uhr auf ueberfaellige Aufgaben
     * und eskaliert diese.
     */
    @Scheduled(cron = "0 0 6 * * *")
    public void checkOverdueTasks() {
        List<MaintenanceTask> overdue = repository.findOverdue(LocalDate.now());
        if (overdue.isEmpty()) {
            log.info("Keine ueberfaelligen IH-Aufgaben.");
            return;
        }

        log.warn("{} ueberfaellige IH-Aufgaben gefunden!", overdue.size());
        for (MaintenanceTask task : overdue) {
            log.warn("  #{} {} (faellig: {}, Prioritaet: {})",
                    task.getId(), task.getEquipmentName(),
                    task.getDueDate(), task.getPriority());

            // Bei hoher oder kritischer Prioritaet: Alarm
            if (task.getPriority() == Priority.HOCH || task.getPriority() == Priority.KRITISCH) {
                alarmService.sendMaintenanceAlarm(task.getEquipmentName(),
                        "UEBERFAELLIG seit " + task.getDueDate() + ": " + task.getDescription());
            }
        }
    }

    /**
     * Gibt alle kritischen offenen Aufgaben zurueck (fuer Dashboard).
     */
    public List<MaintenanceTask> getCriticalOpenTasks() {
        return repository.findCriticalOpen();
    }
}
