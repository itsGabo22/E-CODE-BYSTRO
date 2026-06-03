package com.ecodebystro.unit.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.ecodebystro.domain.payment.strategy.PaymentResult;
import com.ecodebystro.infrastructure.payment.CashPaymentStrategy;
import org.junit.jupiter.api.Test;

class CashStrategyTest {

    private final CashPaymentStrategy cashPaymentStrategy = new CashPaymentStrategy();

    @Test
    void testProcesarPagoCashRetornaPendienteCajero() {
        PaymentResult result = cashPaymentStrategy.procesarPago(42L, 15000.0, null);

        assertFalse(result.exitoso());
        assertNull(result.transaccionId());
        assertEquals("PENDING_CASHIER", result.estado());
        assertEquals("Pendiente de confirmacion fisica en caja", result.mensajeError());
    }

    @Test
    void testGetNombre() {
        assertEquals("CASH", cashPaymentStrategy.getNombre());
    }
}
