package com.course.booking.customer;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description = "Customer as returned by the API")
public record CustomerDto(
        @Schema(description = "Customer identifier", example = "5") Long id,
        @Schema(description = "Full name", example = "Olena Shevchenko") String fullName,
        @Schema(description = "Unique e-mail", example = "olena@example.com") String email,
        @Schema(description = "Phone number", example = "+380501234567") String phone) {
}
