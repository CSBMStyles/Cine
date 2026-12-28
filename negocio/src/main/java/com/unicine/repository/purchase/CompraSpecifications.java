package com.unicine.repository.purchase;

import org.springframework.data.jpa.domain.Specification;

import com.unicine.entity.purchase.Compra;

/**
 * Predicados reutilizables para el historial de compras.
 */
public final class CompraSpecifications {

    private CompraSpecifications() {
    }

    public static Specification<Compra> cliente(Integer cedula) {
        return (root, query, cb) -> {
            if (cedula == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("cliente").get("cedula"), cedula);
        };
    }
}
