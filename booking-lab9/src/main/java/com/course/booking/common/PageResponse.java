package com.course.booking.common;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Стабільна JSON-обгортка сторінки (замість прямої серіалізації PageImpl, чия структура не є контрактом API).
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages,
                              boolean hasNext) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.hasNext());
    }
}
