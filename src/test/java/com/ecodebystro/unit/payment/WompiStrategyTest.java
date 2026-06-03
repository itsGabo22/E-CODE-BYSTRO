package com.ecodebystro.unit.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.payment.strategy.PaymentResult;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.infrastructure.payment.WompiDigitalStrategy;
import com.ecodebystro.infrastructure.payment.wompi.WompiClient;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiTransactionRequest;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiTransactionResponse;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WompiStrategyTest {

    @Mock
    private WompiClient wompiClient;

    @Mock
    private PedidoRepository pedidoRepository;

    @InjectMocks
    private WompiDigitalStrategy wompiDigitalStrategy;

    @Test
    void testProcesarPagoWompiDigitalExitoso() {
        // Arrange
        Long pedidoId = 42L;
        Double monto = 250.50; // $250.50 -> 25050 centavos

        Comensal comensal = Comensal.builder()
                .id(1L)
                .email("test@comensal.com")
                .build();

        Pedido pedido = Pedido.builder()
                .id(pedidoId)
                .total(monto)
                .comensal(comensal)
                .build();

        WompiTransactionResponse.WompiData data = new WompiTransactionResponse.WompiData();
        data.setId("tx-wompi-123");
        data.setStatus("PENDING");
        data.setPaymentLink("https://wompi.co/checkout/tx-wompi-123");

        WompiTransactionResponse response = new WompiTransactionResponse();
        response.setData(data);

        when(pedidoRepository.findById(pedidoId)).thenReturn(Optional.of(pedido));
        when(wompiClient.crearTransaccion(any(WompiTransactionRequest.class))).thenReturn(response);

        Map<String, String> params = new HashMap<>();
        params.put("email", "override@comensal.com");
        params.put("redirect_url", "https://myfrontend.com/receipt");

        // Act
        PaymentResult result = wompiDigitalStrategy.procesarPago(pedidoId, monto, params);

        // Assert
        assertTrue(result.exitoso());
        assertEquals("tx-wompi-123", result.transaccionId());
        assertEquals("PENDING", result.estado());
        assertEquals("https://wompi.co/checkout/tx-wompi-123", result.urlRedireccion());

        verify(wompiClient).crearTransaccion(org.mockito.ArgumentMatchers.argThat(req -> 
            req.getAmountInCents() == 25050 &&
            "COP".equals(req.getCurrency()) &&
            "override@comensal.com".equals(req.getCustomerEmail()) &&
            "https://myfrontend.com/receipt".equals(req.getRedirectUrl()) &&
            req.getReference().startsWith("PEDIDO-42-")
        ));
    }

    @Test
    void testGetNombre() {
        assertEquals("WOMPI_DIGITAL", wompiDigitalStrategy.getNombre());
    }
}
