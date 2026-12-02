package com.course.booking.booking;

import org.springframework.stereotype.Component;

/**
 * Ручний маппінг, що читає room, room.venue і customer. Для lazy-сутностей кожне таке звернення — окремий SELECT
 * (N+1), тому викликати його слід для сутностей, завантажених через join fetch.
 */
@Component
public class BookingDetailsMapper {

    public BookingDetailsDto toDto(BookingEntity booking) {
        return new BookingDetailsDto(
                booking.getId(),
                booking.getRoom().getId(),
                booking.getRoom().getName(),
                booking.getRoom().getVenue().getName(),
                booking.getCustomer().getId(),
                booking.getCustomer().getFullName(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getStatus());
    }
}
