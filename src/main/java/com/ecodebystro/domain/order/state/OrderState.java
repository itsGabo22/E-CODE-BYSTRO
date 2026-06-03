package com.ecodebystro.domain.order.state;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.exception.UnauthorizedStateTransitionException;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.payment.strategy.PaymentStrategy;

/**
 * Estado del ciclo de vida de un pedido.
 */
public interface OrderState {

    /**
     * Procesa el pago del pedido.
     *
     * @param pedido pedido objetivo
     * @param strategy estrategia de pago
     */
    default void procesar(Pedido pedido, PaymentStrategy strategy) {
        throw invalidTransition("procesar", pedido);
    }

    /**
     * Mueve el pedido a preparacion.
     *
     * @param pedido pedido objetivo
     */
    default void preparar(Pedido pedido) {
        throw invalidTransition("preparar", pedido);
    }

    /**
     * Avanza el pedido en la fase de entrega o despacho.
     *
     * @param pedido pedido objetivo
     */
    default void entregar(Pedido pedido) {
        throw invalidTransition("entregar", pedido);
    }

    /**
     * Cancela el pedido si el estado lo permite.
     *
     * @param pedido pedido objetivo
     */
    default void cancelar(Pedido pedido) {
        throw invalidTransition("cancelar", pedido);
    }

    /**
     * Estado persistido equivalente.
     *
     * @return estado de pedido
     */
    OrderStatus getStatus();

    /**
     * Nombre visible del estado.
     *
     * @return etiqueta descriptiva
     */
    String getDisplayName();

    /**
     * Construye una excepcion estandar para transiciones no permitidas.
     *
     * @param accion accion solicitada
     * @param pedido pedido objetivo
     * @return excepcion de dominio
     */
    default UnauthorizedStateTransitionException invalidTransition(String accion, Pedido pedido) {
        OrderStatus estadoActual = pedido == null ? getStatus() : pedido.getEstado();
        return new UnauthorizedStateTransitionException(
                "No se puede " + accion + " un pedido en estado " + estadoActual
        );
    }
}
