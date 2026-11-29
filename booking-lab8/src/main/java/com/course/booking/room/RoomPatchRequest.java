package com.course.booking.room;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RoomPatchRequest(
        @Size(min = 1, max = 255) String name,
        @Min(1) @Max(1000) Integer capacity,
        @DecimalMin(value = "0.0", inclusive = false) @Digits(integer = 8, fraction = 2) BigDecimal hourlyPrice,
        Long venueId) {
}
