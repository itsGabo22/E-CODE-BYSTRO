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
public class WompiTransactionResponse {

    private WompiData data;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WompiData {
        private String id;
        private String status;

        @JsonProperty("amount_in_cents")
        private Long amountInCents;

        private String reference;

        @JsonProperty("payment_link")
        private String paymentLink;
    }
}
