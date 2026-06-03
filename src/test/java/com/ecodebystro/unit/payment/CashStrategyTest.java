package com.ecodebystro.unit.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecodebystro.application.mapper.PedidoMapper;
import com.ecodebystro.application.service.NotificationBroker;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.payment.strategy.PaymentResult;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.infrastructure.payment.CashPaymentStrategy;
import com.ecodebystro.presentation.dto.response.PedidoResponseDTO;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CashStrategyTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private PedidoMapper pedidoMapper;

    @Mock
    private NotificationBroker notificationBroker;

    @InjectMocks
    private CashPaymentStrategy cashPaymentStrategy;

    @Test
    void testProcesarPagoCashExitoso() {
        // Arrange
        Long pedidoId = 42L;
        Double monto = 15000.0;

        Pedido pedido = Pedido.builder()
                .id(pedidoId)
                .estado(OrderStatus.PENDING_PAYMENT)
                .total(monto)
                .build();

        PedidoResponseDTO responseDTO = new PedidoResponseDTO();
        responseDTO.setId(pedidoId);
        responseDTO.setEstado(OrderStatus.WAITING_CASHIER);

        when(pedidoRepository.findById(pedidoId)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(pedidoMapper.toResponseDTO(any(Pedido.class))).thenReturn(responseDTO);

        // Act
        PaymentResult result = cashPaymentStrategy.procesarPago(pedidoId, monto, null);

        // Assert
        assertFalse(result.exitoso());
        assertNull(result.transaccionId());
        assertEquals("PENDING_CASHIER", result.estado());
        assertEquals("Pendiente de confirmacion fisica en caja", result.mensajeError());

        // Verificar cambio de estado del pedido a WAITING_CASHIER
        assertEquals(OrderStatus.WAITING_CASHIER, pedido.getEstado());

        // Verificar que se llamo al repo para guardar
        verify(pedidoRepository).save(pedido);

        // Verificar que se notifico al cajero via WebSocket broker
        verify(notificationBroker).notificarCajero(responseDTO);
    }

    @Test
    void testGetNombre() {
        assertEquals("CASH", cashPaymentStrategy.getNombre());
    }
}
