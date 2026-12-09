package com.course.booking.report;

import java.time.LocalDateTime;

/** Готовий PDF разом із метаданими; fromStore показує, чи документ узято зі сховища, а не згенеровано знову. */
public record DocumentResult(byte[] content, String fileName, String sha256, boolean fromStore, LocalDateTime createdAt) {
}
