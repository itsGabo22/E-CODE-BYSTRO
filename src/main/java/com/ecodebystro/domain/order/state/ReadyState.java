package com.ecodebystro.domain.order.state;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.model.pedido.Pedido;

public class ReadyState implements OrderState {

    /**
     * Marca el pedido como entregado.
     *
     * @param pedido pedido objetivo
     */
    @Override
    public void entregar(Pedido pedido) {
        pedido.transicionarEstado(new DeliveredState());
    }

    /**
     * Cancela un pedido listo antes de entrega.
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
     * @return READY
     */
    @Override
    public OrderStatus getStatus() {
        return OrderStatus.READY;
    }

    /**
     * Nombre visible del estado.
     *
     * @return etiqueta descriptiva
     */
    @Override
    public String getDisplayName() {
        return "Listo para entregar";
    }
}
