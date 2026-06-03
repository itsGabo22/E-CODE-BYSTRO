package com.ecodebystro.domain.order.state;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.exception.DominioException;

public final class OrderStateFactory {

    private OrderStateFactory() {
    }

    /**
     * Construye el objeto de estado a partir del estado persistido.
     *
     * @param status estado persistido
     * @return implementacion del estado
     */
    public static OrderState fromStatus(OrderStatus status) {
        if (status == null) {
            throw new DominioException("El estado del pedido es obligatorio");
        }
        return switch (status) {
            case PENDING_PAYMENT -> new PendingPaymentState();
            case WAITING_CASHIER -> new WaitingCashierState();
            case CONFIRMED -> new ConfirmedState();
            case PREPARING -> new PreparingState();
            case READY -> new ReadyState();
            case DELIVERED -> new DeliveredState();
            case CANCELLED -> new CancelledState();
        };
    }
}
