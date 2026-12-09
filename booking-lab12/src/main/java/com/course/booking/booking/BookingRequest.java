package com.course.booking.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Schema(description = "Body to create or fully replace a booking")
public record BookingRequest(
        @Schema(description = "Identifier of an existing room", example = "10") @NotNull Long roomId,
        @Schema(description = "Identifier of an existing customer", example = "5") @NotNull Long customerId,
        @Schema(description = "Start of the booking", example = "2026-12-10T10:00:00") @NotNull LocalDateTime startTime,
        @Schema(description = "End of the booking, must be after startTime", example = "2026-12-10T12:00:00") @NotNull LocalDateTime endTime,
        @Schema(description = "Optional status, PENDING when omitted") BookingStatus status) {
}
