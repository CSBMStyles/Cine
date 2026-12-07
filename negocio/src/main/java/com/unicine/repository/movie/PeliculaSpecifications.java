package com.unicine.repository.movie;

import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.unicine.entity.movie.Pelicula;
import com.unicine.entity.movie.PeliculaDisposicion;
import com.unicine.enums.movie.GeneroPelicula;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

/**
 * Predicados reutilizables para el catalogo de peliculas.
 *
 * <p>Cada metodo devuelve una especificacion vacia cuando el filtro es nulo;
 * asi se pueden componer sin ramas en el servicio.</p>
 */
public final class PeliculaSpecifications {

    private PeliculaSpecifications() {
    }

    public static Specification<Pelicula> nombre(String nombre) {
        return (root, query, cb) -> {
            if (nombre == null || nombre.isBlank()) {
                return cb.conjunction();
            }
            return cb.like(cb.lower(root.get("nombre")),
                    "%" + nombre.trim().toLowerCase(Locale.ROOT) + "%");
        };
    }

    public static Specification<Pelicula> genero(GeneroPelicula genero) {
        return (root, query, cb) -> {
            if (genero == null) {
                return cb.conjunction();
            }
            Subquery<Integer> subquery = query.subquery(Integer.class);
            Root<Pelicula> correlacionada = subquery.correlate(root);
            Join<Pelicula, GeneroPelicula> generos = correlacionada.join("generos", JoinType.INNER);
            subquery.select(cb.literal(1)).where(cb.equal(generos, genero));
            return cb.exists(subquery);
        };
    }

    public static Specification<Pelicula> ciudad(Integer codigoCiudad) {
        return (root, query, cb) -> {
            if (codigoCiudad == null) {
                return cb.conjunction();
            }
            Subquery<Integer> subquery = query.subquery(Integer.class);
            Root<PeliculaDisposicion> disposicion = subquery.from(PeliculaDisposicion.class);
            subquery.select(disposicion.get("pelicula").get("codigo").as(Integer.class))
                    .where(cb.equal(disposicion.get("ciudad").get("codigo"), codigoCiudad));
            return root.get("codigo").in(subquery);
        };
    }

    public static Specification<Pelicula> restriccionEdad(Integer edadMaxima) {
        return (root, query, cb) -> {
            if (edadMaxima == null) {
                return cb.conjunction();
            }
            return cb.or(
                    cb.isNull(root.get("restriccionEdad")),
                    cb.lessThanOrEqualTo(root.get("restriccionEdad"), edadMaxima));
        };
    }
}
