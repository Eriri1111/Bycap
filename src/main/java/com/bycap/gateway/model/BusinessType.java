package com.bycap.gateway.model;

/**
 * Tipo de negocio de un Establecimiento (BusinessLocation).
 *
 * STORE       — Tienda o supermercado.
 * RESTAURANT  — Restaurante o punto de comida.
 * GAS_STATION — Estación de combustible.
 * OTHER       — Otro tipo de establecimiento.
 */
public enum BusinessType {
    STORE,
    RESTAURANT,
    GAS_STATION,
    OTHER
}
