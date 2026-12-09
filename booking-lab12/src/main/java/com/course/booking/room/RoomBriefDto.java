package com.course.booking.room;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description = "Short description of a room inside a venue")
public record RoomBriefDto(
        @Schema(description = "Room identifier", example = "10") Long id,
        @Schema(description = "Room name", example = "Blue room") String name,
        @Schema(description = "Maximum number of people", example = "12") Integer capacity) {
}
