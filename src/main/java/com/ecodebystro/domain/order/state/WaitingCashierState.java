package com.ecodebystro.domain.order.state;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.payment.strategy.PaymentStrategy;

/**
 * Estado que representa un pedido pendiente de pago en efectivo por caja.
 */
public class WaitingCashierState implements OrderState {

    /**
     * Confirma el pago en efectivo y avanza el pedido.
     *
     * @param pedido pedido objetivo
     * @param strategy estrategia de pago
     */
    @Override
    public void procesar(Pedido pedido, PaymentStrategy strategy) {
        pedido.transicionarEstado(new ConfirmedState());
    }

    /**
     * Cancela un pedido esperando confirmacion.
     *
     * @param pedido pedido objetivo
     */
    @Override
    public void cancelar(Pedido pedido) {
        pedido.transicionarEstado(new CancelledState());
    }

    /**
     * Estado persistido equivalente.
     *
     * @return WAITING_CASHIER
     */
    @Override
    public OrderStatus getStatus() {
        return OrderStatus.WAITING_CASHIER;
    }

    /**
     * Nombre visible del estado.
     *
     * @return etiqueta descriptiva
     */
    @Override
    public String getDisplayName() {
        return "Esperando confirmación en caja";
    }
}
