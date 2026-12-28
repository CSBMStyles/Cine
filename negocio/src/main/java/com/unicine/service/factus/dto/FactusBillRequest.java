package com.unicine.service.factus.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO externo del payload de factura electronica de Factus.
 *
 * <p>Mantiene el contrato JSON de la API v2 separado de las entidades JPA y
 * de los DTOs publicos de UniCine.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FactusBillRequest(
        @JsonProperty("reference_code") String referenceCode,
        @JsonProperty("document") String document,
        @JsonProperty("numbering_range_id") Integer numberingRangeId,
        @JsonProperty("operation_type") String operationType,
        @JsonProperty("send_email") Boolean sendEmail,
        @JsonProperty("customer") FactusCustomer customer,
        @JsonProperty("items") List<FactusItem> items,
        @JsonProperty("payment_details") List<FactusPaymentDetail> paymentDetails) {
}
