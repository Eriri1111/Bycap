package com.bycap.gateway.dto;

/**
 * Cantidad y monto de las transacciones de un periodo que tienen un mismo estado.
 *
 * @param status        estado de la transacción
 * @param transactions  cantidad de transacciones en ese estado
 * @param amountInCents suma de sus montos en centavos
 */
public record StatusSalesDTO(
        String status,
        long transactions,
        long amountInCents
) {
}
