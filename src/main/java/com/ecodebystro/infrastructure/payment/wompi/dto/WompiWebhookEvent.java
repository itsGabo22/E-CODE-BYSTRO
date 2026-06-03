package com.ecodebystro.infrastructure.payment.wompi.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class WompiWebhookEvent {

    private String event;
    private WebhookData data;

    @JsonProperty("sent_at")
    private String sentAt;

    private Long timestamp;
    private WebhookSignature signature;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WebhookData {
        private WebhookTransaction transaction;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WebhookTransaction {
        private String id;

        @JsonProperty("amount_in_cents")
        private Long amountInCents;

        private String reference;
        private String status;
        private String currency;

        @JsonProperty("payment_method_type")
        private String paymentMethodType;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WebhookSignature {
        private String checksum;
        private String[] properties;
    }
}
