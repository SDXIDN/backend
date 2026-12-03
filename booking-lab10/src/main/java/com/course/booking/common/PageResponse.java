package com.course.booking.common;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Стабільна JSON-обгортка сторінки (замість прямої серіалізації PageImpl, чия структура не є контрактом API).
 */
@Schema(description = "One page of results")
public record PageResponse<T>(
        @Schema(description = "Items of the requested page") List<T> content,
        @Schema(description = "Zero-based page index", example = "0") int page,
        @Schema(description = "Requested page size", example = "20") int size,
        @Schema(description = "Total number of items in all pages", example = "50000") long totalElements,
        @Schema(description = "Total number of pages", example = "2500") int totalPages,
        @Schema(description = "Whether another page follows", example = "true") boolean hasNext) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.hasNext());
    }
}
