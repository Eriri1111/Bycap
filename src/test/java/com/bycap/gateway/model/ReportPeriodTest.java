package com.bycap.gateway.model;

import com.bycap.gateway.exception.InvalidReportRangeException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas unitarias del rango de fechas de los reportes.
 */
class ReportPeriodTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);

    @Test
    @DisplayName("Sin fechas toma los últimos 30 días hasta hoy")
    void withoutDatesUsesLast30Days() {
        ReportPeriod period = ReportPeriod.of(null, null, TODAY);

        assertEquals(LocalDate.of(2026, 11, 4), period.from());
        assertEquals(TODAY, period.to());
        assertEquals(30, period.days());
    }

    @Test
    @DisplayName("Con solo la fecha inicial el reporte llega hasta hoy")
    void withOnlyFromEndsToday() {
        ReportPeriod period = ReportPeriod.of(LocalDate.of(2026, 11, 20), null, TODAY);

        assertEquals(LocalDate.of(2026, 11, 20), period.from());
        assertEquals(TODAY, period.to());
    }

    @Test
    @DisplayName("Con solo la fecha final toma los 30 días anteriores a ella")
    void withOnlyToUses30DaysBefore() {
        ReportPeriod period = ReportPeriod.of(null, LocalDate.of(2026, 10, 31), TODAY);

        assertEquals(LocalDate.of(2026, 10, 2), period.from());
        assertEquals(LocalDate.of(2026, 10, 31), period.to());
    }

    @Test
    @DisplayName("Rechaza una fecha inicial posterior a la final")
    void rejectsFromAfterTo() {
        InvalidReportRangeException ex = assertThrows(InvalidReportRangeException.class,
                () -> new ReportPeriod(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 1)));

        assertTrue(ex.getMessage().contains("2026-12-05"));
    }

    @Test
    @DisplayName("Rechaza un rango sin fechas")
    void rejectsMissingDates() {
        assertThrows(InvalidReportRangeException.class, () -> new ReportPeriod(null, TODAY));
        assertThrows(InvalidReportRangeException.class, () -> new ReportPeriod(TODAY, null));
    }

    @Test
    @DisplayName("Acepta hasta 366 días y rechaza uno más")
    void enforcesMaximumLength() {
        LocalDate from = LocalDate.of(2025, 12, 3);

        assertEquals(366, new ReportPeriod(from, from.plusDays(365)).days());
        assertThrows(InvalidReportRangeException.class, () -> new ReportPeriod(from, from.plusDays(366)));
    }

    @Test
    @DisplayName("Un rango de un solo día va desde las 00:00 hasta las 00:00 del día siguiente")
    void singleDayBounds() {
        ReportPeriod period = new ReportPeriod(TODAY, TODAY);

        assertEquals(1, period.days());
        assertEquals(TODAY.atStartOfDay(), period.startInclusive());
        assertEquals(TODAY.plusDays(1).atStartOfDay(), period.endExclusive());
    }

    @Test
    @DisplayName("Lista todos los días del rango, incluyendo el primero y el último")
    void listsEveryDay() {
        ReportPeriod period = new ReportPeriod(LocalDate.of(2026, 11, 29), LocalDate.of(2026, 12, 2));

        assertEquals(List.of(
                LocalDate.of(2026, 11, 29),
                LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 2)), period.dates());
    }
}
