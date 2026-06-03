package com.ecodebystro.domain.order.state;

import com.ecodebystro.domain.enums.OrderStatus;

public class CancelledState implements OrderState {

    /**
     * Estado persistido equivalente.
     *
     * @return CANCELLED
     */
    @Override
    public OrderStatus getStatus() {
        return OrderStatus.CANCELLED;
    }

    /**
     * Nombre visible del estado.
     *
     * @return etiqueta descriptiva
     */
    @Override
    public String getDisplayName() {
        return "Cancelado";
    }
}
