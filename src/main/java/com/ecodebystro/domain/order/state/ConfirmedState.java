package com.ecodebystro.domain.order.state;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.model.pedido.Pedido;

public class ConfirmedState implements OrderState {

    /**
     * Mueve el pedido confirmado a preparacion.
     *
     * @param pedido pedido objetivo
     */
    @Override
    public void preparar(Pedido pedido) {
        pedido.transicionarEstado(new PreparingState());
    }

    /**
     * Cancela un pedido confirmado.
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
     * @return CONFIRMED
     */
    @Override
    public OrderStatus getStatus() {
        return OrderStatus.CONFIRMED;
    }

    /**
     * Nombre visible del estado.
     *
     * @return etiqueta descriptiva
     */
    @Override
    public String getDisplayName() {
        return "Confirmado";
    }
}
