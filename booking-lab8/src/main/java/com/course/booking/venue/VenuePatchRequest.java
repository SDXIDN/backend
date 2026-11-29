package com.course.booking.venue;

import jakarta.validation.constraints.Size;

public record VenuePatchRequest(
        @Size(min = 1, max = 255) String name,
        @Size(min = 1, max = 255) String address,
        @Size(min = 1, max = 100) String city) {
}
