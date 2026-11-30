package com.bycap.gateway.dto;

import com.bycap.gateway.model.Employee;
import com.bycap.gateway.model.EmployeeLocation;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Datos de salida de la asignación de un empleado a un local.
 *
 * @param id             id de la asignación
 * @param employeeId     id del empleado
 * @param employeeName   nombre completo del empleado
 * @param employeeEmail  correo del empleado
 * @param employeeRole   rol del empleado
 * @param locationId     id del local
 * @param locationCode   código del local
 * @param locationName   nombre del local
 * @param assignedAt     fecha en que se hizo la asignación
 * @param active         {@code true} si el empleado sigue asignado
 */
public record EmployeeLocationResponseDTO(
        UUID id,
        UUID employeeId,
        String employeeName,
        String employeeEmail,
        String employeeRole,
        UUID locationId,
        String locationCode,
        String locationName,
        LocalDateTime assignedAt,
        boolean active
) {

    /**
     * Convierte una entidad de asignación en su DTO de salida.
     *
     * @param assignment entidad de la asignación
     * @return DTO con los datos de la asignación
     */
    public static EmployeeLocationResponseDTO from(EmployeeLocation assignment) {
        Employee employee = assignment.getEmployee();
        return new EmployeeLocationResponseDTO(
                assignment.getId(),
                employee.getId(),
                employee.getFullName(),
                employee.getEmail(),
                employee.getRole().name(),
                assignment.getBusinessLocation().getId(),
                assignment.getBusinessLocation().getCode(),
                assignment.getBusinessLocation().getName(),
                assignment.getAssignedAt(),
                assignment.isActive()
        );
    }
}
