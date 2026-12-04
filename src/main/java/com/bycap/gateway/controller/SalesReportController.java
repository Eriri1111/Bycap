package com.bycap.gateway.controller;

import com.bycap.gateway.dto.SalesReportDTO;
import com.bycap.gateway.dto.SalesReportFileDTO;
import com.bycap.gateway.service.SalesReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

/**
 * API REST de los reportes de ventas de un comercio.
 *
 * <p>Las fechas van en formato AAAA-MM-DD y son opcionales: sin ellas se
 * reportan los últimos 30 días.
 * GRASP: Controller, recibe las peticiones HTTP y las delega al servicio.
 * SOLID: SRP, no tiene reglas de negocio.</p>
 */
@RestController
@RequestMapping("/api/merchants/{merchantId}/reports/sales")
public class SalesReportController {

    private static final MediaType TEXT_CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final SalesReportService reportService;

    /**
     * Crea el controlador con el servicio de reportes.
     *
     * @param reportService servicio de reportes de ventas
     */
    public SalesReportController(SalesReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * Devuelve el reporte de ventas del periodo.
     *
     * @param merchantId id del comercio
     * @param from       primer día del reporte, opcional
     * @param to         último día del reporte, opcional
     * @return reporte de ventas
     */
    @GetMapping
    public ResponseEntity<SalesReportDTO> report(
            @PathVariable("merchantId") UUID merchantId,
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(reportService.generate(merchantId, from, to));
    }

    /**
     * Descarga en CSV las transacciones del periodo.
     *
     * @param merchantId id del comercio
     * @param from       primer día del reporte, opcional
     * @param to         último día del reporte, opcional
     * @return archivo CSV como adjunto
     */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @PathVariable("merchantId") UUID merchantId,
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        SalesReportFileDTO file = reportService.exportCsv(merchantId, from, to);
        return ResponseEntity.ok()
                .contentType(TEXT_CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .body(file.content().getBytes(StandardCharsets.UTF_8));
    }
}
