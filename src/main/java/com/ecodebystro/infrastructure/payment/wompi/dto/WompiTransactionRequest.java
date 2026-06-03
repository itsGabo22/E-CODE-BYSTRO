package com.ecodebystro.infrastructure.payment.wompi.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WompiTransactionRequest {

    @JsonProperty("amount_in_cents")
    private Long amountInCents;

    private String currency;

    @JsonProperty("customer_email")
    private String customerEmail;

    private String reference;

    @JsonProperty("redirect_url")
    private String redirectUrl;

    private String signature;
}
