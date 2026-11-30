package com.bycap.gateway.exception;

/**
 * Se lanza cuando una asignación de empleado a local no cumple las reglas,
 * por ejemplo si pertenecen a comercios distintos.
 *
 * <p>SOLID: SRP, representa un único tipo de error.</p>
 */
public class InvalidEmployeeLocationAssignmentException extends RuntimeException {

    /**
     * Crea la excepción con el motivo del rechazo.
     *
     * @param message motivo por el que no se puede hacer la asignación
     */
    public InvalidEmployeeLocationAssignmentException(String message) {
        super(message);
    }
}
