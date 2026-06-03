package com.ecodebystro.domain.payment.strategy;

import java.util.Map;

/**
 * Estrategia de procesamiento de pagos para desacoplar pasarelas y metodos.
 */
public interface PaymentStrategy {

    /**
     * Procesa el pago asociado al pedido.
     *
     * @param pedidoId identificador del pedido
     * @param monto monto a cobrar
     * @param params parametros adicionales de la transaccion
     * @return resultado del procesamiento del pago
     */
    PaymentResult procesarPago(Long pedidoId, Double monto, Map<String, String> params);

    /**
     * Nombre funcional de la estrategia.
     *
     * @return nombre de la pasarela o metodo
     */
    String getNombre();
}
