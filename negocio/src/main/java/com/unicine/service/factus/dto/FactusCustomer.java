package com.unicine.service.factus.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO externo del bloque customer de Factus.
 *
 * <p>Incluye los campos fiscales de persona natural y los campos necesarios
 * para persona juridica (NIT/razon social) aunque por ahora solo se mapee
 * persona natural; los campos nulos se omiten en el JSON.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FactusCustomer(
        @JsonProperty("identification_document_code") String identificationDocumentCode,
        @JsonProperty("identification") String identification,
        @JsonProperty("dv") String dv,
        @JsonProperty("legal_organization_code") String legalOrganizationCode,
        @JsonProperty("tribute_code") String tributeCode,
        @JsonProperty("responsibilities") List<String> responsibilities,
        @JsonProperty("company") String company,
        @JsonProperty("address") String address,
        @JsonProperty("municipality_code") String municipalityCode,
        @JsonProperty("names") String names,
        @JsonProperty("email") String email,
        @JsonProperty("phone") String phone,
        @JsonProperty("country_code") String countryCode) {
}
