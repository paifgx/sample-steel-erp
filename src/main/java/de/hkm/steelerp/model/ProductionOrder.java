package de.hkm.steelerp.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Fertigungsauftrag (FA) fuer die Stahlproduktion.
 *
 * Wird aus SAP uebernommen und lokal um Produktionsdaten ergaenzt.
 * Ein FA durchlaeuft die Phasen: GEPLANT -> IN_PRODUKTION -> ABGESCHLOSSEN.
 */
@Entity
@Table(name = "production_order", schema = "prod")
public class ProductionOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** SAP-Auftragsnummer, z.B. "FA-2025-003471" */
    @Column(name = "sap_order_number", unique = true, nullable = false)
    private String sapOrderNumber;

    /** SAP-Materialnummer des Zielprodukts */
    @Column(name = "material_number", nullable = false)
    private String materialNumber;

    /** Stahlsorte, z.B. "S355J2", "S235JR" */
    @Column(name = "steel_grade", nullable = false)
    private String steelGrade;

    /** Geplante Tonnage */
    @Column(name = "target_tonnage")
    private Double targetTonnage;

    /** Tatsaechlich produzierte Tonnage */
    @Column(name = "actual_tonnage")
    private Double actualTonnage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.GEPLANT;

    @Column(name = "planned_start")
    private LocalDateTime plannedStart;

    @Column(name = "planned_end")
    private LocalDateTime plannedEnd;

    @Column(name = "actual_start")
    private LocalDateTime actualStart;

    @Column(name = "actual_end")
    private LocalDateTime actualEnd;

    /** Nummer des Hochofens (1-3) */
    @Column(name = "blast_furnace_id")
    private Integer blastFurnaceId;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    public enum OrderStatus {
        GEPLANT, IN_PRODUKTION, ABGESCHLOSSEN, STORNIERT
    }

    // --- Getter / Setter ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSapOrderNumber() { return sapOrderNumber; }
    public void setSapOrderNumber(String sapOrderNumber) { this.sapOrderNumber = sapOrderNumber; }

    public String getMaterialNumber() { return materialNumber; }
    public void setMaterialNumber(String materialNumber) { this.materialNumber = materialNumber; }

    public String getSteelGrade() { return steelGrade; }
    public void setSteelGrade(String steelGrade) { this.steelGrade = steelGrade; }

    public Double getTargetTonnage() { return targetTonnage; }
    public void setTargetTonnage(Double targetTonnage) { this.targetTonnage = targetTonnage; }

    public Double getActualTonnage() { return actualTonnage; }
    public void setActualTonnage(Double actualTonnage) { this.actualTonnage = actualTonnage; }

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }

    public LocalDateTime getPlannedStart() { return plannedStart; }
    public void setPlannedStart(LocalDateTime plannedStart) { this.plannedStart = plannedStart; }

    public LocalDateTime getPlannedEnd() { return plannedEnd; }
    public void setPlannedEnd(LocalDateTime plannedEnd) { this.plannedEnd = plannedEnd; }

    public LocalDateTime getActualStart() { return actualStart; }
    public void setActualStart(LocalDateTime actualStart) { this.actualStart = actualStart; }

    public LocalDateTime getActualEnd() { return actualEnd; }
    public void setActualEnd(LocalDateTime actualEnd) { this.actualEnd = actualEnd; }

    public Integer getBlastFurnaceId() { return blastFurnaceId; }
    public void setBlastFurnaceId(Integer blastFurnaceId) { this.blastFurnaceId = blastFurnaceId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
