package com.course.booking.customer;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description = "One-to-one profile of a customer")
public record CustomerProfileDto(
        @Schema(description = "Identifier of the customer (also the profile id)", example = "5") Long customerId,
        @Schema(description = "Language code", example = "uk") String preferredLanguage,
        @Schema(description = "Accumulated loyalty points", example = "120") Integer loyaltyPoints,
        @Schema(description = "Free-form notes", example = "Prefers quiet rooms") String notes) {
}
