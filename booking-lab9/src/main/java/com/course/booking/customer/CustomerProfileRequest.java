package com.course.booking.customer;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerProfileRequest(
        @NotBlank @Pattern(regexp = "^[a-z]{2}(-[A-Z]{2})?$", message = "must look like 'uk' or 'en-US'") String preferredLanguage,
        @NotNull @Min(0) Integer loyaltyPoints,
        @Size(max = 500) String notes) {
}
