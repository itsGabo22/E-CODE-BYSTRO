package com.ecodebystro.unit.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecodebystro.application.service.NotificationBroker;
import com.ecodebystro.domain.enums.MetodoPago;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.model.pago.Pago;
import com.ecodebystro.domain.model.usuario.Mesero;
import com.ecodebystro.domain.repository.PagoRepository;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.presentation.dto.response.PedidoResponseDTO;
import com.ecodebystro.presentation.dto.websocket.TipoNotificacion;
import com.ecodebystro.presentation.dto.websocket.WebSocketNotificationDTO;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessageSendingOperations;

@ExtendWith(MockitoExtension.class)
class NotificationBrokerTest {

    @Mock
    private SimpMessageSendingOperations messagingTemplate;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PagoRepository pagoRepository;

    private NotificationBroker notificationBroker;

    @BeforeEach
    void setUp() {
        notificationBroker = new NotificationBroker(messagingTemplate, usuarioRepository, pagoRepository);
    }

    @Test
    void testNotificarCocina() {
        PedidoResponseDTO pedido = PedidoResponseDTO.builder()
                .id(1L)
                .idMesa("mesa-01")
                .estado(OrderStatus.CONFIRMED)
                .build();

        notificationBroker.notificarCocina(pedido);

        verify(messagingTemplate).convertAndSend(eq("/topic/cocina"), any(WebSocketNotificationDTO.class));
    }

    @Test
    void testNotificarCajero() {
        PedidoResponseDTO pedido = PedidoResponseDTO.builder()
                .id(1L)
                .idMesa("mesa-01")
                .estado(OrderStatus.PENDING_PAYMENT)
                .build();

        notificationBroker.notificarCajero(pedido);

        verify(messagingTemplate).convertAndSend(eq("/topic/cajero"), any(WebSocketNotificationDTO.class));
    }

    @Test
    void testNotificarMesero() {
        PedidoResponseDTO pedido = PedidoResponseDTO.builder()
                .id(1L)
                .idMesa("mesa-01")
                .estado(OrderStatus.READY)
                .build();

        notificationBroker.notificarMesero(2L, pedido);

        verify(messagingTemplate).convertAndSend(eq("/topic/mesero/2"), any(WebSocketNotificationDTO.class));
    }

    @Test
    void testNotificarMesaStringPayload() {
        notificationBroker.notificarMesa("mesa-01", "Tu pedido está siendo preparado");

        verify(messagingTemplate).convertAndSend(eq("/topic/mesa/mesa-01"), any(WebSocketNotificationDTO.class));
    }

    @Test
    void testNotificarMesaObjectPayload() {
        WebSocketNotificationDTO notif = WebSocketNotificationDTO.builder().build();
        notificationBroker.notificarMesa("mesa-01", notif);

        verify(messagingTemplate).convertAndSend("/topic/mesa/mesa-01", notif);
    }

    @Test
    void testNotificarCambioEstadoConfirmedEfectivo() {
        PedidoResponseDTO pedido = PedidoResponseDTO.builder()
                .id(1L)
                .idMesa("mesa-A1")
                .estado(OrderStatus.CONFIRMED)
                .build();

        Pago pago = Pago.builder()
                .metodo(MetodoPago.CASH)
                .build();

        when(pagoRepository.findByPedidoId(1L)).thenReturn(Optional.of(pago));

        notificationBroker.notificarCambioEstado(pedido);

        // Notifica a Cocina, Cajero (por ser efectivo) y Mesa
        verify(messagingTemplate).convertAndSend(eq("/topic/cocina"), any(WebSocketNotificationDTO.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/cajero"), any(WebSocketNotificationDTO.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/mesa/mesa-A1"), any(WebSocketNotificationDTO.class));
    }

    @Test
    void testNotificarCambioEstadoPreparing() {
        PedidoResponseDTO pedido = PedidoResponseDTO.builder()
                .id(1L)
                .idMesa("mesa-01")
                .estado(OrderStatus.PREPARING)
                .build();

        notificationBroker.notificarCambioEstado(pedido);

        verify(messagingTemplate).convertAndSend(eq("/topic/mesa/mesa-01"), any(WebSocketNotificationDTO.class));
    }

    @Test
    void testNotificarCambioEstadoReady() {
        PedidoResponseDTO pedido = PedidoResponseDTO.builder()
                .id(1L)
                .idMesa("mesa-A1")
                .estado(OrderStatus.READY)
                .build();

        Mesero mesero = Mesero.builder().id(3L).zonaAtencion("ZONA_A").build();
        when(usuarioRepository.findMeserosByZona("ZONA_A")).thenReturn(List.of(mesero));

        notificationBroker.notificarCambioEstado(pedido);

        // Notifica a Mesero y Mesa
        verify(messagingTemplate).convertAndSend(eq("/topic/mesero/3"), any(WebSocketNotificationDTO.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/mesa/mesa-A1"), any(WebSocketNotificationDTO.class));
    }
}
