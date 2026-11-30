package com.bycap.gateway.model;

/**
 * Estados posibles de un Establecimiento (BusinessLocation).
 *
 * ACTIVE   — Establecimiento operativo; puede recibir pagos.
 * INACTIVE — Desactivado temporalmente; no procesa pagos.
 * CLOSED   — Cerrado permanentemente.
 */
public enum LocationStatus {
    ACTIVE,
    INACTIVE,
    CLOSED
}
