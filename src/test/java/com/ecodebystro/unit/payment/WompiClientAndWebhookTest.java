package com.ecodebystro.unit.payment;

import com.ecodebystro.application.service.PagoService;
import com.ecodebystro.infrastructure.payment.wompi.dto.WompiWebhookEvent;
import com.ecodebystro.presentation.controller.WebhookController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class WompiClientAndWebhookTest {

    private StubPagoService stubPagoService;
    private WebhookController webhookController;
    private String eventsKey = "test_events_key_123456";

    @BeforeEach
    void setUp() {
        stubPagoService = new StubPagoService();
        webhookController = new WebhookController(stubPagoService);
        ReflectionTestUtils.setField(webhookController, "eventsKey", eventsKey);
    }

    @Test
    void testWebhookValidSignatureApprovedStatus() throws Exception {
        String transactionId = "tx-999";
        String status = "APPROVED";
        long amountInCents = 2500000;
        long timestamp = 1600000000L;

        // Formula: SHA256(transaction.id + transaction.status + transaction.amount_in_cents + timestamp + events_key)
        String concat = transactionId + status + amountInCents + timestamp + eventsKey;
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hashBytes = digest.digest(concat.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : hashBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        String validChecksum = hexString.toString();

        WompiWebhookEvent.WebhookTransaction trans = WompiWebhookEvent.WebhookTransaction.builder()
                .id(transactionId)
                .status(status)
                .amountInCents(amountInCents)
                .reference("PEDIDO-42")
                .currency("COP")
                .build();

        WompiWebhookEvent.WebhookData data = WompiWebhookEvent.WebhookData.builder()
                .transaction(trans)
                .build();

        WompiWebhookEvent.WebhookSignature signature = WompiWebhookEvent.WebhookSignature.builder()
                .checksum(validChecksum)
                .properties(new String[]{"transaction.id", "transaction.status", "transaction.amount_in_cents", "transaction.created_at"})
                .build();

        WompiWebhookEvent event = WompiWebhookEvent.builder()
                .event("transaction.updated")
                .data(data)
                .timestamp(timestamp)
                .signature(signature)
                .build();

        ResponseEntity<String> response = webhookController.recibirNotificacion(event, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Evento procesado correctamente", response.getBody());
        assertEquals(1, stubPagoService.callCount);
        assertEquals(transactionId, stubPagoService.lastTransId);
        assertTrue(stubPagoService.lastExitoso);
    }

    @Test
    void testWebhookInvalidSignatureReturnsBadRequest() {
        WompiWebhookEvent.WebhookTransaction trans = WompiWebhookEvent.WebhookTransaction.builder()
                .id("tx-999")
                .status("APPROVED")
                .amountInCents(2500000L)
                .build();

        WompiWebhookEvent.WebhookData data = WompiWebhookEvent.WebhookData.builder()
                .transaction(trans)
                .build();

        WompiWebhookEvent.WebhookSignature signature = WompiWebhookEvent.WebhookSignature.builder()
                .checksum("wrong_signature_checksum")
                .build();

        WompiWebhookEvent event = WompiWebhookEvent.builder()
                .event("transaction.updated")
                .data(data)
                .timestamp(1600000000L)
                .signature(signature)
                .build();

        ResponseEntity<String> response = webhookController.recibirNotificacion(event, null);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Firma del webhook invalida", response.getBody());
        assertEquals(0, stubPagoService.callCount);
    }

    @Test
    void testWebhookDeclinedStatus() throws Exception {
        String transactionId = "tx-888";
        String status = "DECLINED";
        long amountInCents = 100000;
        long timestamp = 1700000000L;

        String concat = transactionId + status + amountInCents + timestamp + eventsKey;
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hashBytes = digest.digest(concat.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : hashBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        String validChecksum = hexString.toString();

        WompiWebhookEvent.WebhookTransaction trans = WompiWebhookEvent.WebhookTransaction.builder()
                .id(transactionId)
                .status(status)
                .amountInCents(amountInCents)
                .build();

        WompiWebhookEvent.WebhookData data = WompiWebhookEvent.WebhookData.builder()
                .transaction(trans)
                .build();

        WompiWebhookEvent.WebhookSignature signature = WompiWebhookEvent.WebhookSignature.builder()
                .checksum(validChecksum)
                .build();

        WompiWebhookEvent event = WompiWebhookEvent.builder()
                .event("transaction.updated")
                .data(data)
                .timestamp(timestamp)
                .signature(signature)
                .build();

        ResponseEntity<String> response = webhookController.recibirNotificacion(event, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, stubPagoService.callCount);
        assertEquals(transactionId, stubPagoService.lastTransId);
        assertEquals(false, stubPagoService.lastExitoso);
    }

    private static class StubPagoService extends PagoService {
        String lastTransId;
        Boolean lastExitoso;
        int callCount = 0;

        public StubPagoService() {
            super(null, null, null, null, null, null, null, null);
        }

        @Override
        public void confirmarPagoDigital(String transaccionExternaId, boolean exitoso) {
            this.lastTransId = transaccionExternaId;
            this.lastExitoso = exitoso;
            this.callCount++;
        }
    }
}
