package com.ecodebystro.domain.enums;

/**
 * Estados del ciclo de vida de un Pedido.
 *
 * Flujo base definido en los diagramas UML aprobados (v1.0):
 *   PENDING_PAYMENT → CONFIRMED → PREPARING → READY → DELIVERED
 *
 * Extensión implementada para cubrir HU-04 (pago en efectivo):
 *   PENDING_PAYMENT → WAITING_CASHIER → CONFIRMED → PREPARING → READY → DELIVERED
 *
 * WAITING_CASHIER: estado intermedio donde el cajero confirma
 * físicamente la recepción del dinero antes de liberar el pedido a cocina.
 * Este estado no figura en los diagramas originales y fue agregado
 * durante la implementación como decisión de diseño documentada.
 */
public enum OrderStatus {
    PENDING_PAYMENT,
    WAITING_CASHIER,  // Extensión HU-04: pago en efectivo pendiente de cajero
    CONFIRMED,
    PREPARING,
    READY,
    DELIVERED,
    CANCELLED
}
