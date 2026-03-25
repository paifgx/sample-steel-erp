package de.hkm.steelerp.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Qualitaetsmessung an einer Bramme (Slab).
 *
 * Erfasst Dicke, Oberflaechenqualitaet und chemische Zusammensetzung.
 * Die Messung wird im Labor oder inline am Strang durchgefuehrt.
 */
@Entity
@Table(name = "quality_measurement", schema = "prod")
public class QualityMeasurement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Zugehoeriger Fertigungsauftrag */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_order_id")
    private ProductionOrder productionOrder;

    /** Brammen-Identifikator, z.B. "BRM-2025-08-00471" */
    @Column(name = "slab_id", nullable = false)
    private String slabId;

    /** Gemessene Dicke der Bramme in mm */
    @Column(name = "thickness_mm")
    private Double thicknessMm;

    /** Oberflaechenqualitaet (Score 1-10, 10 = fehlerfrei) */
    @Column(name = "surface_score")
    private Double surfaceScore;

    /** Kohlenstoffgehalt in Prozent */
    @Column(name = "carbon_percent")
    private Double carbonPercent;

    /** Schwefelgehalt in Prozent */
    @Column(name = "sulfur_percent")
    private Double sulfurPercent;

    /** Phosphorgehalt in Prozent */
    @Column(name = "phosphorus_percent")
    private Double phosphorusPercent;

    /** Mangan-Gehalt in Prozent */
    @Column(name = "manganese_percent")
    private Double manganesePercent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QualityResult result = QualityResult.AUSSTEHEND;

    /** Freitext-Bemerkung des Labormitarbeiters */
    @Column(length = 1000)
    private String remarks;

    @Column(name = "measured_at")
    private LocalDateTime measuredAt = LocalDateTime.now();

    @Column(name = "measured_by")
    private String measuredBy;

    public enum QualityResult {
        AUSSTEHEND, BESTANDEN, NACHARBEIT, AUSSCHUSS
    }

    // --- Getter / Setter ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ProductionOrder getProductionOrder() { return productionOrder; }
    public void setProductionOrder(ProductionOrder po) { this.productionOrder = po; }

    public String getSlabId() { return slabId; }
    public void setSlabId(String slabId) { this.slabId = slabId; }

    public Double getThicknessMm() { return thicknessMm; }
    public void setThicknessMm(Double thicknessMm) { this.thicknessMm = thicknessMm; }

    public Double getSurfaceScore() { return surfaceScore; }
    public void setSurfaceScore(Double surfaceScore) { this.surfaceScore = surfaceScore; }

    public Double getCarbonPercent() { return carbonPercent; }
    public void setCarbonPercent(Double carbonPercent) { this.carbonPercent = carbonPercent; }

    public Double getSulfurPercent() { return sulfurPercent; }
    public void setSulfurPercent(Double sulfurPercent) { this.sulfurPercent = sulfurPercent; }

    public Double getPhosphorusPercent() { return phosphorusPercent; }
    public void setPhosphorusPercent(Double p) { this.phosphorusPercent = p; }

    public Double getManganesePercent() { return manganesePercent; }
    public void setManganesePercent(Double m) { this.manganesePercent = m; }

    public QualityResult getResult() { return result; }
    public void setResult(QualityResult result) { this.result = result; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDateTime getMeasuredAt() { return measuredAt; }
    public void setMeasuredAt(LocalDateTime measuredAt) { this.measuredAt = measuredAt; }

    public String getMeasuredBy() { return measuredBy; }
    public void setMeasuredBy(String measuredBy) { this.measuredBy = measuredBy; }
}
