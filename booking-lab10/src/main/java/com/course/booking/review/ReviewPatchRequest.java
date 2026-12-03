package com.course.booking.review;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

@Schema(description = "Body for a partial review update; null fields are left unchanged")
public record ReviewPatchRequest(
        @Schema(description = "New rating from 1 to 5", example = "4") @Min(1) @Max(5) Integer rating,
        @Schema(description = "New comment", example = "Great place") @Size(max = 1000) String comment) {
}
