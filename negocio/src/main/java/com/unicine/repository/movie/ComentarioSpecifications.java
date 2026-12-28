package com.unicine.repository.movie;

import org.springframework.data.jpa.domain.Specification;

import com.unicine.entity.movie.Comentario;

/**
 * Predicados reutilizables para el listado de comentarios.
 */
public final class ComentarioSpecifications {

    private ComentarioSpecifications() {
    }

    public static Specification<Comentario> pelicula(Integer codigo) {
        return (root, query, cb) -> {
            if (codigo == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("pelicula").get("codigo"), codigo);
        };
    }

    public static Specification<Comentario> cliente(Integer cedula) {
        return (root, query, cb) -> {
            if (cedula == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("cliente").get("cedula"), cedula);
        };
    }
}
