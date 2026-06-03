package com.ecodebystro.presentation.controller;

import com.ecodebystro.presentation.dto.websocket.TipoNotificacion;
import com.ecodebystro.presentation.dto.websocket.WebSocketNotificationDTO;
import java.time.OffsetDateTime;
import org.springframework.context.annotation.Profile;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

/**
 * Controlador de prueba para verificar la conexion WebSocket en el perfil dev.
 */
@Controller
@Profile("dev")
public class WebSocketTestController {

    /**
     * Recibe mensajes en /app/test y los propaga a /topic/test.
     *
     * @param mensaje mensaje de prueba enviado por el cliente
     * @return DTO de notificacion de prueba
     */
    @MessageMapping("/test")
    @SendTo("/topic/test")
    public WebSocketNotificationDTO verificarConexion(String mensaje) {
        return WebSocketNotificationDTO.builder()
                .tipo(TipoNotificacion.TEST)
                .mensaje("Conexion de prueba exitosa: " + mensaje)
                .timestamp(OffsetDateTime.now())
                .build();
    }
}
