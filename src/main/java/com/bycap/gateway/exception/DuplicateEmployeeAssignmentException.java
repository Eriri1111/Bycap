package com.bycap.gateway.exception;

/**
 * Se lanza cuando el empleado ya está asignado a ese local.
 *
 * <p>SOLID: SRP, representa un único tipo de error.</p>
 */
public class DuplicateEmployeeAssignmentException extends RuntimeException {

    /**
     * Crea la excepción con el empleado y el local repetidos.
     *
     * @param employeeName nombre del empleado
     * @param locationCode código del local
     */
    public DuplicateEmployeeAssignmentException(String employeeName, String locationCode) {
        super(employeeName + " ya trabaja en el local " + locationCode + ".");
    }
}
