package com.ecodebystro.infrastructure.payment;

import com.ecodebystro.application.mapper.PedidoMapper;
import com.ecodebystro.application.service.NotificationBroker;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.order.state.WaitingCashierState;
import com.ecodebystro.domain.payment.strategy.PaymentResult;
import com.ecodebystro.domain.payment.strategy.PaymentStrategy;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.domain.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Estrategia de pago en efectivo por caja.
 */
@Slf4j
@Component("cashPaymentStrategy")
@RequiredArgsConstructor
public class CashPaymentStrategy implements PaymentStrategy {

    private final PedidoRepository pedidoRepository;
    private final PedidoMapper pedidoMapper;
    private final NotificationBroker notificationBroker;

    @Override
    public PaymentResult procesarPago(Long pedidoId, Double monto, Map<String, String> params) {
        log.info("Procesando solicitud de pago en efectivo para pedido ID: {}", pedidoId);
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con ID: " + pedidoId));

        // Transicionar el estado del pedido a WAITING_CASHIER
        pedido.transicionarEstado(new WaitingCashierState());
        Pedido guardado = pedidoRepository.save(pedido);

        // Notificar al cajero mediante WebSocket
        notificationBroker.notificarCajero(pedidoMapper.toResponseDTO(guardado));

        // Retorna exitoso=false porque está pendiente de aprobación física por caja
        return new PaymentResult(
                false,
                null,
                "PENDING_CASHIER",
                null,
                "Pendiente de confirmacion fisica en caja"
        );
    }

    @Override
    public String getNombre() {
        return "CASH";
    }
}
