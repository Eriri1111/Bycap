package com.bycap.gateway.service;

import com.bycap.gateway.dao.BusinessLocationRepository;
import com.bycap.gateway.dao.EmployeeLocationRepository;
import com.bycap.gateway.dao.EmployeeRepository;
import com.bycap.gateway.dto.EmployeeLocationResponseDTO;
import com.bycap.gateway.exception.BusinessLocationNotFoundException;
import com.bycap.gateway.exception.DuplicateEmployeeAssignmentException;
import com.bycap.gateway.exception.EmployeeAssignmentNotFoundException;
import com.bycap.gateway.exception.EmployeeNotFoundException;
import com.bycap.gateway.exception.InvalidEmployeeLocationAssignmentException;
import com.bycap.gateway.model.BusinessLocation;
import com.bycap.gateway.model.Employee;
import com.bycap.gateway.model.EmployeeLocation;
import com.bycap.gateway.model.LocationStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Caso de uso "asignar empleados a un local": decide quién trabaja en cada
 * tienda, restaurante o gasolinera del comercio.
 *
 * <p>GRASP: Controller del caso de uso y Pure Fabrication.
 * SOLID: SRP, solo coordina las asignaciones; DIP, depende de los
 * repositorios que Spring le inyecta.</p>
 */
@Service
public class EmployeeLocationService {

    private final EmployeeLocationRepository assignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final BusinessLocationRepository locationRepository;

    /**
     * Crea el servicio con sus repositorios.
     *
     * @param assignmentRepository repositorio de asignaciones
     * @param employeeRepository   repositorio de empleados
     * @param locationRepository   repositorio de locales
     */
    public EmployeeLocationService(EmployeeLocationRepository assignmentRepository,
                                   EmployeeRepository employeeRepository,
                                   BusinessLocationRepository locationRepository) {
        this.assignmentRepository = assignmentRepository;
        this.employeeRepository = employeeRepository;
        this.locationRepository = locationRepository;
    }

    /**
     * Asigna un empleado activo a un local que no esté cerrado; si ya estuvo
     * asignado antes, reactiva esa asignación.
     *
     * @param locationId id del local
     * @param employeeId id del empleado
     * @return asignación activa
     * @throws BusinessLocationNotFoundException          si el local no existe
     * @throws EmployeeNotFoundException                  si el empleado no existe
     * @throws IllegalStateException                      si el local está cerrado o el empleado inactivo
     * @throws InvalidEmployeeLocationAssignmentException si son de comercios distintos
     * @throws DuplicateEmployeeAssignmentException       si el empleado ya está asignado al local
     */
    @Transactional
    public EmployeeLocationResponseDTO assign(UUID locationId, UUID employeeId) {
        BusinessLocation location = locationRepository.findById(locationId)
                .orElseThrow(() -> new BusinessLocationNotFoundException(locationId));
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        if (location.getStatus() == LocationStatus.CLOSED) {
            throw new IllegalStateException("No se pueden asignar empleados a un local cerrado.");
        }
        if (!employee.isActive()) {
            throw new IllegalStateException(employee.getFullName() + " está inactivo y no se puede asignar.");
        }
        if (!employee.getMerchantId().equals(location.getMerchant().getId())) {
            throw new InvalidEmployeeLocationAssignmentException(
                    "El empleado y el local pertenecen a comercios distintos.");
        }

        Optional<EmployeeLocation> existing =
                assignmentRepository.findByEmployeeIdAndBusinessLocationId(employeeId, locationId);
        if (existing.isPresent() && existing.get().isActive()) {
            throw new DuplicateEmployeeAssignmentException(employee.getFullName(), location.getCode());
        }

        EmployeeLocation assignment = existing.orElseGet(() -> new EmployeeLocation(employee, location));
        assignment.reactivate();
        return EmployeeLocationResponseDTO.from(assignmentRepository.save(assignment));
    }

    /**
     * Lista los empleados que trabajan actualmente en un local.
     *
     * @param locationId id del local
     * @return asignaciones activas del local
     * @throws BusinessLocationNotFoundException si el local no existe
     */
    @Transactional(readOnly = true)
    public List<EmployeeLocationResponseDTO> listByLocation(UUID locationId) {
        if (!locationRepository.existsById(locationId)) {
            throw new BusinessLocationNotFoundException(locationId);
        }
        return assignmentRepository.findByBusinessLocationIdAndActiveTrueOrderByAssignedAtAsc(locationId).stream()
                .map(EmployeeLocationResponseDTO::from)
                .toList();
    }

    /**
     * Retira a un empleado de un local; la asignación se conserva como historial.
     *
     * @param locationId id del local
     * @param employeeId id del empleado
     * @return asignación desactivada
     * @throws EmployeeAssignmentNotFoundException si el empleado no está asignado al local
     */
    @Transactional
    public EmployeeLocationResponseDTO unassign(UUID locationId, UUID employeeId) {
        EmployeeLocation assignment = assignmentRepository.findByEmployeeIdAndBusinessLocationId(employeeId, locationId)
                .filter(EmployeeLocation::isActive)
                .orElseThrow(EmployeeAssignmentNotFoundException::new);
        assignment.deactivate();
        return EmployeeLocationResponseDTO.from(assignmentRepository.save(assignment));
    }
}
