package com.course.booking.booking;

import java.time.LocalDateTime;

public record BookingPatchRequest(
        Long roomId,
        Long customerId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BookingStatus status) {
}
