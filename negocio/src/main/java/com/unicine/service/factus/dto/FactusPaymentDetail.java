package com.unicine.service.factus.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO externo del detalle de pago de Factus.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FactusPaymentDetail(
        @JsonProperty("payment_form") String paymentForm,
        @JsonProperty("payment_method_code") String paymentMethodCode,
        @JsonProperty("amount") String amount) {
}
