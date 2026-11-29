package com.course.booking.booking;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record BookingRequest(
        @NotNull Long roomId,
        @NotNull Long customerId,
        @NotNull LocalDateTime startTime,
        @NotNull LocalDateTime endTime,
        BookingStatus status) {
}
