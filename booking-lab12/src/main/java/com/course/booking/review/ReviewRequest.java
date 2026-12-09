package com.course.booking.review;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Body to create or fully replace a review")
public record ReviewRequest(
        @Schema(description = "Identifier of an existing room", example = "10") @NotNull Long roomId,
        @Schema(description = "Identifier of an existing customer", example = "5") @NotNull Long customerId,
        @Schema(description = "Rating from 1 to 5", example = "5") @NotNull @Min(1) @Max(5) Integer rating,
        @Schema(description = "Optional comment, up to 1000 characters", example = "Great place") @Size(max = 1000) String comment) {
}
