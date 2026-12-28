package com.unicine.transfer.dto.request;

/**
 * Filtros opcionales del listado de cupones.
 */
public record CuponFiltro(
        String criterio,
        Double min,
        Double max) {
}
