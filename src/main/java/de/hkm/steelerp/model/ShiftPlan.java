package de.hkm.steelerp.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Schichtplan fuer einen Produktionsbereich.
 *
 * HKM arbeitet im 3-Schicht-Konti-Betrieb (Frueh, Spaet, Nacht).
 * Der Schichtplan wird woechentlich aus SAP HR uebernommen.
 */
@Entity
@Table(name = "shift_plan", schema = "prod")
public class ShiftPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Schichtdatum */
    @Column(nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(name = "shift_type", nullable = false)
    private ShiftType shiftType;

    /** Bereich, z.B. "Hochofen", "Stahlwerk", "Warmwalzwerk" */
    @Column(name = "department", nullable = false)
    private String department;

    /** Schichtleiter (Personalnummer) */
    @Column(name = "shift_leader_id")
    private String shiftLeaderId;

    /** Name des Schichtleiters */
    @Column(name = "shift_leader_name")
    private String shiftLeaderName;

    /** Anzahl geplanter Mitarbeiter */
    @Column(name = "planned_headcount")
    private Integer plannedHeadcount;

    /** Anzahl tatsaechlich anwesender Mitarbeiter */
    @Column(name = "actual_headcount")
    private Integer actualHeadcount;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    /** Bemerkungen (z.B. Sonderfahrweise, Revisionen) */
    @Column(length = 500)
    private String remarks;

    public enum ShiftType {
        FRUEH, SPAET, NACHT
    }

    // --- Getter / Setter ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public ShiftType getShiftType() { return shiftType; }
    public void setShiftType(ShiftType shiftType) { this.shiftType = shiftType; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getShiftLeaderId() { return shiftLeaderId; }
    public void setShiftLeaderId(String id) { this.shiftLeaderId = id; }

    public String getShiftLeaderName() { return shiftLeaderName; }
    public void setShiftLeaderName(String name) { this.shiftLeaderName = name; }

    public Integer getPlannedHeadcount() { return plannedHeadcount; }
    public void setPlannedHeadcount(Integer h) { this.plannedHeadcount = h; }

    public Integer getActualHeadcount() { return actualHeadcount; }
    public void setActualHeadcount(Integer h) { this.actualHeadcount = h; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
