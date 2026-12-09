package com.course.booking.venue;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Body for a partial venue update; null fields are left unchanged")
public record VenuePatchRequest(
        @Schema(description = "New venue name", example = "Cowork Hub") @Size(min = 1, max = 255) String name,
        @Schema(description = "New street address", example = "12 Holovna St") @Size(min = 1, max = 255) String address,
        @Schema(description = "New city", example = "Kyiv") @Size(min = 1, max = 100) String city) {
}
