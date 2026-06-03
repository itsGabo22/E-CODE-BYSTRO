package com.ecodebystro.application.service;

import com.ecodebystro.domain.enums.MetodoPago;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.model.usuario.Staff;
import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.domain.repository.PagoRepository;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.presentation.dto.response.PedidoResponseDTO;
import com.ecodebystro.presentation.dto.websocket.TipoNotificacion;
import com.ecodebystro.presentation.dto.websocket.WebSocketNotificationDTO;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Service;

/**
 * Agente de notificaciones en tiempo real (STOMP Broker) para emitir eventos
 * de pedidos, cocina, cajeros y meseros.
 */
@Service
@RequiredArgsConstructor
public class NotificationBroker {

    private final SimpMessageSendingOperations messagingTemplate;
    private final UsuarioRepository usuarioRepository;
    private final PagoRepository pagoRepository;

    /**
     * Envia una notificacion de nuevo pedido confirmado a la cocina.
     *
     * @param pedido pedido confirmado
     */
    public void notificarCocina(PedidoResponseDTO pedido) {
        WebSocketNotificationDTO payload = WebSocketNotificationDTO.builder()
                .tipo(TipoNotificacion.PEDIDO_NUEVO)
                .mensaje("Nuevo pedido listo para preparacion en cocina")
                .pedidoId(pedido.getId())
                .mesaId(pedido.getIdMesa())
                .timestamp(OffsetDateTime.now())
                .build();
        messagingTemplate.convertAndSend("/topic/cocina", payload);
    }

    /**
     * Envia una notificacion de pedido pendiente de pago al cajero.
     *
     * @param pedido pedido pendiente
     */
    public void notificarCajero(PedidoResponseDTO pedido) {
        WebSocketNotificationDTO payload = WebSocketNotificationDTO.builder()
                .tipo(TipoNotificacion.PEDIDO_CONFIRMADO)
                .mensaje("Pedido pendiente de confirmacion de pago en efectivo")
                .pedidoId(pedido.getId())
                .mesaId(pedido.getIdMesa())
                .timestamp(OffsetDateTime.now())
                .build();
        messagingTemplate.convertAndSend("/topic/cajero", payload);
    }

    /**
     * Envia una notificacion de pedido listo para entrega al mesero asignado.
     *
     * @param meseroId identificador del mesero
     * @param pedido pedido listo
     */
    public void notificarMesero(Long meseroId, PedidoResponseDTO pedido) {
        WebSocketNotificationDTO payload = WebSocketNotificationDTO.builder()
                .tipo(TipoNotificacion.PEDIDO_LISTO)
                .mensaje("Pedido listo para entrega en mesa: " + pedido.getIdMesa())
                .pedidoId(pedido.getId())
                .mesaId(pedido.getIdMesa())
                .timestamp(OffsetDateTime.now())
                .build();
        messagingTemplate.convertAndSend("/topic/mesero/" + meseroId, payload);
    }

    /**
     * Envia una notificacion general o estructurada a la mesa especifica.
     *
     * @param mesaId identificador de la mesa
     * @param payload mensaje de texto o DTO estruturado
     */
    public void notificarMesa(String mesaId, Object payload) {
        if (payload instanceof String) {
            String msg = (String) payload;
            TipoNotificacion tipo = TipoNotificacion.TEST;
            if (msg.contains("preparado") || msg.contains("preparando")) {
                tipo = TipoNotificacion.PEDIDO_PREPARANDO;
            } else if (msg.contains("entregado")) {
                tipo = TipoNotificacion.PEDIDO_ENTREGADO;
            } else if (msg.contains("listo")) {
                tipo = TipoNotificacion.PEDIDO_LISTO;
            } else if (msg.contains("confirmado")) {
                tipo = TipoNotificacion.PEDIDO_CONFIRMADO;
            }
            WebSocketNotificationDTO notif = WebSocketNotificationDTO.builder()
                    .tipo(tipo)
                    .mensaje(msg)
                    .mesaId(mesaId)
                    .timestamp(OffsetDateTime.now())
                    .build();
            messagingTemplate.convertAndSend("/topic/mesa/" + mesaId, notif);
        } else {
            messagingTemplate.convertAndSend("/topic/mesa/" + mesaId, payload);
        }
    }

    /**
     * Propaga las notificaciones a los distintos topicos segun la transicion de estado.
     *
     * @param pedido pedido en transicion
     */
    public void notificarCambioEstado(PedidoResponseDTO pedido) {
        if (pedido == null || pedido.getEstado() == null) {
            return;
        }
        String mesaId = pedido.getIdMesa();

        switch (pedido.getEstado()) {
            case CONFIRMED:
                notificarCocina(pedido);
                // Si fue efectivo, notificar cajero
                pagoRepository.findByPedidoId(pedido.getId()).ifPresent(pago -> {
                    if (MetodoPago.CASH.equals(pago.getMetodo())) {
                        notificarCajero(pedido);
                    }
                });
                // Notificar mesa de la confirmacion
                notificarMesa(mesaId, "Tu pedido ha sido confirmado");
                break;

            case PREPARING:
                notificarMesa(mesaId, "Tu pedido está siendo preparado");
                break;

            case READY:
                Long meseroId = obtenerMeseroParaMesa(mesaId);
                notificarMesero(meseroId, pedido);
                notificarMesa(mesaId, "Tu pedido está listo");
                break;

            case DELIVERED:
                notificarMesa(mesaId, "Tu pedido ha sido entregado");
                break;

            default:
                break;
        }
    }

    /**
     * Resuelve el mesero asignado a la zona de la mesa.
     *
     * @param mesaId mesa de interes
     * @return identificador del mesero asignado o fallback
     */
    public Long obtenerMeseroParaMesa(String mesaId) {
        String zona = "ZONA_A";
        if (mesaId != null) {
            String upper = mesaId.toUpperCase();
            if (upper.contains("ZONA_A") || upper.contains("-A") || upper.endsWith("A")) {
                zona = "ZONA_A";
            } else if (upper.contains("ZONA_B") || upper.contains("-B") || upper.endsWith("B")) {
                zona = "ZONA_B";
            }
        }

        List<Usuario> meseros = usuarioRepository.findMeserosByZona(zona);
        if (!meseros.isEmpty()) {
            return meseros.get(0).getId();
        }

        List<Staff> todosMeseros = usuarioRepository.findStaffByRol(Rol.MESERO);
        if (!todosMeseros.isEmpty()) {
            return todosMeseros.get(0).getId();
        }

        return 0L;
    }
}
