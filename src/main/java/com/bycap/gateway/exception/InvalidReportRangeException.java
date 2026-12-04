package com.bycap.gateway.exception;

/**
 * Se lanza cuando el rango de fechas pedido para un reporte de ventas no es válido.
 *
 * <p>SOLID: SRP, representa un único tipo de error.</p>
 */
public class InvalidReportRangeException extends RuntimeException {

    /**
     * Crea la excepción con el motivo del error.
     *
     * @param message motivo del error
     */
    public InvalidReportRangeException(String message) {
        super(message);
    }
}
