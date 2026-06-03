package com.ecodebystro.presentation.dto.websocket;

/**
 * Tipos de notificaciones en tiempo real enviadas a traves de WebSockets.
 */
public enum TipoNotificacion {
    PEDIDO_NUEVO,
    PEDIDO_CONFIRMADO,
    PEDIDO_PREPARANDO,
    PEDIDO_LISTO,
    PEDIDO_ENTREGADO,
    SOLICITUD_ASISTENCIA,
    TEST
}
