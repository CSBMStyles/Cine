package com.unicine.transfer.dto.request;

/**
 * Filtros opcionales del listado de comentarios.
 */
public record ComentarioFiltro(
        Integer pelicula,
        Integer cliente) {
}
