package com.course.booking.room;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Body for a partial room update; null fields are left unchanged")
public record RoomPatchRequest(
        @Schema(description = "New room name", example = "Blue room") @Size(min = 1, max = 255) String name,
        @Schema(description = "New capacity (1-1000)", example = "20") @Min(1) @Max(1000) Integer capacity,
        @Schema(description = "New price per hour", example = "200.00") @DecimalMin(value = "0.0", inclusive = false) @Digits(integer = 8, fraction = 2) BigDecimal hourlyPrice,
        @Schema(description = "Move the room to this venue", example = "2") Long venueId) {
}
