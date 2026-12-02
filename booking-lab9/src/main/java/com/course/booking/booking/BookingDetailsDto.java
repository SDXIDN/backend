package com.course.booking.booking;

import java.time.LocalDateTime;

public record BookingDetailsDto(Long id, Long roomId, String roomName, String venueName,
                                Long customerId, String customerName,
                                LocalDateTime startTime, LocalDateTime endTime, BookingStatus status) {
}
