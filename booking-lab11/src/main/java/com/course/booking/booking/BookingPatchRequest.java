package com.course.booking.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Body for a partial booking update; null fields are left unchanged")
public record BookingPatchRequest(
        @Schema(description = "Move the booking to this room", example = "10") Long roomId,
        @Schema(description = "Change the customer", example = "5") Long customerId,
        @Schema(description = "New start time", example = "2026-12-10T10:00:00") LocalDateTime startTime,
        @Schema(description = "New end time", example = "2026-12-10T12:00:00") LocalDateTime endTime,
        @Schema(description = "New status") BookingStatus status) {
}
