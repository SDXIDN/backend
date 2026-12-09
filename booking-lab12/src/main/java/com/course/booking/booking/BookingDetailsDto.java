package com.course.booking.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Booking with room, venue and customer names")
public record BookingDetailsDto(
        @Schema(description = "Booking identifier", example = "100") Long id,
        @Schema(description = "Room identifier", example = "10") Long roomId,
        @Schema(description = "Room name", example = "Blue room") String roomName,
        @Schema(description = "Venue name", example = "Cowork Hub") String venueName,
        @Schema(description = "Customer identifier", example = "5") Long customerId,
        @Schema(description = "Customer full name", example = "Olena Shevchenko") String customerName,
        @Schema(description = "Start of the booking", example = "2026-12-10T10:00:00") LocalDateTime startTime,
        @Schema(description = "End of the booking", example = "2026-12-10T12:00:00") LocalDateTime endTime,
        @Schema(description = "Booking status") BookingStatus status) {
}
