package com.unicine.util.pagination;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.unicine.exception.InvalidPaginationException;

/**
 * Construye un {@link Pageable} validado.
 *
 * <p>La lista blanca de campos evita que un cliente ordene por columnas
 * arbitrarias o provoque un {@code PropertyReferenceException}. Los alias
 * permiten exponer nombres de orden distintos a las propiedades de la entidad.</p>
 */
public final class PageableFactory {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 100;

    private PageableFactory() {
    }

    public static Pageable of(
            Integer page,
            Integer size,
            String sort,
            String direction,
            Set<String> allowedSortFields,
            String defaultSortField) {
        return of(page, size, sort, direction, allowedSortFields, defaultSortField, Sort.Direction.ASC);
    }

    public static Pageable of(
            Integer page,
            Integer size,
            String sort,
            String direction,
            Set<String> allowedSortFields,
            String defaultSortField,
            Sort.Direction defaultDirection) {
        Map<String, String> aliasMap = new LinkedHashMap<>();
        if (allowedSortFields != null) {
            allowedSortFields.forEach(field -> aliasMap.put(field, field));
        }
        return of(page, size, sort, direction, aliasMap, defaultSortField, defaultDirection);
    }

    public static Pageable of(
            Integer page,
            Integer size,
            String sort,
            String direction,
            Map<String, String> allowedSortFields,
            String defaultSortField,
            Sort.Direction defaultDirection) {

        int pageNumber = page == null ? DEFAULT_PAGE : page;
        int pageSize = size == null ? DEFAULT_SIZE : size;

        if (pageNumber < 0) {
            throw new InvalidPaginationException("page", "debe ser mayor o igual a 0");
        }
        if (pageSize < 1 || pageSize > MAX_SIZE) {
            throw new InvalidPaginationException("size", "debe estar entre 1 y " + MAX_SIZE);
        }

        String field = sort == null || sort.isBlank() ? defaultSortField : sort.trim();
        if (field == null || field.isBlank()) {
            return PageRequest.of(pageNumber, pageSize);
        }

        Map<String, String> allowed = allowedSortFields == null ? Map.of() : allowedSortFields;
        String property = allowed.get(field);
        if (property == null) {
            throw new InvalidPaginationException("sort", "campo no permitido: " + field);
        }

        return PageRequest.of(pageNumber, pageSize, Sort.by(parseDirection(direction, defaultDirection), property));
    }

    private static Sort.Direction parseDirection(String direction, Sort.Direction defaultDirection) {
        if (direction == null || direction.isBlank()) {
            return defaultDirection == null ? Sort.Direction.ASC : defaultDirection;
        }
        if ("asc".equalsIgnoreCase(direction)) {
            return Sort.Direction.ASC;
        }
        if ("desc".equalsIgnoreCase(direction)) {
            return Sort.Direction.DESC;
        }
        throw new InvalidPaginationException("direction", "debe ser asc o desc");
    }
}
