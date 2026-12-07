package com.unicine.transfer.dto.request;

import com.unicine.enums.movie.GeneroPelicula;

/**
 * Filtros opcionales del catalogo de peliculas.
 */
public record PeliculaFiltro(
        String nombre,
        GeneroPelicula genero,
        Integer ciudad,
        Integer restriccionEdad) {
}
