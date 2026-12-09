package com.course.booking.room;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Room with its venue name and amenities")
public record RoomDetailsDto(
        @Schema(description = "Room identifier", example = "10") Long id,
        @Schema(description = "Room name", example = "Blue room") String name,
        @Schema(description = "Maximum number of people", example = "12") Integer capacity,
        @Schema(description = "Price per hour", example = "150.50") BigDecimal hourlyPrice,
        @Schema(description = "Venue identifier", example = "1") Long venueId,
        @Schema(description = "Venue name", example = "Cowork Hub") String venueName,
        @Schema(description = "Amenity names sorted alphabetically") List<String> amenities) {
}
