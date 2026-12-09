package com.course.booking.common;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "Error body returned for every failed request")
public record ApiError(
        @Schema(description = "HTTP status code", example = "404") int status,
        @Schema(description = "HTTP reason phrase", example = "Not Found") String error,
        @Schema(description = "Human-readable explanation", example = "Venue not found with id: 99") String message,
        @Schema(description = "When the error happened (UTC)", example = "2026-12-02T11:30:00Z") Instant timestamp) {

    public static ApiError of(int status, String error, String message) {
        return new ApiError(status, error, message, Instant.now());
    }
}
