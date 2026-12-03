package com.course.booking.customer;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Body to create or fully replace a customer")
public record CustomerRequest(
        @Schema(description = "Full name", example = "Olena Shevchenko") @NotEmpty @Size(max = 255) String fullName,
        @Schema(description = "Unique e-mail address", example = "olena@example.com") @NotEmpty @Email String email,
        @Schema(description = "Optional phone: 7-15 digits, optional leading +", example = "+380501234567") @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "must be 7-15 digits with optional leading +") String phone) {
}
