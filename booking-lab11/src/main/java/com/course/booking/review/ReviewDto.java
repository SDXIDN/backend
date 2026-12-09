package com.course.booking.review;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description = "Review as returned by the API")
public record ReviewDto(
        @Schema(description = "Review identifier", example = "7") Long id,
        @Schema(description = "Reviewed room", example = "10") Long roomId,
        @Schema(description = "Author", example = "5") Long customerId,
        @Schema(description = "Rating from 1 to 5", example = "5") Integer rating,
        @Schema(description = "Optional comment", example = "Great place") String comment) {
}
