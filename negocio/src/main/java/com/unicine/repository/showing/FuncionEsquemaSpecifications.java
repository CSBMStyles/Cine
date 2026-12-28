package com.unicine.repository.showing;

import org.springframework.data.jpa.domain.Specification;

import com.unicine.entity.showing.FuncionEsquema;

/**
 * Predicados reutilizables para esquemas de funcion.
 */
public final class FuncionEsquemaSpecifications {

    private FuncionEsquemaSpecifications() {
    }

    public static Specification<FuncionEsquema> funcion(Integer codigo) {
        return (root, query, cb) -> {
            if (codigo == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("funcion").get("codigo"), codigo);
        };
    }
}
