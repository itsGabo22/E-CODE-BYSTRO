package com.ecodebystro.presentation.controller;

import com.ecodebystro.application.service.PagoService;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiWebhookEvent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Controlador de recepcion de webhooks de Wompi.
 */
@Slf4j
@RestController
@RequestMapping("/webhooks/wompi")
@RequiredArgsConstructor
@Tag(name = "Webhooks", description = "Endpoints publicos para integraciones de terceros (Wompi)")
public class WebhookController {

    private final PagoService pagoService;

    @Value("${wompi.events-key:}")
    private String eventsKey;

    /**
     * Procesa la notificacion asincrona de Wompi.
     *
     * @param event payload del evento de Wompi
     * @param headerChecksum firma digital enviada en cabecera
     * @return respuesta HTTP 200 OK o 400 Bad Request
     */
    @Operation(summary = "Webhook de Wompi", description = "Endpoint publico para recibir cambios de estado de transacciones")
    @PostMapping
    public ResponseEntity<String> recibirNotificacion(
            @RequestBody WompiWebhookEvent event,
            @RequestHeader(value = "X-Event-Checksum", required = false) String headerChecksum) {

        log.info("Recibido webhook de Wompi. Evento: {}", event.getEvent());

        // Validar firma del webhook
        if (!validarFirma(event, headerChecksum)) {
            log.error("Firma del webhook invalida");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Firma del webhook invalida");
        }

        // Solo procesamos eventos de transaccion actualizada
        if ("transaction.updated".equals(event.getEvent())) {
            var transaction = event.getData().getTransaction();
            String transId = transaction.getId();
            String status = transaction.getStatus();

            log.info("Procesando transaccion {} con estado {}", transId, status);

            String lookupId = resolvePagoLookupId(transId, transaction.getReference());

            if ("APPROVED".equalsIgnoreCase(status)) {
                pagoService.confirmarPagoDigital(lookupId, true);
            } else if ("DECLINED".equalsIgnoreCase(status) 
                    || "VOIDED".equalsIgnoreCase(status) 
                    || "ERROR".equalsIgnoreCase(status)) {
                pagoService.confirmarPagoDigital(lookupId, false);
            } else {
                log.info("Transaccion {} en estado no confirmable: {}", transId, status);
            }
        } else {
            log.warn("Evento Wompi no soportado: {}", event.getEvent());
        }

        return ResponseEntity.ok("Evento procesado correctamente");
    }

    /**
     * Resuelve el identificador con el que se registro el pago (referencia PEDIDO-* o ID Wompi).
     */
    private String resolvePagoLookupId(String transaccionId, String reference) {
        if (reference != null && reference.startsWith("PEDIDO-")) {
            return reference;
        }
        return transaccionId;
    }

    /**
     * Valida la firma del evento usando el checksum y la clave de eventos configurada.
     */
    private boolean validarFirma(WompiWebhookEvent event, String headerChecksum) {
        if (eventsKey == null || eventsKey.isBlank()) {
            log.warn("Wompi events-key no configurada en la aplicacion. Omision de validacion de firma (bypass).");
            return true;
        }

        String checksum = null;
        if (event.getSignature() != null) {
            checksum = event.getSignature().getChecksum();
        }
        if (checksum == null) {
            checksum = headerChecksum;
        }

        if (checksum == null || checksum.isBlank()) {
            log.error("No se encontro checksum en la peticion (signature.checksum o X-Event-Checksum)");
            return false;
        }

        try {
            var trans = event.getData().getTransaction();
            // Formula: SHA256(transaction.id + transaction.status + transaction.amount_in_cents + timestamp + events_key)
            String concat = trans.getId() + trans.getStatus() + trans.getAmountInCents() + event.getTimestamp() + eventsKey;

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(concat.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            String computedChecksum = hexString.toString();
            return computedChecksum.equalsIgnoreCase(checksum);
        } catch (Exception ex) {
            log.error("Error al validar la firma de Wompi", ex);
            return false;
        }
    }
}
