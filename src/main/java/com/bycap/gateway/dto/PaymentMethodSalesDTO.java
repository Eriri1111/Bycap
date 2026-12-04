package com.bycap.gateway.dto;

/**
 * Ventas aprobadas de un periodo hechas con un mismo método de pago.
 *
 * @param paymentMethod método de pago, por ejemplo NFC o NEQUI
 * @param transactions  cantidad de ventas aprobadas
 * @param amountInCents total vendido en centavos
 * @param share         porcentaje del total vendido, con un decimal
 */
public record PaymentMethodSalesDTO(
        String paymentMethod,
        long transactions,
        long amountInCents,
        double share
) {
}
