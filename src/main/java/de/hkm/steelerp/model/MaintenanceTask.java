package de.hkm.steelerp.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Instandhaltungsaufgabe fuer Anlagen und Aggregate.
 *
 * Unterscheidet zwischen planmaessiger Wartung (PREVENTIVE) und
 * stoerungsbedingter Reparatur (CORRECTIVE).
 */
@Entity
@Table(name = "maintenance_task", schema = "prod")
public class MaintenanceTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** SAP-Instandhaltungsauftrag, z.B. "IH-2025-001234" */
    @Column(name = "sap_order_number")
    private String sapOrderNumber;

    /** Betroffenes Aggregat, z.B. "Hochofen 2", "Strangguss Linie A" */
    @Column(name = "equipment_name", nullable = false)
    private String equipmentName;

    /** SAP-Equipment-Nummer */
    @Column(name = "equipment_number")
    private String equipmentNumber;

    @Column(nullable = false, length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskType type = TaskType.PREVENTIVE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority = Priority.NORMAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status = TaskStatus.OFFEN;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "assigned_team")
    private String assignedTeam;

    @Column(name = "estimated_hours")
    private Double estimatedHours;

    @Column(name = "actual_hours")
    private Double actualHours;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    public enum TaskType { PREVENTIVE, CORRECTIVE }
    public enum Priority { NIEDRIG, NORMAL, HOCH, KRITISCH }
    public enum TaskStatus { OFFEN, IN_ARBEIT, ABGESCHLOSSEN, ABGEBROCHEN }

    // --- Getter / Setter ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSapOrderNumber() { return sapOrderNumber; }
    public void setSapOrderNumber(String s) { this.sapOrderNumber = s; }

    public String getEquipmentName() { return equipmentName; }
    public void setEquipmentName(String e) { this.equipmentName = e; }

    public String getEquipmentNumber() { return equipmentNumber; }
    public void setEquipmentNumber(String e) { this.equipmentNumber = e; }

    public String getDescription() { return description; }
    public void setDescription(String d) { this.description = d; }

    public TaskType getType() { return type; }
    public void setType(TaskType type) { this.type = type; }

    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }

    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public String getAssignedTeam() { return assignedTeam; }
    public void setAssignedTeam(String t) { this.assignedTeam = t; }

    public Double getEstimatedHours() { return estimatedHours; }
    public void setEstimatedHours(Double h) { this.estimatedHours = h; }

    public Double getActualHours() { return actualHours; }
    public void setActualHours(Double h) { this.actualHours = h; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime c) { this.completedAt = c; }
}
