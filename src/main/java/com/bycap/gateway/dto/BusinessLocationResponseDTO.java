package com.bycap.gateway.dto;

import com.bycap.gateway.model.BusinessLocation;
import com.bycap.gateway.model.BusinessType;
import com.bycap.gateway.model.LocationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Datos de salida de un local, para no exponer la entidad JPA en la API.
 *
 * @param id           id del local
 * @param merchantId   id del comercio dueño del local
 * @param name         nombre del local
 * @param code         código interno del local
 * @param businessType tipo de negocio
 * @param address      dirección
 * @param city         ciudad
 * @param department   departamento
 * @param country      país
 * @param phone        teléfono
 * @param email        correo electrónico
 * @param status       estado del local
 * @param operational  {@code true} si el local puede recibir pagos
 * @param createdAt    fecha de creación
 * @param updatedAt    fecha de la última modificación
 */
public record BusinessLocationResponseDTO(
        UUID id,
        UUID merchantId,
        String name,
        String code,
        BusinessType businessType,
        String address,
        String city,
        String department,
        String country,
        String phone,
        String email,
        LocationStatus status,
        boolean operational,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    /**
     * Convierte una entidad de local en su DTO de salida.
     *
     * @param location entidad del local
     * @return DTO con los datos del local
     */
    public static BusinessLocationResponseDTO from(BusinessLocation location) {
        return new BusinessLocationResponseDTO(
                location.getId(),
                location.getMerchant().getId(),
                location.getName(),
                location.getCode(),
                location.getBusinessType(),
                location.getAddress(),
                location.getCity(),
                location.getDepartment(),
                location.getCountry(),
                location.getPhone(),
                location.getEmail(),
                location.getStatus(),
                location.isOperational(),
                location.getCreatedAt(),
                location.getUpdatedAt()
        );
    }
}
