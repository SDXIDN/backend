package com.course.booking.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Audit record of one attempt to create a booking")
public record BookingAttemptDto(
        @Schema(description = "Attempt identifier", example = "1") Long id,
        @Schema(description = "Requested room", example = "10") Long roomId,
        @Schema(description = "Requesting customer", example = "5") Long customerId,
        @Schema(description = "Created booking, null for failed attempts", example = "100") Long bookingId,
        @Schema(description = "Whether the attempt succeeded") BookingAttemptOutcome outcome,
        @Schema(description = "Failure reason, null on success", example = "Room 10 is already booked for this time range") String message,
        @Schema(description = "When the attempt happened", example = "2026-12-02T11:30:00") LocalDateTime createdAt) {
}
