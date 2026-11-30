package com.bycap.gateway.dao;

import com.bycap.gateway.model.EmployeeLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repositorio JPA de las asignaciones de empleados a locales (EmployeeLocation).
 *
 * <p>GRASP: Pure Fabrication, separa el acceso a la base de datos del modelo.</p>
 */
@Repository
public interface EmployeeLocationRepository extends JpaRepository<EmployeeLocation, UUID> {

    /**
     * Busca la asignación de un empleado a un local, esté activa o no.
     *
     * @param employeeId         id del empleado
     * @param businessLocationId id del local
     * @return la asignación, si existe
     */
    Optional<EmployeeLocation> findByEmployeeIdAndBusinessLocationId(UUID employeeId, UUID businessLocationId);

    /**
     * Lista las asignaciones activas de un local, de la más antigua a la más reciente.
     *
     * @param businessLocationId id del local
     * @return asignaciones activas del local
     */
    List<EmployeeLocation> findByBusinessLocationIdAndActiveTrueOrderByAssignedAtAsc(UUID businessLocationId);
}
