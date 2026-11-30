package com.bycap.gateway.exception;

import java.util.UUID;

/**
 * Se lanza cuando no existe el empleado solicitado.
 *
 * <p>SOLID: SRP, representa un único tipo de error.</p>
 */
public class EmployeeNotFoundException extends RuntimeException {

    /**
     * Crea la excepción con el id que no se encontró.
     *
     * @param employeeId id del empleado buscado
     */
    public EmployeeNotFoundException(UUID employeeId) {
        super("No existe un empleado con el id " + employeeId + ".");
    }
}
