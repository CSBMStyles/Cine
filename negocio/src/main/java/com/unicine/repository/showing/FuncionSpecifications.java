package com.unicine.repository.showing;

import java.time.LocalDateTime;
import java.time.LocalDate;

import org.springframework.data.jpa.domain.Specification;

import com.unicine.entity.showing.Funcion;

import jakarta.persistence.criteria.Path;

/**
 * Predicados reutilizables para la cartelera de funciones.
 */
public final class FuncionSpecifications {

    private FuncionSpecifications() {
    }

    public static Specification<Funcion> pelicula(Integer codigo) {
        return (root, query, cb) -> {
            if (codigo == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("pelicula").get("codigo"), codigo);
        };
    }

    public static Specification<Funcion> sala(Integer codigo) {
        return (root, query, cb) -> {
            if (codigo == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("sala").get("codigo"), codigo);
        };
    }

    public static Specification<Funcion> ciudad(Integer codigo) {
        return (root, query, cb) -> {
            if (codigo == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("sala").get("teatro").get("ciudad").get("codigo"), codigo);
        };
    }

    public static Specification<Funcion> fecha(LocalDate fecha) {
        return (root, query, cb) -> {
            if (fecha == null) {
                return cb.conjunction();
            }
            Path<LocalDateTime> fechaInicio = root.get("horario").<LocalDateTime>get("fechaInicio");
            return cb.and(
                    cb.greaterThanOrEqualTo(fechaInicio, fecha.atStartOfDay()),
                    cb.lessThan(fechaInicio, fecha.plusDays(1).atStartOfDay()));
        };
    }
}
