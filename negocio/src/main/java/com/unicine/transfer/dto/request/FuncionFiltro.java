package com.unicine.transfer.dto.request;

import java.time.LocalDate;

/**
 * Filtros opcionales de la cartelera de funciones.
 */
public record FuncionFiltro(
        Integer pelicula,
        Integer sala,
        Integer ciudad,
        LocalDate fecha) {
}
