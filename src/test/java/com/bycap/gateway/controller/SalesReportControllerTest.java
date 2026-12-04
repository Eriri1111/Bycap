package com.bycap.gateway.controller;

import com.bycap.gateway.dto.DailySalesDTO;
import com.bycap.gateway.dto.SalesReportDTO;
import com.bycap.gateway.dto.SalesReportFileDTO;
import com.bycap.gateway.dto.SalesSummaryDTO;
import com.bycap.gateway.exception.InvalidReportRangeException;
import com.bycap.gateway.exception.MerchantNotFoundException;
import com.bycap.gateway.service.SalesReportService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de la API de reportes de ventas: códigos HTTP, fechas y descarga del CSV.
 */
@WebMvcTest(SalesReportController.class)
class SalesReportControllerTest {

    private static final UUID MERCHANT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final LocalDate FROM = LocalDate.of(2026, 11, 1);
    private static final LocalDate TO = LocalDate.of(2026, 11, 2);

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SalesReportService reportService;

    private SalesReportDTO sampleReport() {
        return new SalesReportDTO(MERCHANT_ID, FROM, TO,
                new SalesSummaryDTO(4, 3, 80_000_000L, 26_666_667L, 75.0, 2),
                List.of(), List.of(),
                List.of(new DailySalesDTO(FROM, 2, 70_000_000L), new DailySalesDTO(TO, 1, 10_000_000L)),
                List.of());
    }

    @Test
    @DisplayName("GET con fechas responde 200 con el reporte")
    void reportReturns200() throws Exception {
        when(reportService.generate(MERCHANT_ID, FROM, TO)).thenReturn(sampleReport());

        mockMvc.perform(get("/api/merchants/{id}/reports/sales", MERCHANT_ID)
                        .param("from", "2026-11-01").param("to", "2026-11-02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-11-01"))
                .andExpect(jsonPath("$.summary.approvedAmountInCents").value(80_000_000))
                .andExpect(jsonPath("$.summary.approvalRate").value(75.0))
                .andExpect(jsonPath("$.daily.length()").value(2))
                .andExpect(jsonPath("$.daily[0].date").value("2026-11-01"));
    }

    @Test
    @DisplayName("GET sin fechas deja que el servicio use los últimos 30 días")
    void reportWithoutDatesPassesNulls() throws Exception {
        when(reportService.generate(eq(MERCHANT_ID), isNull(), isNull())).thenReturn(sampleReport());

        mockMvc.perform(get("/api/merchants/{id}/reports/sales", MERCHANT_ID))
                .andExpect(status().isOk());

        verify(reportService).generate(MERCHANT_ID, null, null);
    }

    @Test
    @DisplayName("Un rango inválido responde 400 con el mensaje del error")
    void invalidRangeReturns400() throws Exception {
        when(reportService.generate(any(), any(), any()))
                .thenThrow(new InvalidReportRangeException("La fecha inicial no puede ser posterior a la fecha final."));

        mockMvc.perform(get("/api/merchants/{id}/reports/sales", MERCHANT_ID)
                        .param("from", "2026-11-05").param("to", "2026-11-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(containsString("posterior")));
    }

    @Test
    @DisplayName("Una fecha mal escrita responde 400 y no llama al servicio")
    void malformedDateReturns400() throws Exception {
        mockMvc.perform(get("/api/merchants/{id}/reports/sales", MERCHANT_ID).param("from", "01/11/2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("AAAA-MM-DD")));

        verifyNoInteractions(reportService);
    }

    @Test
    @DisplayName("Un comercio que no existe responde 404")
    void unknownMerchantReturns404() throws Exception {
        when(reportService.generate(any(), any(), any())).thenThrow(new MerchantNotFoundException(MERCHANT_ID));

        mockMvc.perform(get("/api/merchants/{id}/reports/sales", MERCHANT_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(containsString(MERCHANT_ID.toString())));
    }

    @Test
    @DisplayName("La exportación descarga un CSV como archivo adjunto")
    void exportReturnsCsvAttachment() throws Exception {
        when(reportService.exportCsv(MERCHANT_ID, FROM, TO))
                .thenReturn(new SalesReportFileDTO("bycap-ventas-2026-11-01_2026-11-02.csv", "reference;status\r\n"));

        mockMvc.perform(get("/api/merchants/{id}/reports/sales/export", MERCHANT_ID)
                        .param("from", "2026-11-01").param("to", "2026-11-02"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition",
                        containsString("attachment; filename=\"bycap-ventas-2026-11-01_2026-11-02.csv\"")))
                .andExpect(content().string("reference;status\r\n"));
    }
}
