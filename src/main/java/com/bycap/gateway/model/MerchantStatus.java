package com.bycap.gateway.model;

/**
 * Estados posibles de un Comercio (Merchant) en la plataforma Bycap.
 *
 * ACTIVE    — Comercio operativo; puede procesar pagos.
 * INACTIVE  — Comercio desactivado temporalmente; no procesa pagos.
 * SUSPENDED — Comercio suspendido por incumplimiento; bloqueado.
 */
public enum MerchantStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED
}
