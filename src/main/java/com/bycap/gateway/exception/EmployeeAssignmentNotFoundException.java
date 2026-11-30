package com.bycap.gateway.exception;

/**
 * Se lanza al retirar a un empleado de un local en el que no está asignado.
 *
 * <p>SOLID: SRP, representa un único tipo de error.</p>
 */
public class EmployeeAssignmentNotFoundException extends RuntimeException {

    /**
     * Crea la excepción con el mensaje estándar.
     */
    public EmployeeAssignmentNotFoundException() {
        super("El empleado no está asignado a este local.");
    }
}
