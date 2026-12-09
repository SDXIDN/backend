package com.course.booking.amenity;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description = "Amenity a room can have")
public record AmenityDto(
        @Schema(description = "Amenity identifier", example = "3") Long id,
        @Schema(description = "Amenity name", example = "Projector") String name) {
}
