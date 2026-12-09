package com.course.booking.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Booking as returned by the API")
public record BookingDto(
        @Schema(description = "Booking identifier", example = "100") Long id,
        @Schema(description = "Booked room", example = "10") Long roomId,
        @Schema(description = "Customer who booked", example = "5") Long customerId,
        @Schema(description = "Start of the booking", example = "2026-12-10T10:00:00") LocalDateTime startTime,
        @Schema(description = "End of the booking, after startTime", example = "2026-12-10T12:00:00") LocalDateTime endTime,
        @Schema(description = "Booking status") BookingStatus status) {
}
