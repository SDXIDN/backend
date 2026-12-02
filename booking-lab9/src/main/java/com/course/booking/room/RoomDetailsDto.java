package com.course.booking.room;

import java.math.BigDecimal;
import java.util.List;

public record RoomDetailsDto(Long id, String name, Integer capacity, BigDecimal hourlyPrice,
                             Long venueId, String venueName, List<String> amenities) {
}
