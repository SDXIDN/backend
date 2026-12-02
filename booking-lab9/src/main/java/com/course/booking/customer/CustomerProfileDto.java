package com.course.booking.customer;

public record CustomerProfileDto(Long customerId, String preferredLanguage, Integer loyaltyPoints, String notes) {
}
