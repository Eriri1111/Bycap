package com.bycap.gateway.service;

import com.bycap.gateway.model.Transaction;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Convierte una lista de transacciones en un archivo CSV.
 *
 * <p>Usa punto y coma como separador porque Excel en español lo reconoce así,
 * y empieza con la marca BOM para que las tildes se vean bien. Los textos que
 * empiezan con {@code = + - @} se anteponen con una comilla simple para que
 * Excel no los ejecute como fórmulas.
 * GRASP: Pure Fabrication. SOLID: SRP, solo sabe escribir el formato CSV.</p>
 */
@Component
public class SalesReportCsvExporter {

    static final String BOM = "﻿";
    static final String SEPARATOR = ";";
    static final String LINE_END = "\r\n";
    static final String HEADER = String.join(SEPARATOR,
            "reference", "created_at", "customer_name", "customer_email",
            "payment_method", "status", "amount_in_cents", "currency", "gateway_transaction_id");

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String FORMULA_START = "=+-@\t\r";

    /**
     * Crea el exportador de CSV.
     */
    public SalesReportCsvExporter() {
    }

    /**
     * Escribe las transacciones en formato CSV, una por línea, después del encabezado.
     *
     * @param transactions transacciones a exportar
     * @return contenido del archivo CSV
     */
    public String toCsv(List<Transaction> transactions) {
        StringBuilder csv = new StringBuilder(BOM).append(HEADER).append(LINE_END);
        for (Transaction tx : transactions) {
            csv.append(String.join(SEPARATOR,
                    cell(tx.getReference()),
                    tx.getCreatedAt() != null ? tx.getCreatedAt().format(DATE_TIME) : "",
                    cell(tx.getCustomerName()),
                    cell(tx.getCustomerEmail()),
                    cell(tx.getPaymentMethodCode()),
                    tx.getStatus().name(),
                    String.valueOf(tx.getAmountInCents()),
                    cell(tx.getCurrency()),
                    cell(tx.getGatewayTransactionId())
            )).append(LINE_END);
        }
        return csv.toString();
    }

    private static String cell(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String safe = FORMULA_START.indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
        boolean needsQuotes = safe.contains(SEPARATOR) || safe.contains("\"")
                || safe.contains("\n") || safe.contains("\r");
        return needsQuotes ? "\"" + safe.replace("\"", "\"\"") + "\"" : safe;
    }
}
