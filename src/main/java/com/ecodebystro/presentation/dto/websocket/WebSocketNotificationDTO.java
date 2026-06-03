package com.ecodebystro.presentation.dto.websocket;

import java.io.Serializable;
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para el envio de notificaciones en tiempo real a traves de WebSockets.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebSocketNotificationDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private TipoNotificacion tipo;
    private String mensaje;
    private Long pedidoId;
    private String mesaId;
    private OffsetDateTime timestamp;
}
