package com.bycap.gateway.service;

import com.bycap.gateway.model.Transaction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas unitarias del exportador de transacciones a CSV.
 */
class SalesReportCsvExporterTest {

    private static final UUID MERCHANT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private final SalesReportCsvExporter exporter = new SalesReportCsvExporter();

    private Transaction approved(String reference, String customerName) {
        Transaction tx = new Transaction(null, MERCHANT_ID, reference, 18_500_000L, "COP", "NFC",
                "laura.gomez@gmail.com", customerName);
        tx.markAsApproved();
        tx.setGatewayTransactionId("wompi_nfc_98a12f4c");
        tx.setCreatedAt(LocalDateTime.of(2026, 12, 1, 9, 30, 5));
        return tx;
    }

    private String[] lines(String csv) {
        return csv.split("\r\n");
    }

    @Test
    @DisplayName("Sin transacciones solo escribe la marca BOM y el encabezado")
    void emptyListWritesOnlyHeader() {
        String csv = exporter.toCsv(List.of());

        assertTrue(csv.startsWith("﻿"));
        assertEquals("﻿" + SalesReportCsvExporter.HEADER + "\r\n", csv);
    }

    @Test
    @DisplayName("Escribe una línea por transacción con la fecha y el monto en centavos")
    void writesOneLinePerTransaction() {
        String[] lines = lines(exporter.toCsv(List.of(approved("BYCAP-ORD-1", "Laura Gomez"))));

        assertEquals(2, lines.length);
        assertEquals("BYCAP-ORD-1;2026-12-01 09:30:05;Laura Gomez;laura.gomez@gmail.com;NFC;APPROVED;"
                + "18500000;COP;wompi_nfc_98a12f4c", lines[1]);
    }

    @Test
    @DisplayName("Pone entre comillas los textos con punto y coma o comillas")
    void quotesSpecialCharacters() {
        String[] lines = lines(exporter.toCsv(List.of(approved("BYCAP-ORD-2", "Tienda \"La 14\"; Centro"))));

        assertTrue(lines[1].contains(";\"Tienda \"\"La 14\"\"; Centro\";"));
    }

    @Test
    @DisplayName("Desactiva las fórmulas de Excel anteponiendo una comilla simple")
    void neutralizesSpreadsheetFormulas() {
        String[] lines = lines(exporter.toCsv(List.of(approved("BYCAP-ORD-3", "=HYPERLINK(\"x\")"))));

        assertTrue(lines[1].contains(";\"'=HYPERLINK(\"\"x\"\")\";"));
    }

    @Test
    @DisplayName("Deja vacío el id de la pasarela cuando no existe")
    void leavesMissingValuesEmpty() {
        Transaction pending = new Transaction(null, MERCHANT_ID, "BYCAP-ORD-4", 5_000_000L, "COP", "PSE");

        String[] lines = lines(exporter.toCsv(List.of(pending)));

        assertTrue(lines[1].endsWith(";PENDING;5000000;COP;"));
    }
}
