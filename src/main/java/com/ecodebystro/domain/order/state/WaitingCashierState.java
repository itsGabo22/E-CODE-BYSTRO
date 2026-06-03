package com.ecodebystro.domain.order.state;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.payment.strategy.PaymentStrategy;

/**
 * Estado intermedio para pedidos pagados en efectivo que esperan
 * confirmación física del cajero antes de pasar a CONFIRMED.
 *
 * NOTA DE DISEÑO: Este estado extiende el diagrama UML original (v1.0)
 * que modelaba cuatro estados base. Fue agregado en la implementación
 * para cubrir correctamente HU-04: el cajero debe visualizar la orden
 * y confirmar la recepción del dinero antes de liberar el pedido a cocina.
 * Referencia: RF-002, HU-04 del Documento de Requerimientos Final.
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
