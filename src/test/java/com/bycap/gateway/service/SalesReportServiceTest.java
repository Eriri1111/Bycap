package com.bycap.gateway.service;

import com.bycap.gateway.dao.MerchantRepository;
import com.bycap.gateway.dao.SalesReportRepository;
import com.bycap.gateway.dto.CustomerSalesDTO;
import com.bycap.gateway.dto.DailySalesDTO;
import com.bycap.gateway.dto.PaymentMethodSalesDTO;
import com.bycap.gateway.dto.SalesReportDTO;
import com.bycap.gateway.dto.SalesReportFileDTO;
import com.bycap.gateway.dto.SalesSummaryDTO;
import com.bycap.gateway.dto.StatusSalesDTO;
import com.bycap.gateway.exception.InvalidReportRangeException;
import com.bycap.gateway.exception.MerchantNotFoundException;
import com.bycap.gateway.model.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias de SalesReportService (reportes de ventas).
 */
@ExtendWith(MockitoExtension.class)
class SalesReportServiceTest {

    private static final UUID MERCHANT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final LocalDate DAY_1 = LocalDate.of(2026, 11, 1);
    private static final LocalDate DAY_2 = LocalDate.of(2026, 11, 2);
    private static final LocalDate DAY_3 = LocalDate.of(2026, 11, 3);

    @Mock
    private SalesReportRepository reportRepository;

    @Mock
    private MerchantRepository merchantRepository;

    private SalesReportService service;

    @BeforeEach
    void setUp() {
        service = new SalesReportService(reportRepository, merchantRepository, new SalesReportCsvExporter());
    }

    private static Transaction tx(String ref, long cents, String method, String email, String name,
                                  LocalDate day, Transaction.TransactionStatus status) {
        Transaction tx = new Transaction(null, MERCHANT_ID, ref, cents, "COP", method, email, name);
        switch (status) {
            case APPROVED -> tx.markAsApproved();
            case DECLINED -> tx.markAsDeclined();
            case ERROR -> tx.markAsError();
            default -> { }
        }
        tx.setCreatedAt(day.atTime(10, 0));
        return tx;
    }

    private static List<Transaction> sampleTransactions() {
        return List.of(
                tx("ORD-1", 20_000_000L, "NFC", "laura@gmail.com", "Laura", DAY_1, Transaction.TransactionStatus.APPROVED),
                tx("ORD-2", 50_000_000L, "CARD", "carlos@gmail.com", "Carlos", DAY_1, Transaction.TransactionStatus.APPROVED),
                tx("ORD-3", 30_000_000L, "CARD", "maria@gmail.com", "Maria", DAY_2, Transaction.TransactionStatus.DECLINED),
                tx("ORD-4", 10_000_000L, "NFC", "LAURA@gmail.com ", "Laura Gomez", DAY_3, Transaction.TransactionStatus.APPROVED),
                tx("ORD-5", 5_000_000L, "NEQUI", "pedro@gmail.com", "Pedro", DAY_3, Transaction.TransactionStatus.PENDING)
        );
    }

    private SalesReportDTO generateSample() {
        when(merchantRepository.existsById(MERCHANT_ID)).thenReturn(true);
        when(reportRepository.findByMerchantInRange(eq(MERCHANT_ID), any(), any())).thenReturn(sampleTransactions());
        return service.generate(MERCHANT_ID, DAY_1, DAY_3);
    }

    @Test
    @DisplayName("El resumen solo suma las ventas aprobadas y calcula promedio y tasa")
    void summaryCountsOnlyApprovedSales() {
        SalesSummaryDTO summary = generateSample().summary();

        assertEquals(5, summary.totalTransactions());
        assertEquals(3, summary.approvedTransactions());
        assertEquals(80_000_000L, summary.approvedAmountInCents());
        assertEquals(26_666_667L, summary.averageTicketInCents());
        assertEquals(60.0, summary.approvalRate());
        assertEquals(2, summary.uniqueCustomers());
    }

    @Test
    @DisplayName("Agrupa por estado e incluye los estados que no tienen transacciones")
    void groupsByEveryStatus() {
        List<StatusSalesDTO> byStatus = generateSample().byStatus();

        assertEquals(List.of(
                new StatusSalesDTO("PENDING", 1, 5_000_000L),
                new StatusSalesDTO("APPROVED", 3, 80_000_000L),
                new StatusSalesDTO("DECLINED", 1, 30_000_000L),
                new StatusSalesDTO("ERROR", 0, 0L)), byStatus);
    }

    @Test
    @DisplayName("Agrupa las ventas aprobadas por método de pago, de mayor a menor monto")
    void groupsApprovedSalesByPaymentMethod() {
        List<PaymentMethodSalesDTO> byMethod = generateSample().byPaymentMethod();

        assertEquals(List.of(
                new PaymentMethodSalesDTO("CARD", 1, 50_000_000L, 62.5),
                new PaymentMethodSalesDTO("NFC", 2, 30_000_000L, 37.5)), byMethod);
    }

    @Test
    @DisplayName("Devuelve todos los días del periodo y deja en cero los días sin ventas")
    void fillsDaysWithoutSales() {
        List<DailySalesDTO> daily = generateSample().daily();

        assertEquals(List.of(
                new DailySalesDTO(DAY_1, 2, 70_000_000L),
                new DailySalesDTO(DAY_2, 0, 0L),
                new DailySalesDTO(DAY_3, 1, 10_000_000L)), daily);
    }

    @Test
    @DisplayName("Une las compras de un cliente por su correo y usa su nombre más reciente")
    void groupsCustomersByEmail() {
        List<CustomerSalesDTO> top = generateSample().topCustomers();

        assertEquals(List.of(
                new CustomerSalesDTO("Carlos", "carlos@gmail.com", 1, 50_000_000L),
                new CustomerSalesDTO("Laura Gomez", "LAURA@gmail.com", 2, 30_000_000L)), top);
    }

    @Test
    @DisplayName("El ranking muestra como máximo 5 clientes, de mayor a menor monto")
    void rankingIsLimitedToTopCustomers() {
        List<Transaction> transactions = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            transactions.add(tx("ORD-" + i, i * 1_000_000L, "CARD", "cliente" + i + "@gmail.com",
                    "Cliente " + i, DAY_1, Transaction.TransactionStatus.APPROVED));
        }
        when(merchantRepository.existsById(MERCHANT_ID)).thenReturn(true);
        when(reportRepository.findByMerchantInRange(eq(MERCHANT_ID), any(), any())).thenReturn(transactions);

        List<CustomerSalesDTO> top = service.generate(MERCHANT_ID, DAY_1, DAY_1).topCustomers();

        assertEquals(SalesReportService.TOP_CUSTOMERS, top.size());
        assertEquals("Cliente 7", top.get(0).customerName());
        assertEquals("Cliente 3", top.get(4).customerName());
    }

    @Test
    @DisplayName("Un periodo sin transacciones devuelve todo en cero sin dividir por cero")
    void emptyPeriodReturnsZeros() {
        when(merchantRepository.existsById(MERCHANT_ID)).thenReturn(true);
        when(reportRepository.findByMerchantInRange(eq(MERCHANT_ID), any(), any())).thenReturn(List.of());

        SalesReportDTO report = service.generate(MERCHANT_ID, DAY_1, DAY_3);

        assertEquals(new SalesSummaryDTO(0, 0, 0L, 0L, 0.0, 0), report.summary());
        assertTrue(report.byPaymentMethod().isEmpty());
        assertTrue(report.topCustomers().isEmpty());
        assertEquals(3, report.daily().size());
    }

    @Test
    @DisplayName("Consulta desde las 00:00 del primer día hasta antes del día siguiente al último")
    void queriesTheWholePeriod() {
        when(merchantRepository.existsById(MERCHANT_ID)).thenReturn(true);

        SalesReportDTO report = service.generate(MERCHANT_ID, DAY_1, DAY_3);

        assertEquals(DAY_1, report.from());
        assertEquals(DAY_3, report.to());
        verify(reportRepository).findByMerchantInRange(MERCHANT_ID, DAY_1.atStartOfDay(),
                LocalDate.of(2026, 11, 4).atStartOfDay());
    }

    @Test
    @DisplayName("Lanza MerchantNotFoundException si el comercio no existe")
    void unknownMerchantThrows() {
        when(merchantRepository.existsById(MERCHANT_ID)).thenReturn(false);

        assertThrows(MerchantNotFoundException.class, () -> service.generate(MERCHANT_ID, DAY_1, DAY_3));
        verifyNoInteractions(reportRepository);
    }

    @Test
    @DisplayName("Rechaza el rango invertido sin consultar la base de datos")
    void invalidRangeThrowsBeforeQuerying() {
        assertThrows(InvalidReportRangeException.class, () -> service.generate(MERCHANT_ID, DAY_3, DAY_1));
        verifyNoInteractions(merchantRepository, reportRepository);
    }

    @Test
    @DisplayName("El CSV incluye todas las transacciones y un nombre con el periodo")
    void exportsCsvWithPeriodInFileName() {
        when(merchantRepository.existsById(MERCHANT_ID)).thenReturn(true);
        when(reportRepository.findByMerchantInRange(eq(MERCHANT_ID), any(), any())).thenReturn(sampleTransactions());

        SalesReportFileDTO file = service.exportCsv(MERCHANT_ID, DAY_1, DAY_3);

        assertEquals("bycap-ventas-2026-11-01_2026-11-03.csv", file.fileName());
        assertEquals(6, file.content().split("\r\n").length);
        assertTrue(file.content().contains("ORD-5;"));
    }
}
