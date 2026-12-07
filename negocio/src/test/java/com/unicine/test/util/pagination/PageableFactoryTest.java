package com.unicine.test.util.pagination;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.unicine.exception.InvalidPaginationException;
import com.unicine.util.pagination.PageableFactory;

class PageableFactoryTest {

    private static final Set<String> CAMPOS = Set.of("codigo", "nombre");

    @Test
    void aplicaValoresPorDefecto() {
        Pageable pageable = PageableFactory.of(null, null, null, null, CAMPOS, "codigo");

        assertEquals(0, pageable.getPageNumber());
        assertEquals(10, pageable.getPageSize());
        assertEquals(Sort.Direction.ASC, pageable.getSort().getOrderFor("codigo").getDirection());
    }

    @Test
    void aplicaOrdenDescendente() {
        Pageable pageable = PageableFactory.of(1, 25, "nombre", "desc", CAMPOS, "codigo");

        assertEquals(1, pageable.getPageNumber());
        assertEquals(25, pageable.getPageSize());
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("nombre").getDirection());
    }

    @Test
    void rechazaCampoNoPermitido() {
        InvalidPaginationException ex = assertThrows(InvalidPaginationException.class,
                () -> PageableFactory.of(0, 10, "password", "asc", CAMPOS, "codigo"));

        assertEquals("sort", ex.getField());
    }

    @Test
    void rechazaPageNegativa() {
        InvalidPaginationException ex = assertThrows(InvalidPaginationException.class,
                () -> PageableFactory.of(-1, 10, null, null, CAMPOS, "codigo"));

        assertEquals("page", ex.getField());
    }

    @Test
    void rechazaSizeFueraDeRango() {
        InvalidPaginationException ex = assertThrows(InvalidPaginationException.class,
                () -> PageableFactory.of(0, 101, null, null, CAMPOS, "codigo"));

        assertEquals("size", ex.getField());
    }

    @Test
    void rechazaDireccionInvalida() {
        InvalidPaginationException ex = assertThrows(InvalidPaginationException.class,
                () -> PageableFactory.of(0, 10, "codigo", "sideways", CAMPOS, "codigo"));

        assertEquals("direction", ex.getField());
    }
}
