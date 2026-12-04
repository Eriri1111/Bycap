package com.bycap.gateway.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Reporte completo de ventas de un comercio en un periodo.
 *
 * @param merchantId      id del comercio
 * @param from            primer día del reporte
 * @param to              último día del reporte
 * @param summary         resumen general
 * @param byStatus        transacciones agrupadas por estado
 * @param byPaymentMethod ventas aprobadas por método de pago, de mayor a menor monto
 * @param daily           ventas aprobadas día por día
 * @param topCustomers    clientes que más compraron, de mayor a menor monto
 */
public record SalesReportDTO(
        UUID merchantId,
        LocalDate from,
        LocalDate to,
        SalesSummaryDTO summary,
        List<StatusSalesDTO> byStatus,
        List<PaymentMethodSalesDTO> byPaymentMethod,
        List<DailySalesDTO> daily,
        List<CustomerSalesDTO> topCustomers
) {
}
