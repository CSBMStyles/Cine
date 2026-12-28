package com.unicine.service.factus.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO externo de impuesto de una linea de Factus.
 *
 * <p>Un impuesto excluido envia solo {@code is_excluded: true}; un impuesto
 * normal envia {@code code} y {@code rate}.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FactusTax(
        @JsonProperty("code") String code,
        @JsonProperty("rate") String rate,
        @JsonProperty("is_excluded") Boolean isExcluded) {
}
