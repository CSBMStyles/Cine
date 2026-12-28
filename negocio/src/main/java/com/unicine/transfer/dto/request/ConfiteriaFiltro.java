package com.unicine.transfer.dto.request;

import com.unicine.enums.confiteria.CategoriaConfiteria;

/**
 * Filtros opcionales del catalogo de confiteria.
 */
public record ConfiteriaFiltro(
        CategoriaConfiteria categoria,
        String nombre) {
}
