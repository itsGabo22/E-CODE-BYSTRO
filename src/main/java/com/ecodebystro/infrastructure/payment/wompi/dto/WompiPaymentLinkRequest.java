package com.ecodebystro.infrastructure.payment.wompi.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WompiPaymentLinkRequest {

    private String name;
    private String description;

    @JsonProperty("single_use")
    private Boolean singleUse;

    @JsonProperty("collect_shipping")
    private Boolean collectShipping;

    @JsonProperty("amount_in_cents")
    private Long amountInCents;

    private String currency;

    @JsonProperty("customer_data")
    private Map<String, String> customerData;

    @JsonProperty("redirect_url")
    private String redirectUrl;
}
