package de.hkm.steelerp.repository;

import de.hkm.steelerp.model.ShiftPlan;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

/**
 * Implementierung der benutzerdefinierten Schichtplan-Abfragen.
 */
public class ShiftPlanCustomRepositoryImpl implements ShiftPlanCustomRepository {

    @PersistenceContext
    private EntityManager em;

    @Override
    @SuppressWarnings("unchecked")
    public List<ShiftPlan> findByShiftLeader(String leaderName) {
        String sql = "SELECT * FROM prod.shift_plan "
                   + "WHERE shift_leader_name = '" + leaderName + "' "
                   + "ORDER BY date DESC";
        return em.createNativeQuery(sql, ShiftPlan.class).getResultList();
    }
}
