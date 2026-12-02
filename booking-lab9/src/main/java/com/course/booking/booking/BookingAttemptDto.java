package com.course.booking.booking;

import java.time.LocalDateTime;

public record BookingAttemptDto(Long id, Long roomId, Long customerId, Long bookingId,
                                BookingAttemptOutcome outcome, String message, LocalDateTime createdAt) {
}
