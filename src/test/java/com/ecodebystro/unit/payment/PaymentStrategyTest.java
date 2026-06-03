package com.ecodebystro.unit.payment;

import com.ecodebystro.application.mapper.PedidoMapper;
import com.ecodebystro.application.service.NotificationBroker;
import com.ecodebystro.domain.enums.OrderStatus;
import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.payment.strategy.PaymentResult;
import com.ecodebystro.domain.repository.PagoRepository;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.infrastructure.payment.CashPaymentStrategy;
import com.ecodebystro.infrastructure.payment.WompiDigitalStrategy;
import com.ecodebystro.infrastructure.payment.wompi.WompiClient;
import com.ecodebystro.presentation.dto.response.PedidoResponseDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessageSendingOperations;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentStrategyTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private PedidoMapper pedidoMapper;

    @Mock
    private SimpMessageSendingOperations messagingTemplate;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PagoRepository pagoRepository;

    private NotificationBroker notificationBroker;
    private WompiClient wompiClient;

    private CashPaymentStrategy cashPaymentStrategy;
    private WompiDigitalStrategy wompiDigitalStrategy;

    private Pedido pedido;
    private Comensal comensal;

    @BeforeEach
    void setUp() {
        // Instantiate real objects instead of mocking them to avoid Java 25 Mockito class-mocking agent limitations
        notificationBroker = new NotificationBroker(messagingTemplate, usuarioRepository, pagoRepository);
        wompiClient = new WompiClient("", "test_pub_key", "");

        cashPaymentStrategy = new CashPaymentStrategy(pedidoRepository, pedidoMapper, notificationBroker);
        wompiDigitalStrategy = new WompiDigitalStrategy(wompiClient, pedidoRepository);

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
    void testCashPaymentStrategyTransitionsToWaitingCashier() {
        when(pedidoRepository.findById(42L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PedidoResponseDTO responseDTO = new PedidoResponseDTO();
        responseDTO.setId(42L);
        responseDTO.setIdMesa("MESA-1");
        responseDTO.setEstado(OrderStatus.WAITING_CASHIER);
        when(pedidoMapper.toResponseDTO(any(Pedido.class))).thenReturn(responseDTO);

        PaymentResult result = cashPaymentStrategy.procesarPago(42L, 150000.0, new HashMap<>());

        assertFalse(result.exitoso());
        assertEquals("PENDING_CASHIER", result.estado());
        assertNull(result.urlRedireccion());
        assertEquals(OrderStatus.WAITING_CASHIER, pedido.getEstado());

        verify(pedidoRepository, times(1)).save(pedido);
        verify(messagingTemplate, times(1)).convertAndSend(eq("/topic/cajero"), any(Object.class));
    }

    @Test
    void testWompiDigitalStrategyCreatesTransactionSuccessfully() {
        when(pedidoRepository.findById(42L)).thenReturn(Optional.of(pedido));

        Map<String, String> params = new HashMap<>();
        params.put("redirect_url", "https://app.bystro.com/checkout");

        PaymentResult result = wompiDigitalStrategy.procesarPago(42L, 150000.0, params);

        assertTrue(result.exitoso());
        assertNotNull(result.transaccionId());
        assertTrue(result.transaccionId().startsWith("MOCK-"));
        assertEquals("PENDING", result.estado());
        assertTrue(result.urlRedireccion().contains("amount_in_cents=15000000"));
        assertTrue(result.urlRedireccion().contains("reference=PEDIDO-42-"));
    }
}
