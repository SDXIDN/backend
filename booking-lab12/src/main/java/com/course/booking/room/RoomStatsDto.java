package com.course.booking.room;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description = "Rating statistics of one room")
public record RoomStatsDto(
        @Schema(description = "Room identifier", example = "10") Long roomId,
        @Schema(description = "Room name", example = "Blue room") String roomName,
        @Schema(description = "Average rating (1-5)", example = "4.5") double avgRating,
        @Schema(description = "Number of reviews", example = "8") long reviewCount) {
}
