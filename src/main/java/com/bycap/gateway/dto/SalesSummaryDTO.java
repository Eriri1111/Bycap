package com.bycap.gateway.dto;

/**
 * Resumen general de las ventas de un periodo.
 *
 * <p>Los montos solo suman transacciones aprobadas.</p>
 *
 * @param totalTransactions     transacciones del periodo en cualquier estado
 * @param approvedTransactions  transacciones aprobadas
 * @param approvedAmountInCents total vendido en centavos
 * @param averageTicketInCents  valor promedio de una venta aprobada en centavos
 * @param approvalRate          porcentaje de transacciones aprobadas, con un decimal
 * @param uniqueCustomers       clientes distintos con al menos una venta aprobada
 */
public record SalesSummaryDTO(
        long totalTransactions,
        long approvedTransactions,
        long approvedAmountInCents,
        long averageTicketInCents,
        double approvalRate,
        long uniqueCustomers
) {
}
