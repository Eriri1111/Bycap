package com.bycap.gateway.dto;

/**
 * Compras aprobadas de un cliente en un periodo, para el ranking de mejores clientes.
 *
 * @param customerName  nombre del cliente
 * @param customerEmail correo del cliente
 * @param transactions  cantidad de compras aprobadas
 * @param amountInCents total comprado en centavos
 */
public record CustomerSalesDTO(
        String customerName,
        String customerEmail,
        long transactions,
        long amountInCents
) {
}
