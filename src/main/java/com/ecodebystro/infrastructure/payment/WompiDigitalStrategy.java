package com.ecodebystro.infrastructure.payment;

import com.ecodebystro.domain.model.pedido.Pedido;
import com.ecodebystro.domain.payment.strategy.PaymentResult;
import com.ecodebystro.domain.payment.strategy.PaymentStrategy;
import com.ecodebystro.domain.repository.PedidoRepository;
import com.ecodebystro.domain.exception.ResourceNotFoundException;
import com.ecodebystro.infrastructure.payment.wompi.WompiClient;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiTransactionRequest;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiTransactionResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * Estrategia de pago digital utilizando la pasarela Wompi.
 */
@Slf4j
@Component("wompiDigitalStrategy")
@RequiredArgsConstructor
public class WompiDigitalStrategy implements PaymentStrategy {

    private final WompiClient wompiClient;
    private final PedidoRepository pedidoRepository;

    @Override
    public PaymentResult procesarPago(Long pedidoId, Double monto, Map<String, String> params) {
        log.info("Procesando pago digital con Wompi para el pedido ID: {}", pedidoId);
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con ID: " + pedidoId));

        String email = params != null ? params.get("email") : null;
        if (email == null || email.isBlank()) {
            email = pedido.getComensal().getEmail();
        }

        String redirectUrl = params != null ? params.get("redirect_url") : null;
        if (redirectUrl == null || redirectUrl.isBlank()) {
            redirectUrl = "http://localhost:8080/api/pedidos/" + pedidoId;
        }

        // Generamos una referencia unica para Wompi que incluya el ID del pedido
        String referenciaUnica = "PEDIDO-" + pedidoId + "-" + UUID.randomUUID().toString().substring(0, 8);
        long montoEnCentavos = Math.round(monto * 100);

        WompiTransactionRequest request = WompiTransactionRequest.builder()
                .amountInCents(montoEnCentavos)
                .currency("COP")
                .customerEmail(email)
                .reference(referenciaUnica)
                .redirectUrl(redirectUrl)
                .build();

        WompiTransactionResponse response = wompiClient.crearTransaccion(request);

        if (response != null && response.getData() != null) {
            WompiTransactionResponse.WompiData data = response.getData();
            String transaccionId = data.getReference() != null ? data.getReference() : data.getId();
            return new PaymentResult(
                    true,
                    transaccionId,
                    data.getStatus(),
                    data.getPaymentLink(),
                    null
            );
        }

        return new PaymentResult(false, null, "ERROR", null, "No se pudo obtener respuesta de Wompi");
    }

    @Override
    public String getNombre() {
        return "WOMPI_DIGITAL";
    }
}
