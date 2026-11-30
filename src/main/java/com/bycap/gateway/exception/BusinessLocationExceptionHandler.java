package com.bycap.gateway.exception;

import com.bycap.gateway.controller.BusinessLocationController;
import com.bycap.gateway.model.BusinessType;
import com.bycap.gateway.model.LocationStatus;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Convierte los errores de la administración de locales en respuestas JSON
 * con el mismo formato que el manejador global.
 *
 * <p>Solo atiende a {@link BusinessLocationController} y tiene prioridad sobre
 * {@link GlobalExceptionHandler}, que no se modifica.
 * GRASP: Pure Fabrication. SOLID: SRP y OCP.</p>
 */
@RestControllerAdvice(assignableTypes = BusinessLocationController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BusinessLocationExceptionHandler {

    /**
     * Crea el manejador de errores de los locales.
     */
    public BusinessLocationExceptionHandler() {
    }

    /**
     * Responde 404 cuando no existe el comercio o el local.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler({MerchantNotFoundException.class, BusinessLocationNotFoundException.class})
    public ResponseEntity<Map<String, Object>> handleNotFound(RuntimeException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Responde 409 cuando el código del local ya existe en el comercio.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler(DuplicateLocationCodeException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateCode(DuplicateLocationCodeException ex) {
        return error(HttpStatus.CONFLICT, ex.getMessage());
    }

    /**
     * Responde 409 cuando la base de datos rechaza un dato repetido.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrity(DataIntegrityViolationException ex) {
        return error(HttpStatus.CONFLICT, "Ya existe un local con ese código en este comercio.");
    }

    /**
     * Responde 400 con los mensajes de los campos que no pasaron la validación.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .sorted()
                .collect(Collectors.joining(" "));
        return error(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * Responde 400 cuando el JSON o un parámetro tiene un valor no válido,
     * por ejemplo un tipo de negocio o un estado que no existe.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, Object>> handleUnreadable(Exception ex) {
        return error(HttpStatus.BAD_REQUEST,
                "La solicitud tiene un valor no válido. Tipos de negocio permitidos: "
                        + Arrays.toString(BusinessType.values())
                        + ". Estados permitidos: " + Arrays.toString(LocationStatus.values()) + ".");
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
