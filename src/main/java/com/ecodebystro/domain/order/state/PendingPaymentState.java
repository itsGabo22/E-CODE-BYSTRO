package com.ecodebystro.domain.order.state;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.payment.strategy.PaymentStrategy;

public class PendingPaymentState implements OrderState {

    /**
     * Procesa el pago y confirma el pedido si la pasarela responde exitosamente.
     *
     * @param pedido pedido objetivo
     * @param strategy estrategia de pago
     */
    @Override
    public void procesar(Pedido pedido, PaymentStrategy strategy) {
        if (strategy == null) {
            throw new DominioException("La estrategia de pago es obligatoria");
        }
        if ("CASH".equals(strategy.getNombre())) {
            pedido.transicionarEstado(new WaitingCashierState());
        } else {
            pedido.transicionarEstado(new ConfirmedState());
        }
    }

    /**
     * Cancela un pedido pendiente de pago.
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
     * @return PENDING_PAYMENT
     */
    @Override
    public OrderStatus getStatus() {
        return OrderStatus.PENDING_PAYMENT;
    }

    /**
     * Nombre visible del estado.
     *
     * @return etiqueta descriptiva
     */
    @Override
    public String getDisplayName() {
        return "Pendiente de pago";
    }
}
