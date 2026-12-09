package com.course.booking.booking;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Result of a booking attempt: SUCCESS or FAILED")
public enum BookingAttemptOutcome {
    SUCCESS,
    FAILED
}
