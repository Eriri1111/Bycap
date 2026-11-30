package com.bycap.gateway.exception;

import java.util.UUID;

/**
 * Se lanza cuando no existe el comercio solicitado.
 *
 * <p>SOLID: SRP, representa un único tipo de error.</p>
 */
public class MerchantNotFoundException extends RuntimeException {

    /**
     * Crea la excepción con el id que no se encontró.
     *
     * @param merchantId id del comercio buscado
     */
    public MerchantNotFoundException(UUID merchantId) {
        super("No existe un comercio con el id " + merchantId + ".");
    }
}
