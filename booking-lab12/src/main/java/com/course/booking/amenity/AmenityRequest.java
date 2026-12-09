package com.course.booking.amenity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Body to create an amenity")
public record AmenityRequest(
        @Schema(description = "Unique amenity name, up to 100 characters", example = "Projector") @NotBlank @Size(max = 100) String name) {
}
