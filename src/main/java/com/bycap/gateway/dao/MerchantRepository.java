package com.bycap.gateway.dao;

import com.bycap.gateway.model.Merchant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Repositorio JPA de los comercios (Merchant).
 *
 * <p>GRASP: Pure Fabrication, separa el acceso a la base de datos del modelo.</p>
 */
@Repository
public interface MerchantRepository extends JpaRepository<Merchant, UUID> {
}
