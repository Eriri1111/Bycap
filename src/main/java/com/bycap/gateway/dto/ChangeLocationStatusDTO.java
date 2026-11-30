package com.bycap.gateway.dto;

import com.bycap.gateway.model.LocationStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Datos de entrada para cambiar el estado de un local.
 *
 * @param status nuevo estado: ACTIVE, INACTIVE o CLOSED
 */
public record ChangeLocationStatusDTO(
        @NotNull(message = "El estado del local es obligatorio.")
        LocationStatus status
) {
}
