package com.course.booking.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerPatchRequest(
        @Size(min = 1, max = 255) String fullName,
        @Email String email,
        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "must be 7-15 digits with optional leading +") String phone) {
}
