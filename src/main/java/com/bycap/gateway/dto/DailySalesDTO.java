package com.bycap.gateway.dto;

import java.time.LocalDate;

/**
 * Ventas aprobadas de un día. Los días sin ventas aparecen en cero.
 *
 * @param date          día
 * @param transactions  cantidad de ventas aprobadas
 * @param amountInCents total vendido en centavos
 */
public record DailySalesDTO(
        LocalDate date,
        long transactions,
        long amountInCents
) {
}
