package com.course.booking.booking;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Lifecycle status of a booking: PENDING (awaiting confirmation), CONFIRMED, CANCELLED")
public enum BookingStatus {
    PENDING,
    CONFIRMED,
    CANCELLED
}
