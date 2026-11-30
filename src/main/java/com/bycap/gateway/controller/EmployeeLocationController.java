package com.bycap.gateway.controller;

import com.bycap.gateway.dto.EmployeeLocationResponseDTO;
import com.bycap.gateway.service.EmployeeLocationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * API REST para asignar y retirar empleados de un local.
 *
 * <p>GRASP: Controller, recibe las peticiones HTTP y las delega al servicio.
 * SOLID: SRP, no tiene reglas de negocio.</p>
 */
@RestController
@RequestMapping("/api/locations/{locationId}/employees")
public class EmployeeLocationController {

    private final EmployeeLocationService assignmentService;

    /**
     * Crea el controlador con el servicio de asignaciones.
     *
     * @param assignmentService servicio de asignaciones
     */
    public EmployeeLocationController(EmployeeLocationService assignmentService) {
        this.assignmentService = assignmentService;
    }

    /**
     * Asigna un empleado a un local.
     *
     * @param locationId id del local
     * @param employeeId id del empleado
     * @return asignación creada con código 201
     */
    @PostMapping("/{employeeId}")
    public ResponseEntity<EmployeeLocationResponseDTO> assign(@PathVariable("locationId") UUID locationId,
                                                              @PathVariable("employeeId") UUID employeeId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assignmentService.assign(locationId, employeeId));
    }

    /**
     * Lista los empleados asignados a un local.
     *
     * @param locationId id del local
     * @return asignaciones activas del local
     */
    @GetMapping
    public ResponseEntity<List<EmployeeLocationResponseDTO>> list(@PathVariable("locationId") UUID locationId) {
        return ResponseEntity.ok(assignmentService.listByLocation(locationId));
    }

    /**
     * Retira a un empleado de un local.
     *
     * @param locationId id del local
     * @param employeeId id del empleado
     * @return asignación desactivada
     */
    @DeleteMapping("/{employeeId}")
    public ResponseEntity<EmployeeLocationResponseDTO> unassign(@PathVariable("locationId") UUID locationId,
                                                                @PathVariable("employeeId") UUID employeeId) {
        return ResponseEntity.ok(assignmentService.unassign(locationId, employeeId));
    }
}
