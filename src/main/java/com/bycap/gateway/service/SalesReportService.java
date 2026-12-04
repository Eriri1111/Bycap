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
import com.bycap.gateway.model.ReportPeriod;
import com.bycap.gateway.model.Transaction;
import com.bycap.gateway.model.Transaction.TransactionStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Genera los reportes de ventas de un comercio a partir de sus transacciones.
 *
 * <p>Reglas del reporte:</p>
 * <ul>
 *   <li>Solo las transacciones aprobadas cuentan como ventas.</li>
 *   <li>La tasa de aprobación compara las aprobadas con todas las del periodo.</li>
 *   <li>El ranking muestra a los {@value #TOP_CUSTOMERS} clientes que más compraron,
 *       identificados por su correo.</li>
 *   <li>Los días sin ventas aparecen en cero para que la gráfica no tenga huecos.</li>
 * </ul>
 *
 * <p>GRASP: Information Expert sobre las ventas del periodo.
 * SOLID: SRP, solo calcula; delega la consulta al repositorio y el CSV al exportador.</p>
 */
@Service
public class SalesReportService {

    /**
     * Cantidad de clientes que aparecen en el ranking.
     */
    public static final int TOP_CUSTOMERS = 5;

    private final SalesReportRepository reportRepository;
    private final MerchantRepository merchantRepository;
    private final SalesReportCsvExporter csvExporter;

    /**
     * Crea el servicio con sus dependencias.
     *
     * @param reportRepository   consultas de solo lectura de las transacciones
     * @param merchantRepository repositorio de comercios
     * @param csvExporter        exportador de CSV
     */
    public SalesReportService(SalesReportRepository reportRepository,
                              MerchantRepository merchantRepository,
                              SalesReportCsvExporter csvExporter) {
        this.reportRepository = reportRepository;
        this.merchantRepository = merchantRepository;
        this.csvExporter = csvExporter;
    }

    /**
     * Genera el reporte de ventas de un comercio.
     *
     * @param merchantId id del comercio
     * @param from       primer día, o {@code null} para los últimos 30 días
     * @param to         último día, o {@code null} para hoy
     * @return reporte completo del periodo
     * @throws MerchantNotFoundException   si el comercio no existe
     * @throws InvalidReportRangeException si el rango de fechas no es válido
     */
    @Transactional(readOnly = true)
    public SalesReportDTO generate(UUID merchantId, LocalDate from, LocalDate to) {
        ReportPeriod period = ReportPeriod.of(from, to, LocalDate.now());
        List<Transaction> transactions = findTransactions(merchantId, period);
        List<Transaction> approved = transactions.stream()
                .filter(tx -> tx.getStatus() == TransactionStatus.APPROVED)
                .toList();

        return new SalesReportDTO(
                merchantId,
                period.from(),
                period.to(),
                summarize(transactions, approved),
                groupByStatus(transactions),
                groupByPaymentMethod(approved),
                groupByDay(approved, period),
                topCustomers(approved)
        );
    }

    /**
     * Exporta a CSV todas las transacciones del periodo, en cualquier estado.
     *
     * @param merchantId id del comercio
     * @param from       primer día, o {@code null} para los últimos 30 días
     * @param to         último día, o {@code null} para hoy
     * @return nombre y contenido del archivo
     * @throws MerchantNotFoundException   si el comercio no existe
     * @throws InvalidReportRangeException si el rango de fechas no es válido
     */
    @Transactional(readOnly = true)
    public SalesReportFileDTO exportCsv(UUID merchantId, LocalDate from, LocalDate to) {
        ReportPeriod period = ReportPeriod.of(from, to, LocalDate.now());
        List<Transaction> transactions = findTransactions(merchantId, period);
        String fileName = "bycap-ventas-" + period.from() + "_" + period.to() + ".csv";
        return new SalesReportFileDTO(fileName, csvExporter.toCsv(transactions));
    }

    private List<Transaction> findTransactions(UUID merchantId, ReportPeriod period) {
        if (!merchantRepository.existsById(merchantId)) {
            throw new MerchantNotFoundException(merchantId);
        }
        return reportRepository.findByMerchantInRange(merchantId, period.startInclusive(), period.endExclusive());
    }

    private static SalesSummaryDTO summarize(List<Transaction> all, List<Transaction> approved) {
        long approvedAmount = totalAmount(approved);
        long averageTicket = approved.isEmpty() ? 0 : Math.round((double) approvedAmount / approved.size());
        long uniqueCustomers = approved.stream()
                .map(SalesReportService::customerKey)
                .distinct()
                .count();
        return new SalesSummaryDTO(all.size(), approved.size(), approvedAmount, averageTicket,
                percentage(approved.size(), all.size()), uniqueCustomers);
    }

    private static List<StatusSalesDTO> groupByStatus(List<Transaction> all) {
        Map<TransactionStatus, List<Transaction>> byStatus = all.stream()
                .collect(Collectors.groupingBy(Transaction::getStatus));
        return Arrays.stream(TransactionStatus.values())
                .map(status -> toStatusSales(status, byStatus.getOrDefault(status, List.of())))
                .toList();
    }

    private static StatusSalesDTO toStatusSales(TransactionStatus status, List<Transaction> group) {
        return new StatusSalesDTO(status.name(), group.size(), totalAmount(group));
    }

    private static List<PaymentMethodSalesDTO> groupByPaymentMethod(List<Transaction> approved) {
        long total = totalAmount(approved);
        return approved.stream()
                .collect(Collectors.groupingBy(Transaction::getPaymentMethodCode))
                .entrySet().stream()
                .map(entry -> toPaymentMethodSales(entry.getKey(), entry.getValue(), total))
                .sorted(Comparator.comparingLong(PaymentMethodSalesDTO::amountInCents).reversed()
                        .thenComparing(PaymentMethodSalesDTO::paymentMethod))
                .toList();
    }

    private static PaymentMethodSalesDTO toPaymentMethodSales(String method, List<Transaction> group, long total) {
        long amount = totalAmount(group);
        return new PaymentMethodSalesDTO(method, group.size(), amount, percentage(amount, total));
    }

    private static List<DailySalesDTO> groupByDay(List<Transaction> approved, ReportPeriod period) {
        Map<LocalDate, List<Transaction>> byDay = approved.stream()
                .collect(Collectors.groupingBy(tx -> tx.getCreatedAt().toLocalDate()));
        return period.dates().stream()
                .map(day -> toDailySales(day, byDay.getOrDefault(day, List.of())))
                .toList();
    }

    private static DailySalesDTO toDailySales(LocalDate day, List<Transaction> group) {
        return new DailySalesDTO(day, group.size(), totalAmount(group));
    }

    private static List<CustomerSalesDTO> topCustomers(List<Transaction> approved) {
        return approved.stream()
                .collect(Collectors.groupingBy(SalesReportService::customerKey, LinkedHashMap::new, Collectors.toList()))
                .values().stream()
                .map(SalesReportService::toCustomerSales)
                .sorted(Comparator.comparingLong(CustomerSalesDTO::amountInCents).reversed()
                        .thenComparing(CustomerSalesDTO::customerName))
                .limit(TOP_CUSTOMERS)
                .toList();
    }

    private static CustomerSalesDTO toCustomerSales(List<Transaction> purchases) {
        Transaction latest = purchases.get(purchases.size() - 1);
        return new CustomerSalesDTO(latest.getCustomerName(), latest.getCustomerEmail(),
                purchases.size(), totalAmount(purchases));
    }

    private static long totalAmount(List<Transaction> transactions) {
        return transactions.stream().mapToLong(Transaction::getAmountInCents).sum();
    }

    private static String customerKey(Transaction tx) {
        return tx.getCustomerEmail() == null ? "" : tx.getCustomerEmail().trim().toLowerCase();
    }

    private static double percentage(long part, long whole) {
        if (whole == 0) {
            return 0.0;
        }
        return Math.round(part * 1000.0 / whole) / 10.0;
    }
}
