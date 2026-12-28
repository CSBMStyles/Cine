package com.unicine.repository.confiteria;

import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.unicine.entity.confiteria.Confiteria;
import com.unicine.enums.confiteria.CategoriaConfiteria;

/**
 * Predicados reutilizables para el catalogo de confiteria.
 */
public final class ConfiteriaSpecifications {

    private ConfiteriaSpecifications() {
    }

    public static Specification<Confiteria> categoria(CategoriaConfiteria categoria) {
        return (root, query, cb) -> {
            if (categoria == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("categoria"), categoria);
        };
    }

    public static Specification<Confiteria> nombre(String nombre) {
        return (root, query, cb) -> {
            if (nombre == null || nombre.isBlank()) {
                return cb.conjunction();
            }
            return cb.like(cb.lower(root.get("nombre")),
                    "%" + nombre.trim().toLowerCase(Locale.ROOT) + "%");
        };
    }
}
