package de.hkm.steelerp.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Telemetrie-Messwert eines Hochofens.
 *
 * Wird alle 5 Sekunden vom OPC-UA-Gateway gelesen und umfasst
 * Temperatur, Druck, Gasvolumen und Windmenge.
 */
@Entity
@Table(name = "blast_furnace_reading", schema = "prod")
public class BlastFurnaceReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Hochofen-Nummer (1, 2 oder 3) */
    @Column(name = "furnace_id", nullable = false)
    private Integer furnaceId;

    /** Kerntemperatur in Grad Celsius */
    @Column(name = "temperature_celsius", nullable = false)
    private Double temperatureCelsius;

    /** Innendruck in bar */
    @Column(name = "pressure_bar")
    private Double pressureBar;

    /** Gichtgas-Volumenstrom in m3/h */
    @Column(name = "gas_volume_m3h")
    private Double gasVolumeM3h;

    /** Heisswind-Temperatur in Grad Celsius */
    @Column(name = "hot_blast_temp_celsius")
    private Double hotBlastTempCelsius;

    /** Windmenge in Nm3/min */
    @Column(name = "wind_volume_nm3min")
    private Double windVolumeNm3min;

    /** Sensor-Status: OK, WARNUNG, STOERUNG */
    @Column(name = "sensor_status")
    private String sensorStatus = "OK";

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt = LocalDateTime.now();

    // --- Getter / Setter ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getFurnaceId() { return furnaceId; }
    public void setFurnaceId(Integer furnaceId) { this.furnaceId = furnaceId; }

    public Double getTemperatureCelsius() { return temperatureCelsius; }
    public void setTemperatureCelsius(Double t) { this.temperatureCelsius = t; }

    public Double getPressureBar() { return pressureBar; }
    public void setPressureBar(Double p) { this.pressureBar = p; }

    public Double getGasVolumeM3h() { return gasVolumeM3h; }
    public void setGasVolumeM3h(Double g) { this.gasVolumeM3h = g; }

    public Double getHotBlastTempCelsius() { return hotBlastTempCelsius; }
    public void setHotBlastTempCelsius(Double t) { this.hotBlastTempCelsius = t; }

    public Double getWindVolumeNm3min() { return windVolumeNm3min; }
    public void setWindVolumeNm3min(Double w) { this.windVolumeNm3min = w; }

    public String getSensorStatus() { return sensorStatus; }
    public void setSensorStatus(String sensorStatus) { this.sensorStatus = sensorStatus; }

    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }
}
