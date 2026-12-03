package com.course.booking.venue;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description = "Venue as returned by the API")
public record VenueDto(
        @Schema(description = "Venue identifier", example = "1") Long id,
        @Schema(description = "Venue name", example = "Cowork Hub") String name,
        @Schema(description = "Street address", example = "12 Holovna St") String address,
        @Schema(description = "City", example = "Chernivtsi") String city) {
}
