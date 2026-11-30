package com.bycap.gateway.exception;

import com.bycap.gateway.controller.BusinessLocationController;
import com.bycap.gateway.controller.EmployeeLocationController;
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
 * Convierte los errores de la administración de locales y de sus empleados
 * en respuestas JSON con el mismo formato que el manejador global.
 *
 * <p>Solo atiende a {@link BusinessLocationController} y
 * {@link EmployeeLocationController}, y tiene prioridad sobre
 * {@link GlobalExceptionHandler}, que no se modifica.
 * GRASP: Pure Fabrication. SOLID: SRP y OCP.</p>
 */
@RestControllerAdvice(assignableTypes = {BusinessLocationController.class, EmployeeLocationController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BusinessLocationExceptionHandler {

    /**
     * Crea el manejador de errores de los locales.
     */
    public BusinessLocationExceptionHandler() {
    }

    /**
     * Responde 404 cuando no existe el comercio, el local, el empleado o la asignación.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler({MerchantNotFoundException.class, BusinessLocationNotFoundException.class,
            EmployeeNotFoundException.class, EmployeeAssignmentNotFoundException.class})
    public ResponseEntity<Map<String, Object>> handleNotFound(RuntimeException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Responde 409 cuando el código del local o la asignación ya existen.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler({DuplicateLocationCodeException.class, DuplicateEmployeeAssignmentException.class})
    public ResponseEntity<Map<String, Object>> handleConflict(RuntimeException ex) {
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
        return error(HttpStatus.CONFLICT, "Ya existe un registro con esos datos.");
    }

    /**
     * Responde 400 cuando una asignación de empleado a local no cumple las reglas.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler(InvalidEmployeeLocationAssignmentException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidAssignment(InvalidEmployeeLocationAssignmentException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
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
     * Responde 400 cuando el JSON tiene un valor no válido, por ejemplo un
     * tipo de negocio o un estado que no existe.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadable(HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST,
                "La solicitud tiene un valor no válido. Tipos de negocio permitidos: "
                        + Arrays.toString(BusinessType.values())
                        + ". Estados permitidos: " + Arrays.toString(LocationStatus.values()) + ".");
    }

    /**
     * Responde 400 cuando un parámetro de la URL tiene un valor no válido,
     * por ejemplo un id mal escrito o un estado que no existe.
     *
     * @param ex excepción lanzada
     * @return respuesta de error
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return error(HttpStatus.BAD_REQUEST,
                "El valor '" + ex.getValue() + "' no es válido para '" + ex.getName() + "'.");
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
