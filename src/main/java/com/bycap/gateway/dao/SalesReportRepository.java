package com.bycap.gateway.dao;

import com.bycap.gateway.model.Transaction;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Consultas de solo lectura sobre las transacciones para los reportes de ventas.
 *
 * <p>Extiende {@link Repository} y no {@code JpaRepository} porque el reporte
 * solo lee: no expone métodos para guardar ni borrar. Así tampoco se modifica
 * {@link TransactionRepository}.
 * Spring Data lo detecta solo por extender {@link Repository}.
 * GRASP: Pure Fabrication. SOLID: ISP.</p>
 */
public interface SalesReportRepository extends Repository<Transaction, UUID> {

    /**
     * Busca las transacciones de un comercio creadas dentro de un rango,
     * de la más antigua a la más reciente.
     *
     * @param merchantId id del comercio
     * @param start      primer instante incluido
     * @param end        primer instante que ya no se incluye
     * @return transacciones del rango
     */
    @Query("""
            SELECT t FROM Transaction t
            WHERE t.merchantId = :merchantId
              AND t.createdAt >= :start
              AND t.createdAt < :end
            ORDER BY t.createdAt ASC
            """)
    List<Transaction> findByMerchantInRange(@Param("merchantId") UUID merchantId,
                                            @Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end);
}
