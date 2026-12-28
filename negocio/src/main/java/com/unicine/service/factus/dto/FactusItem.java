package com.unicine.service.factus.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO externo de una linea de factura de Factus.
 *
 * <p>Los importes y cantidades se serializan como texto con dos decimales
 * para respetar el contrato de Factus.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FactusItem(
        @JsonProperty("code_reference") String codeReference,
        @JsonProperty("name") String name,
        @JsonProperty("quantity") String quantity,
        @JsonProperty("price") String price,
        @JsonProperty("discount_amount") String discountAmount,
        @JsonProperty("unit_measure_code") String unitMeasureCode,
        @JsonProperty("standard_code") String standardCode,
        @JsonProperty("taxes") List<FactusTax> taxes) {
}
