package com.unicine.repository.purchase;

import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.unicine.entity.purchase.Cupon;

/**
 * Predicados reutilizables para el listado de cupones.
 */
public final class CuponSpecifications {

    private CuponSpecifications() {
    }

    public static Specification<Cupon> criterio(String criterio) {
        return (root, query, cb) -> {
            if (criterio == null || criterio.isBlank()) {
                return cb.conjunction();
            }
            return cb.like(cb.lower(root.get("criterio")),
                    "%" + criterio.trim().toLowerCase(Locale.ROOT) + "%");
        };
    }

    public static Specification<Cupon> descuentoMin(Double min) {
        return (root, query, cb) -> {
            if (min == null) {
                return cb.conjunction();
            }
            return cb.greaterThanOrEqualTo(root.get("descuento"), min);
        };
    }

    public static Specification<Cupon> descuentoMax(Double max) {
        return (root, query, cb) -> {
            if (max == null) {
                return cb.conjunction();
            }
            return cb.lessThanOrEqualTo(root.get("descuento"), max);
        };
    }
}
