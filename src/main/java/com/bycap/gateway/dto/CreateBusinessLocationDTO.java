package com.bycap.gateway.dto;

import com.bycap.gateway.model.BusinessType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos de entrada para registrar un local de un comercio.
 *
 * @param name         nombre del local
 * @param code         código interno del local, único dentro del comercio
 * @param businessType tipo de negocio del local
 * @param address      dirección
 * @param city         ciudad
 * @param department   departamento
 * @param country      país; si se omite se usa Colombia
 * @param phone        teléfono
 * @param email        correo electrónico
 */
public record CreateBusinessLocationDTO(
        @NotBlank(message = "El nombre del local es obligatorio.")
        @Size(min = 2, max = 200, message = "El nombre del local debe tener entre 2 y 200 caracteres.")
        String name,

        @NotBlank(message = "El código del local es obligatorio.")
        @Size(max = 50, message = "El código del local no puede tener más de 50 caracteres.")
        @Pattern(regexp = "^[A-Za-z0-9-]*$", message = "El código del local solo puede tener letras, números y guiones.")
        String code,

        @NotNull(message = "El tipo de negocio es obligatorio.")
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
