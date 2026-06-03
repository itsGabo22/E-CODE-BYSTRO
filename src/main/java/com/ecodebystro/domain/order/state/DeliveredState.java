package com.ecodebystro.domain.order.state;

import com.ecodebystro.domain.enums.OrderStatus;

public class DeliveredState implements OrderState {

    /**
     * Estado persistido equivalente.
     *
     * @return DELIVERED
     */
    @Override
    public OrderStatus getStatus() {
        return OrderStatus.DELIVERED;
    }

    /**
     * Nombre visible del estado.
     *
     * @return etiqueta descriptiva
     */
    @Override
    public String getDisplayName() {
        return "Entregado";
    }
}
