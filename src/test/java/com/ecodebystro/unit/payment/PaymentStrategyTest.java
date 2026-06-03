package com.ecodebystro.unit.payment;

import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.payment.strategy.PaymentResult;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.infrastructure.payment.CashPaymentStrategy;
import com.ecodebystro.infrastructure.payment.WompiDigitalStrategy;
import com.ecodebystro.infrastructure.payment.wompi.WompiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentStrategyTest {

    @Mock
    private PedidoRepository pedidoRepository;

    private CashPaymentStrategy cashPaymentStrategy;
    private WompiDigitalStrategy wompiDigitalStrategy;

    private Pedido pedido;
    private Comensal comensal;

    @BeforeEach
    void setUp() {
        cashPaymentStrategy = new CashPaymentStrategy();
        wompiDigitalStrategy = new WompiDigitalStrategy(new WompiClient("", "test_pub_key", ""), pedidoRepository);

        comensal = new Comensal();
        comensal.setId(10L);
        comensal.setEmail("cliente@bystro.com");

        pedido = new Pedido();
        pedido.setId(42L);
        pedido.setTotal(150000.0);
        pedido.setComensal(comensal);
        pedido.setEstado(OrderStatus.PENDING_PAYMENT);
    }

    @Test
    void testCashPaymentStrategyReturnsPendingCashier() {
        PaymentResult result = cashPaymentStrategy.procesarPago(42L, 150000.0, new HashMap<>());

        assertFalse(result.exitoso());
        assertEquals("PENDING_CASHIER", result.estado());
        assertNull(result.urlRedireccion());
        assertEquals(OrderStatus.PENDING_PAYMENT, pedido.getEstado());
        verifyNoInteractions(pedidoRepository);
    }

    @Test
    void testWompiDigitalStrategyCreatesTransactionSuccessfully() {
        when(pedidoRepository.findById(42L)).thenReturn(Optional.of(pedido));

        Map<String, String> params = new HashMap<>();
        params.put("redirect_url", "https://app.bystro.com/checkout");

        PaymentResult result = wompiDigitalStrategy.procesarPago(42L, 150000.0, params);

        assertTrue(result.exitoso());
        assertNotNull(result.transaccionId());
        assertTrue(result.transaccionId().startsWith("PEDIDO-42-"));
        assertEquals("PENDING", result.estado());
        assertTrue(result.urlRedireccion().contains("amount_in_cents=15000000"));
        assertTrue(result.urlRedireccion().contains("reference=PEDIDO-42-"));
    }
}
