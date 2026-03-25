package de.hkm.steelerp.repository;

import de.hkm.steelerp.model.EnergyReading;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository fuer Energieverbrauchsmessungen.
 *
 * Unterstuetzt Abfragen fuer das Energiemanagement (ISO 50001)
 * und die Kostenstellen-Zuordnung.
 */
@Repository
public interface EnergyReadingRepository extends JpaRepository<EnergyReading, Long> {

    List<EnergyReading> findByAreaName(String areaName);

    List<EnergyReading> findByAreaNameAndIntervalStartBetween(
            String areaName, LocalDateTime from, LocalDateTime to);

    /**
     * Gesamtstromverbrauch pro Bereich in einem Zeitraum.
     */
    @Query("SELECT er.areaName, SUM(er.electricityKwh) FROM EnergyReading er "
         + "WHERE er.intervalStart >= :from AND er.intervalEnd <= :to "
         + "GROUP BY er.areaName ORDER BY SUM(er.electricityKwh) DESC")
    List<Object[]> sumElectricityByArea(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    /**
     * Gasverbrauch pro Kostenstelle (fuer SAP CO-Buchung).
     */
    @Query("SELECT er.costCenter, "
         + "SUM(er.naturalGasM3), SUM(er.blastFurnaceGasM3) "
         + "FROM EnergyReading er "
         + "WHERE er.intervalStart >= :from AND er.intervalEnd <= :to "
         + "GROUP BY er.costCenter")
    List<Object[]> sumGasByCostCenter(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    /**
     * Spitzenlast: Maximaler 15-Minuten-Stromverbrauch im Zeitraum.
     */
    @Query("SELECT MAX(er.electricityKwh) FROM EnergyReading er "
         + "WHERE er.areaName = :area "
         + "AND er.intervalStart >= :from AND er.intervalEnd <= :to")
    Double findPeakElectricity(
            @Param("area") String area,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}
