package de.hkm.steelerp.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Energieverbrauchsmessung fuer ein Aggregat oder einen Bereich.
 *
 * Erfasst Strom (kWh), Gas (m3), Druckluft (Nm3) und Dampf (t)
 * in 15-Minuten-Intervallen. Dient zur Kostenrechnung und
 * zum Energiemanagement nach ISO 50001.
 */
@Entity
@Table(name = "energy_reading", schema = "prod")
public class EnergyReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Messbereich, z.B. "Hochofen 1", "Walzwerk Antrieb", "Druckluftstation" */
    @Column(name = "area_name", nullable = false)
    private String areaName;

    /** SAP-Kostenstellennummer */
    @Column(name = "cost_center")
    private String costCenter;

    /** Elektrischer Energieverbrauch in kWh */
    @Column(name = "electricity_kwh")
    private Double electricityKwh;

    /** Erdgasverbrauch in m3 */
    @Column(name = "natural_gas_m3")
    private Double naturalGasM3;

    /** Gichtgasverbrauch in m3 (Eigengas aus dem Hochofen) */
    @Column(name = "blast_furnace_gas_m3")
    private Double blastFurnaceGasM3;

    /** Druckluftverbrauch in Nm3 */
    @Column(name = "compressed_air_nm3")
    private Double compressedAirNm3;

    /** Dampfverbrauch in Tonnen */
    @Column(name = "steam_tons")
    private Double steamTons;

    /** Beginn des Messintervalls */
    @Column(name = "interval_start", nullable = false)
    private LocalDateTime intervalStart;

    /** Ende des Messintervalls */
    @Column(name = "interval_end", nullable = false)
    private LocalDateTime intervalEnd;

    @Column(name = "recorded_at")
    private LocalDateTime recordedAt = LocalDateTime.now();

    // --- Getter / Setter ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getAreaName() { return areaName; }
    public void setAreaName(String a) { this.areaName = a; }

    public String getCostCenter() { return costCenter; }
    public void setCostCenter(String c) { this.costCenter = c; }

    public Double getElectricityKwh() { return electricityKwh; }
    public void setElectricityKwh(Double e) { this.electricityKwh = e; }

    public Double getNaturalGasM3() { return naturalGasM3; }
    public void setNaturalGasM3(Double g) { this.naturalGasM3 = g; }

    public Double getBlastFurnaceGasM3() { return blastFurnaceGasM3; }
    public void setBlastFurnaceGasM3(Double g) { this.blastFurnaceGasM3 = g; }

    public Double getCompressedAirNm3() { return compressedAirNm3; }
    public void setCompressedAirNm3(Double c) { this.compressedAirNm3 = c; }

    public Double getSteamTons() { return steamTons; }
    public void setSteamTons(Double s) { this.steamTons = s; }

    public LocalDateTime getIntervalStart() { return intervalStart; }
    public void setIntervalStart(LocalDateTime s) { this.intervalStart = s; }

    public LocalDateTime getIntervalEnd() { return intervalEnd; }
    public void setIntervalEnd(LocalDateTime e) { this.intervalEnd = e; }

    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime r) { this.recordedAt = r; }
}
