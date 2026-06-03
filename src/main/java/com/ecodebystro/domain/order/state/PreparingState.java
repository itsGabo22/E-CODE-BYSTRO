package com.ecodebystro.domain.order.state;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.model.pedido.Pedido;

public class PreparingState implements OrderState {

    /**
     * Marca el pedido como listo para despacho.
     *
     * @param pedido pedido objetivo
     */
    @Override
    public void entregar(Pedido pedido) {
        pedido.transicionarEstado(new ReadyState());
    }

    /**
     * Cancela un pedido en preparacion.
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
     * @return PREPARING
     */
    @Override
    public OrderStatus getStatus() {
        return OrderStatus.PREPARING;
    }

    /**
     * Nombre visible del estado.
     *
     * @return etiqueta descriptiva
     */
    @Override
    public String getDisplayName() {
        return "En preparacion";
    }
}
