package com.course.booking.venue;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Body to create or fully replace a venue")
public record VenueRequest(
        @Schema(description = "Venue name", example = "Cowork Hub") @NotBlank @Size(max = 255) String name,
        @Schema(description = "Street address", example = "12 Holovna St") @NotBlank @Size(max = 255) String address,
        @Schema(description = "City", example = "Chernivtsi") @NotBlank @Size(max = 100) String city) {
}
