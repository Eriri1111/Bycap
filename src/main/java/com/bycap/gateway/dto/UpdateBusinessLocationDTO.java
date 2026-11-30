package com.bycap.gateway.dto;

import com.bycap.gateway.model.BusinessType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Datos de entrada para editar un local; los campos nulos no se modifican.
 *
 * @param name         nuevo nombre del local
 * @param businessType nuevo tipo de negocio
 * @param address      nueva dirección
 * @param city         nueva ciudad
 * @param department   nuevo departamento
 * @param country      nuevo país
 * @param phone        nuevo teléfono
 * @param email        nuevo correo electrónico
 */
public record UpdateBusinessLocationDTO(
        @Size(min = 2, max = 200, message = "El nombre del local debe tener entre 2 y 200 caracteres.")
        String name,

        BusinessType businessType,

        @Size(max = 300, message = "La dirección no puede tener más de 300 caracteres.")
        String address,

        @Size(max = 100, message = "La ciudad no puede tener más de 100 caracteres.")
        String city,

        @Size(max = 100, message = "El departamento no puede tener más de 100 caracteres.")
        String department,

        @Size(max = 50, message = "El país no puede tener más de 50 caracteres.")
        String country,

        @Size(max = 30, message = "El teléfono no puede tener más de 30 caracteres.")
        String phone,

        @Email(message = "El correo del local no tiene un formato válido.")
        @Size(max = 150, message = "El correo no puede tener más de 150 caracteres.")
        String email
) {
}
