package com.course.booking.review;

public record ReviewDto(Long id, Long roomId, Long customerId, Integer rating, String comment) {
}
