package com.bycap.gateway.exception;

/**
 * Se lanza cuando un comercio ya tiene un local con el mismo código.
 *
 * <p>SOLID: SRP, representa un único tipo de error.</p>
 */
public class DuplicateLocationCodeException extends RuntimeException {

    /**
     * Crea la excepción con el código repetido.
     *
     * @param code código del local que ya existe
     */
    public DuplicateLocationCodeException(String code) {
        super("Ya existe un local con el código " + code + " en este comercio.");
    }
}
