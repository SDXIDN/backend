package com.course.booking.room;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Body to create or fully replace a room")
public record RoomRequest(
        @Schema(description = "Room name", example = "Blue room") @NotBlank @Size(max = 255) String name,
        @Schema(description = "Maximum number of people (1-1000)", example = "12") @NotNull @Min(1) @Max(1000) Integer capacity,
        @Schema(description = "Price per hour, greater than 0, up to 2 decimals", example = "150.50") @NotNull @DecimalMin(value = "0.0", inclusive = false) @Digits(integer = 8, fraction = 2) BigDecimal hourlyPrice,
        @Schema(description = "Identifier of an existing venue", example = "1") @NotNull Long venueId) {
}
