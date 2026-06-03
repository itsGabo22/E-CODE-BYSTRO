package com.ecodebystro.unit.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.exception.UnauthorizedStateTransitionException;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.payment.strategy.PaymentStrategy;
import com.ecodebystro.domain.payment.strategy.PaymentResult;
import org.junit.jupiter.api.Test;

class PedidoStateMachineTest {

    @Test
    void testTransicionValidaPendingToConfirmed() {
        Pedido pedido = pedidoEnEstado(OrderStatus.PENDING_PAYMENT);
        PaymentStrategy strategy = paymentStrategyExitosa();

        pedido.getStateObject().procesar(pedido, strategy);

        assertEquals(OrderStatus.CONFIRMED, pedido.getEstado());
    }

    @Test
    void testTransicionValidaPendingToWaitingCashier() {
        Pedido pedido = pedidoEnEstado(OrderStatus.PENDING_PAYMENT);
        PaymentStrategy strategy = paymentStrategyCash();

        pedido.getStateObject().procesar(pedido, strategy);

        assertEquals(OrderStatus.WAITING_CASHIER, pedido.getEstado());
    }

    @Test
    void testTransicionValidaWaitingCashierToConfirmed() {
        Pedido pedido = pedidoEnEstado(OrderStatus.WAITING_CASHIER);
        PaymentStrategy strategy = paymentStrategyExitosa();

        pedido.getStateObject().procesar(pedido, strategy);

        assertEquals(OrderStatus.CONFIRMED, pedido.getEstado());
    }

    @Test
    void testTransicionValidaConfirmedToPreparing() {
        Pedido pedido = pedidoEnEstado(OrderStatus.CONFIRMED);

        pedido.getStateObject().preparar(pedido);

        assertEquals(OrderStatus.PREPARING, pedido.getEstado());
    }

    @Test
    void testTransicionValidaPreparingToReady() {
        Pedido pedido = pedidoEnEstado(OrderStatus.PREPARING);

        pedido.getStateObject().entregar(pedido); // En PreparingState, entregar() mueve a READY

        assertEquals(OrderStatus.READY, pedido.getEstado());
    }

    @Test
    void testTransicionValidaReadyToDelivered() {
        Pedido pedido = pedidoEnEstado(OrderStatus.READY);

        pedido.getStateObject().entregar(pedido); // En ReadyState, entregar() mueve a DELIVERED

        assertEquals(OrderStatus.DELIVERED, pedido.getEstado());
    }

    @Test
    void testCancelacionDesdePendingPayment() {
        Pedido pedido = pedidoEnEstado(OrderStatus.PENDING_PAYMENT);

        pedido.getStateObject().cancelar(pedido);

        assertEquals(OrderStatus.CANCELLED, pedido.getEstado());
    }

    @Test
    void testCancelacionDesdeWaitingCashier() {
        Pedido pedido = pedidoEnEstado(OrderStatus.WAITING_CASHIER);

        pedido.getStateObject().cancelar(pedido);

        assertEquals(OrderStatus.CANCELLED, pedido.getEstado());
    }

    @Test
    void testCancelacionDesdeConfirmed() {
        Pedido pedido = pedidoEnEstado(OrderStatus.CONFIRMED);

        pedido.getStateObject().cancelar(pedido);

        assertEquals(OrderStatus.CANCELLED, pedido.getEstado());
    }

    @Test
    void testTransicionInvalidaPendingToDelivered() {
        Pedido pedido = pedidoEnEstado(OrderStatus.PENDING_PAYMENT);

        assertThrows(
                UnauthorizedStateTransitionException.class,
                () -> pedido.getStateObject().entregar(pedido)
        );
    }

    @Test
    void testTransicionInvalidaWaitingCashierToPreparing() {
        Pedido pedido = pedidoEnEstado(OrderStatus.WAITING_CASHIER);

        assertThrows(
                UnauthorizedStateTransitionException.class,
                () -> pedido.getStateObject().preparar(pedido)
        );
    }

    @Test
    void testTransicionInvalidaConfirmedToReady() {
        Pedido pedido = pedidoEnEstado(OrderStatus.CONFIRMED);

        assertThrows(
                UnauthorizedStateTransitionException.class,
                () -> pedido.getStateObject().entregar(pedido)
        );
    }

    @Test
    void testTransicionInvalidaDeliveredAcciones() {
        Pedido pedido = pedidoEnEstado(OrderStatus.DELIVERED);

        assertThrows(
                UnauthorizedStateTransitionException.class,
                () -> pedido.getStateObject().cancelar(pedido)
        );
        assertThrows(
                UnauthorizedStateTransitionException.class,
                () -> pedido.getStateObject().preparar(pedido)
        );
    }

    @Test
    void testTransicionInvalidaCancelledAcciones() {
        Pedido pedido = pedidoEnEstado(OrderStatus.CANCELLED);

        assertThrows(
                UnauthorizedStateTransitionException.class,
                () -> pedido.getStateObject().preparar(pedido)
        );
        assertThrows(
                UnauthorizedStateTransitionException.class,
                () -> pedido.getStateObject().entregar(pedido)
        );
    }

    private Pedido pedidoEnEstado(OrderStatus estado) {
        return Pedido.builder()
                .id(1L)
                .idMesa("MESA-1")
                .estado(estado)
                .total(100.0)
                .esTemporalBoolean(true)
                .build();
    }

    private PaymentStrategy paymentStrategyExitosa() {
        PaymentStrategy strategy = mock(PaymentStrategy.class);
        when(strategy.procesarPago(any(), any(), any())).thenReturn(new PaymentResult(true, "MOCK-1", "APPROVED", null, null));
        when(strategy.getNombre()).thenReturn("Wompi");
        return strategy;
    }

    private PaymentStrategy paymentStrategyCash() {
        PaymentStrategy strategy = mock(PaymentStrategy.class);
        when(strategy.procesarPago(any(), any(), any())).thenReturn(new PaymentResult(false, null, "PENDING", null, null));
        when(strategy.getNombre()).thenReturn("CASH");
        return strategy;
    }
}
