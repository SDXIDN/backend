package com.course.booking.venue;

import io.swagger.v3.oas.annotations.media.Schema;
import com.course.booking.room.RoomBriefDto;

import java.util.List;

@Schema(description = "Venue with a brief list of its rooms")
public record VenueDetailsDto(
        @Schema(description = "Venue identifier", example = "1") Long id,
        @Schema(description = "Venue name", example = "Cowork Hub") String name,
        @Schema(description = "City", example = "Chernivtsi") String city,
        @Schema(description = "Rooms of the venue ordered by id") List<RoomBriefDto> rooms) {
}
