package com.bycap.gateway.dao;

import com.bycap.gateway.model.BusinessLocation;
import com.bycap.gateway.model.BusinessType;
import com.bycap.gateway.model.LocationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repositorio JPA de los locales (BusinessLocation) de cada comercio.
 *
 * <p>GRASP: Pure Fabrication, separa el acceso a la base de datos del modelo.</p>
 */
@Repository
public interface BusinessLocationRepository extends JpaRepository<BusinessLocation, UUID> {

    /**
     * Busca los locales de un comercio, filtrando por estado y tipo si se indican.
     *
     * @param merchantId   id del comercio
     * @param status       estado del local, o {@code null} para no filtrar
     * @param businessType tipo de negocio, o {@code null} para no filtrar
     * @return locales encontrados, ordenados por nombre
     */
    @Query("""
            SELECT l FROM BusinessLocation l
            WHERE l.merchant.id = :merchantId
              AND (:status IS NULL OR l.status = :status)
              AND (:businessType IS NULL OR l.businessType = :businessType)
            ORDER BY l.name ASC
            """)
    List<BusinessLocation> search(@Param("merchantId") UUID merchantId,
                                  @Param("status") LocationStatus status,
                                  @Param("businessType") BusinessType businessType);

    /**
     * Indica si un comercio ya tiene un local con ese código.
     *
     * @param merchantId id del comercio
     * @param code       código del local
     * @return {@code true} si el código ya está en uso en ese comercio
     */
    boolean existsByMerchantIdAndCodeIgnoreCase(UUID merchantId, String code);
}
