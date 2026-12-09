package com.course.booking.customer;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Body for a partial customer update; null fields are left unchanged")
public record CustomerPatchRequest(
        @Schema(description = "New full name", example = "Olena Shevchenko") @Size(min = 1, max = 255) String fullName,
        @Schema(description = "New unique e-mail", example = "olena@example.com") @Email String email,
        @Schema(description = "New phone: 7-15 digits, optional leading +", example = "+380501234567") @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "must be 7-15 digits with optional leading +") String phone) {
}
