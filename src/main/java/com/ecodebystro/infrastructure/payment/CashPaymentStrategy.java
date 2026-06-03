package com.ecodebystro.infrastructure.payment;

import com.ecodebystro.domain.payment.strategy.PaymentResult;
import com.ecodebystro.domain.payment.strategy.PaymentStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Estrategia de pago en efectivo.
 *
 * Responsabilidad única: señalar que el método de pago es efectivo
 * y retornar resultado PENDING_CASHIER. La transición de estado del
 * pedido a WAITING_CASHIER y la notificación al cajero son
 * responsabilidad del PagoService (principio de responsabilidad única).
 */
@Slf4j
@Component("cashPaymentStrategy")
public class CashPaymentStrategy implements PaymentStrategy {

    @Override
    public PaymentResult procesarPago(Long pedidoId, Double monto,
                                      Map<String, String> params) {
        log.info("Solicitud de pago en efectivo registrada para pedido ID: {}",
                pedidoId);
        return new PaymentResult(
                false,
                null,
                "PENDING_CASHIER",
                null,
                "Pendiente de confirmacion fisica en caja"
        );
    }

    @Override
    public String getNombre() {
        return "CASH";
    }
}
