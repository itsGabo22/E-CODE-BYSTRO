package com.ecodebystro.infrastructure.payment.wompi;

import com.ecodebystro.domain.exception.PaymentException;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiPaymentLinkRequest;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiPaymentLinkResponse;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiTransactionRequest;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiTransactionResponse;

import java.util.Map;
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

        String url = baseUrl + "/payment_links";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(privateKey);

        WompiPaymentLinkRequest linkRequest = WompiPaymentLinkRequest.builder()
                .name("Pedido " + request.getReference())
                .description("Pago pedido " + request.getReference())
                .singleUse(true)
                .collectShipping(false)
                .amountInCents(request.getAmountInCents())
                .currency(request.getCurrency())
                .customerData(Map.of("email", request.getCustomerEmail()))
                .redirectUrl(request.getRedirectUrl())
                .build();

        HttpEntity<WompiPaymentLinkRequest> entity = new HttpEntity<>(linkRequest, headers);

        try {
            log.info("Creando payment link en Wompi para referencia: {}", request.getReference());
            ResponseEntity<WompiPaymentLinkResponse> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, WompiPaymentLinkResponse.class
            );
            return mapPaymentLinkToTransactionResponse(request, response.getBody());
        } catch (HttpStatusCodeException ex) {
            log.error("Error en Wompi API al crear transaccion: {} - {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new PaymentException("Error al procesar el pago digital en Wompi: " + ex.getResponseBodyAsString());
        } catch (Exception ex) {
            log.error("Fallo de conexion con Wompi al crear transaccion: {}",
                    ex.getMessage());
            throw new PaymentException(
                    "No fue posible conectar con la pasarela de pagos. " +
                    "Intenta nuevamente.");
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
            log.warn("MODO SANDBOX: Wompi private key no configurada. " +
                     "Simulando consulta para ID: {}. NO usar en produccion.",
                     transactionId);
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
            log.error("Fallo de conexion con Wompi al consultar transaccion {}: {}",
                    transactionId, ex.getMessage());
            throw new PaymentException(
                    "No fue posible consultar el estado del pago. " +
                    "Intenta nuevamente.");
        }
    }

    private WompiTransactionResponse mapPaymentLinkToTransactionResponse(
            WompiTransactionRequest request,
            WompiPaymentLinkResponse linkResponse) {
        if (linkResponse == null || linkResponse.getData() == null || linkResponse.getData().getId() == null) {
            throw new PaymentException("No se pudo crear el enlace de pago en Wompi");
        }
        String linkId = linkResponse.getData().getId();
        String checkoutUrl = "https://checkout.wompi.co/l/" + linkId;

        WompiTransactionResponse.WompiData data = WompiTransactionResponse.WompiData.builder()
                .id(request.getReference())
                .status("PENDING")
                .amountInCents(request.getAmountInCents())
                .reference(request.getReference())
                .paymentLink(checkoutUrl)
                .build();

        return WompiTransactionResponse.builder().data(data).build();
    }

    private WompiTransactionResponse simularRespuesta(String reference, Long amountInCents) {
        String mockId = "MOCK-" + System.currentTimeMillis();
        String mockLink = "https://checkout.wompi.co/p/?public-key=" + publicKey 
                + "&currency=COP&amount_in_cents=" + amountInCents 
                + "&reference=" + reference;
        
        WompiTransactionResponse.WompiData data = WompiTransactionResponse.WompiData.builder()
                .id(reference)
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
