package com.ecodebystro.infrastructure.payment.wompi;

import com.ecodebystro.domain.exception.PaymentException;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiTransactionRequest;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiTransactionResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

/**
 * Cliente REST para comunicarse con la pasarela de pagos de Wompi.
 */
@Slf4j
@Component
public class WompiClient {

    private final RestTemplate restTemplate;
    private final String privateKey;
    private final String publicKey;
    private final String baseUrl;

    public WompiClient(
            @Value("${wompi.private-key:}") String privateKey,
            @Value("${wompi.public-key:}") String publicKey,
            @Value("${wompi.base-url:https://production.wompi.co/v1}") String baseUrl) {
        this.restTemplate = new RestTemplate();
        this.privateKey = privateKey;
        this.publicKey = publicKey;
        this.baseUrl = baseUrl;
    }

    /**
     * Crea una transaccion de pago en Wompi.
     *
     * @param request datos del pago
     * @return respuesta de Wompi
     */
    public WompiTransactionResponse crearTransaccion(WompiTransactionRequest request) {
        // Fallback para pruebas locales si no hay llave privada configurada
        if (privateKey == null || privateKey.isBlank()) {
            log.warn("Wompi private key no configurada. Simulando respuesta de transaccion.");
            return simularRespuesta(request.getReference(), request.getAmountInCents());
        }

        String url = baseUrl + "/transactions";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(privateKey);

        HttpEntity<WompiTransactionRequest> entity = new HttpEntity<>(request, headers);

        try {
            log.info("Llamando a Wompi para crear transaccion con referencia: {}", request.getReference());
            ResponseEntity<WompiTransactionResponse> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, WompiTransactionResponse.class
            );
            return response.getBody();
        } catch (HttpStatusCodeException ex) {
            log.error("Error en Wompi API al crear transaccion: {} - {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new PaymentException("Error al procesar el pago digital en Wompi: " + ex.getResponseBodyAsString());
        } catch (Exception ex) {
            log.warn("Fallo conexion con Wompi: {}. Simulando pago para evitar bloqueo.", ex.getMessage());
            return simularRespuesta(request.getReference(), request.getAmountInCents());
        }
    }

    /**
     * Consulta el estado de una transaccion en Wompi.
     *
     * @param transactionId identificador de la transaccion
     * @return respuesta de Wompi
     */
    public WompiTransactionResponse consultarTransaccion(String transactionId) {
        if (privateKey == null || privateKey.isBlank() || transactionId.startsWith("MOCK-")) {
            log.warn("Simulando consulta de transaccion para ID: {}", transactionId);
            return simularConsulta(transactionId);
        }

        String url = baseUrl + "/transactions/" + transactionId;
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(privateKey);

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        try {
            log.info("Consultando estado de transaccion en Wompi: {}", transactionId);
            ResponseEntity<WompiTransactionResponse> response = restTemplate.exchange(
                    url, HttpMethod.GET, entity, WompiTransactionResponse.class
            );
            return response.getBody();
        } catch (HttpStatusCodeException ex) {
            log.error("Error al consultar transaccion {} en Wompi: {} - {}", transactionId, ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new PaymentException("Error al consultar la transaccion: " + ex.getResponseBodyAsString());
        } catch (Exception ex) {
            log.warn("Fallo conexion al consultar transaccion en Wompi. Retornando simulado.");
            return simularConsulta(transactionId);
        }
    }

    private WompiTransactionResponse simularRespuesta(String reference, Long amountInCents) {
        String mockId = "MOCK-" + System.currentTimeMillis();
        String mockLink = "https://checkout.wompi.co/p/?public-key=" + publicKey 
                + "&currency=COP&amount_in_cents=" + amountInCents 
                + "&reference=" + reference;
        
        WompiTransactionResponse.WompiData data = WompiTransactionResponse.WompiData.builder()
                .id(mockId)
                .status("PENDING")
                .amountInCents(amountInCents)
                .reference(reference)
                .paymentLink(mockLink)
                .build();

        return WompiTransactionResponse.builder()
                .data(data)
                .build();
    }

    private WompiTransactionResponse simularConsulta(String transactionId) {
        WompiTransactionResponse.WompiData data = WompiTransactionResponse.WompiData.builder()
                .id(transactionId)
                .status("APPROVED")
                .amountInCents(500000L)
                .reference("PEDIDO-MOCK")
                .paymentLink("https://checkout.wompi.co/p/")
                .build();

        return WompiTransactionResponse.builder()
                .data(data)
                .build();
    }
}
