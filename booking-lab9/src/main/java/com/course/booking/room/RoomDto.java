package com.course.booking.room;

import java.math.BigDecimal;

public record RoomDto(Long id, String name, Integer capacity, BigDecimal hourlyPrice, Long venueId) {
}
