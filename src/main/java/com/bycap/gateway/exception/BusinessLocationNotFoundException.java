package com.bycap.gateway.exception;

import java.util.UUID;

/**
 * Se lanza cuando no existe el local solicitado.
 *
 * <p>SOLID: SRP, representa un único tipo de error.</p>
 */
public class BusinessLocationNotFoundException extends RuntimeException {

    /**
     * Crea la excepción con el id que no se encontró.
     *
     * @param locationId id del local buscado
     */
    public BusinessLocationNotFoundException(UUID locationId) {
        super("No existe un local con el id " + locationId + ".");
    }
}
