package com.course.booking.customer;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Body to create or replace a customer profile")
public record CustomerProfileRequest(
        @Schema(description = "Language code such as uk or en-US", example = "uk") @NotBlank @Pattern(regexp = "^[a-z]{2}(-[A-Z]{2})?$", message = "must look like 'uk' or 'en-US'") String preferredLanguage,
        @Schema(description = "Loyalty points, not negative", example = "120") @NotNull @Min(0) Integer loyaltyPoints,
        @Schema(description = "Optional notes, up to 500 characters", example = "Prefers quiet rooms") @Size(max = 500) String notes) {
}
