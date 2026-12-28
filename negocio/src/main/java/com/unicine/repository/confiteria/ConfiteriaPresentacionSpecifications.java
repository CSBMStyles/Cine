package com.unicine.repository.confiteria;

import org.springframework.data.jpa.domain.Specification;

import com.unicine.entity.confiteria.ConfiteriaPresentacion;

/**
 * Predicados reutilizables para presentaciones de confiteria.
 */
public final class ConfiteriaPresentacionSpecifications {

    private ConfiteriaPresentacionSpecifications() {
    }

    public static Specification<ConfiteriaPresentacion> confiteria(Integer codigo) {
        return (root, query, cb) -> {
            if (codigo == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("confiteria").get("codigo"), codigo);
        };
    }
}
