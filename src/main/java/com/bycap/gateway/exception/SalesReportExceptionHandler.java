package com.bycap.gateway.exception;

import com.bycap.gateway.controller.SalesReportController;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.Map;

/**
 * Convierte los errores de los reportes de ventas en respuestas JSON con el
 * mismo formato que el manejador global.
 *
 * <p>Solo atiende a {@link SalesReportController} y tiene prioridad sobre
 * {@link GlobalExceptionHandler}, que no se modifica.
 * GRASP: Pure Fabrication. SOLID: SRP y OCP.</p>
 */
@RestControllerAdvice(assignableTypes = SalesReportController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SalesReportExceptionHandler {

    /**
     * Crea el manejador de errores de los reportes.
     */
    public SalesReportExceptionHandler() {
    }

    /**
     * Responde 404 cuando el comercio no existe.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler(MerchantNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleMerchantNotFound(MerchantNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Responde 400 cuando el rango de fechas no es válido.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler(InvalidReportRangeException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidRange(InvalidReportRangeException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Responde 400 cuando una fecha o el id del comercio están mal escritos.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return error(HttpStatus.BAD_REQUEST,
                "El valor '" + ex.getValue() + "' no es válido para '" + ex.getName()
                        + "'. Las fechas van en formato AAAA-MM-DD.");
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of(
                "timestamp", Instant.now().toString(),
                "status", status.value(),
                "error", status.getReasonPhrase(),
                "message", message
        ));
    }
}
