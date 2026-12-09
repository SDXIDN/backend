package com.course.booking.room;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Room as returned by the API")
public record RoomDto(
        @Schema(description = "Room identifier", example = "10") Long id,
        @Schema(description = "Room name", example = "Blue room") String name,
        @Schema(description = "Maximum number of people", example = "12") Integer capacity,
        @Schema(description = "Price per hour", example = "150.50") BigDecimal hourlyPrice,
        @Schema(description = "Identifier of the venue the room belongs to", example = "1") Long venueId) {
}
