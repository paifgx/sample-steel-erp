package de.hkm.steelerp.repository;

import de.hkm.steelerp.model.QualityMeasurement;
import de.hkm.steelerp.model.QualityMeasurement.QualityResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository fuer Qualitaetsmessungen an Brammen.
 */
@Repository
public interface QualityMeasurementRepository extends JpaRepository<QualityMeasurement, Long> {

    Optional<QualityMeasurement> findBySlabId(String slabId);

    List<QualityMeasurement> findByResult(QualityResult result);

    List<QualityMeasurement> findByProductionOrderId(Long productionOrderId);

    /**
     * Messungen mit Oberflaechenscore unter einem Schwellwert.
     */
    List<QualityMeasurement> findBySurfaceScoreLessThan(Double threshold);

    /**
     * Brammen, bei denen der Kohlenstoffgehalt zu hoch ist.
     */
    @Query("SELECT qm FROM QualityMeasurement qm "
         + "WHERE qm.carbonPercent > :maxCarbon "
         + "AND qm.measuredAt >= :since "
         + "ORDER BY qm.measuredAt DESC")
    List<QualityMeasurement> findWithExcessiveCarbon(
            @Param("maxCarbon") Double maxCarbon,
            @Param("since") LocalDateTime since);

    /**
     * Ausschussquote: Anteil AUSSCHUSS an Gesamtmessungen im Zeitraum.
     */
    @Query("SELECT COUNT(qm) FROM QualityMeasurement qm "
         + "WHERE qm.result = 'AUSSCHUSS' "
         + "AND qm.measuredAt >= :from AND qm.measuredAt <= :to")
    Long countScrapInPeriod(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}
