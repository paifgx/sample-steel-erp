package de.hkm.steelerp.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Coil (Warmband-Rolle) als Endprodukt der Warmwalzstrasse.
 *
 * Ein Coil entsteht aus einer Bramme und wird anhand von Gewicht,
 * Breite und Dicke identifiziert. Die Coil-Nummer wird fuer die
 * Lager- und Versandlogistik verwendet.
 */
@Entity
@Table(name = "coil", schema = "prod")
public class Coil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Eindeutige Coil-Nummer, z.B. "C-2025-00891" */
    @Column(name = "coil_number", unique = true, nullable = false)
    private String coilNumber;

    /** Brammen-ID, aus der das Coil gewalzt wurde */
    @Column(name = "slab_id")
    private String slabId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_order_id")
    private ProductionOrder productionOrder;

    /** Stahlsorte */
    @Column(name = "steel_grade")
    private String steelGrade;

    /** Gewicht in Tonnen */
    @Column(name = "weight_tons")
    private Double weightTons;

    /** Breite in mm */
    @Column(name = "width_mm")
    private Double widthMm;

    /** Dicke in mm */
    @Column(name = "thickness_mm")
    private Double thicknessMm;

    /** Lagerort-Code, z.B. "HRL-A-12-03" (Hochregallager A, Reihe 12, Platz 3) */
    @Column(name = "storage_location")
    private String storageLocation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CoilStatus status = CoilStatus.PRODUZIERT;

    @Column(name = "produced_at")
    private LocalDateTime producedAt = LocalDateTime.now();

    @Column(name = "shipped_at")
    private LocalDateTime shippedAt;

    public enum CoilStatus {
        PRODUZIERT, GEPRUEFT, EINGELAGERT, VERSANDBEREIT, VERSANDT
    }

    // --- Getter / Setter ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCoilNumber() { return coilNumber; }
    public void setCoilNumber(String c) { this.coilNumber = c; }

    public String getSlabId() { return slabId; }
    public void setSlabId(String s) { this.slabId = s; }

    public ProductionOrder getProductionOrder() { return productionOrder; }
    public void setProductionOrder(ProductionOrder po) { this.productionOrder = po; }

    public String getSteelGrade() { return steelGrade; }
    public void setSteelGrade(String sg) { this.steelGrade = sg; }

    public Double getWeightTons() { return weightTons; }
    public void setWeightTons(Double w) { this.weightTons = w; }

    public Double getWidthMm() { return widthMm; }
    public void setWidthMm(Double w) { this.widthMm = w; }

    public Double getThicknessMm() { return thicknessMm; }
    public void setThicknessMm(Double t) { this.thicknessMm = t; }

    public String getStorageLocation() { return storageLocation; }
    public void setStorageLocation(String sl) { this.storageLocation = sl; }

    public CoilStatus getStatus() { return status; }
    public void setStatus(CoilStatus status) { this.status = status; }

    public LocalDateTime getProducedAt() { return producedAt; }
    public void setProducedAt(LocalDateTime p) { this.producedAt = p; }

    public LocalDateTime getShippedAt() { return shippedAt; }
    public void setShippedAt(LocalDateTime s) { this.shippedAt = s; }
}
