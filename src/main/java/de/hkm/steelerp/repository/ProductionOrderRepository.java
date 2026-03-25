package de.hkm.steelerp.repository;

import de.hkm.steelerp.model.ProductionOrder;
import de.hkm.steelerp.model.ProductionOrder.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository fuer Fertigungsauftraege.
 */
@Repository
public interface ProductionOrderRepository extends JpaRepository<ProductionOrder, Long> {

    Optional<ProductionOrder> findBySapOrderNumber(String sapOrderNumber);

    List<ProductionOrder> findByStatus(OrderStatus status);

    List<ProductionOrder> findByBlastFurnaceIdAndStatus(Integer blastFurnaceId, OrderStatus status);

    List<ProductionOrder> findBySteelGrade(String steelGrade);

    /**
     * Aktive Auftraege fuer einen bestimmten Hochofen.
     */
    @Query("SELECT po FROM ProductionOrder po WHERE po.blastFurnaceId = :furnaceId "
         + "AND po.status = 'IN_PRODUKTION' ORDER BY po.plannedStart ASC")
    List<ProductionOrder> findActiveByFurnace(@Param("furnaceId") Integer furnaceId);

    /**
     * Auftraege, die in einem Zeitraum geplant sind.
     */
    @Query("SELECT po FROM ProductionOrder po "
         + "WHERE po.plannedStart >= :from AND po.plannedEnd <= :to "
         + "ORDER BY po.plannedStart ASC")
    List<ProductionOrder> findByPlannedPeriod(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    /**
     * Gesamttonnage pro Stahlsorte im angegebenen Zeitraum.
     */
    @Query("SELECT po.steelGrade, SUM(po.actualTonnage) FROM ProductionOrder po "
         + "WHERE po.status = 'ABGESCHLOSSEN' "
         + "AND po.actualEnd >= :from AND po.actualEnd <= :to "
         + "GROUP BY po.steelGrade")
    List<Object[]> sumTonnageBySteelGrade(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}
