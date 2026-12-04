package com.bycap.gateway.model;

import com.bycap.gateway.exception.InvalidReportRangeException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Rango de fechas de un reporte de ventas, con ambos días incluidos.
 *
 * <p>Es inmutable y valida sus reglas al crearse: la fecha inicial no puede
 * ser posterior a la final y el rango no puede pasar de {@value #MAX_DAYS} días.
 * GRASP: Information Expert, sabe calcular sus días y sus límites.</p>
 *
 * @param from primer día del reporte
 * @param to   último día del reporte
 */
public record ReportPeriod(LocalDate from, LocalDate to) {

    /**
     * Días que se toman cuando no se indica la fecha inicial.
     */
    public static final int DEFAULT_DAYS = 30;

    /**
     * Máximo de días que puede abarcar un reporte.
     */
    public static final int MAX_DAYS = 366;

    /**
     * Valida el rango al crearlo.
     *
     * @throws InvalidReportRangeException si falta una fecha, si están al revés
     *                                     o si el rango es demasiado largo
     */
    public ReportPeriod {
        if (from == null || to == null) {
            throw new InvalidReportRangeException("El reporte necesita una fecha inicial y una fecha final.");
        }
        if (from.isAfter(to)) {
            throw new InvalidReportRangeException(
                    "La fecha inicial (" + from + ") no puede ser posterior a la fecha final (" + to + ").");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_DAYS) {
            throw new InvalidReportRangeException(
                    "El reporte no puede abarcar más de " + MAX_DAYS + " días.");
        }
    }

    /**
     * Arma el rango completando las fechas que no se enviaron.
     *
     * <p>Sin fecha final se usa {@code today}. Sin fecha inicial se toman los
     * últimos {@value #DEFAULT_DAYS} días hasta la fecha final.</p>
     *
     * @param from  fecha inicial, puede ser {@code null}
     * @param to    fecha final, puede ser {@code null}
     * @param today día actual
     * @return rango validado
     * @throws InvalidReportRangeException si el rango resultante no es válido
     */
    public static ReportPeriod of(LocalDate from, LocalDate to, LocalDate today) {
        LocalDate end = to != null ? to : today;
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_DAYS - 1L);
        return new ReportPeriod(start, end);
    }

    /**
     * Cuenta los días del rango, incluyendo el primero y el último.
     *
     * @return cantidad de días
     */
    public long days() {
        return ChronoUnit.DAYS.between(from, to) + 1;
    }

    /**
     * Devuelve el primer instante del rango.
     *
     * @return inicio del primer día
     */
    public LocalDateTime startInclusive() {
        return from.atStartOfDay();
    }

    /**
     * Devuelve el primer instante después del rango.
     *
     * @return inicio del día siguiente al último
     */
    public LocalDateTime endExclusive() {
        return to.plusDays(1).atStartOfDay();
    }

    /**
     * Lista todos los días del rango en orden.
     *
     * @return días del rango
     */
    public List<LocalDate> dates() {
        return from.datesUntil(to.plusDays(1)).toList();
    }
}
