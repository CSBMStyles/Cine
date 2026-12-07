package com.unicine.util.pagination;

import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;

/**
 * Envelope de paginación de la API.
 *
 * <p>{@code page} es base cero. {@code sort} refleja el orden aplicado y usa
 * {@code asc}/{@code desc} en minúsculas para el cliente.</p>
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last,
        List<SortOrder> sort) {

    public PageResponse {
        content = content == null ? List.of() : List.copyOf(content);
        sort = sort == null ? List.of() : List.copyOf(sort);
    }

    public static <T> PageResponse<T> from(Page<T> page) {
        List<SortOrder> orders = page.getSort().stream()
                .map(order -> new SortOrder(
                        order.getProperty(),
                        order.getDirection().name().toLowerCase(Locale.ROOT)))
                .toList();

        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast(),
                orders);
    }

    public record SortOrder(String property, String direction) {
    }
}
