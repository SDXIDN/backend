package com.course.booking.room;

import com.course.booking.amenity.AmenityEntity;
import org.springframework.stereotype.Component;

import java.util.Comparator;

/**
 * Ручний маппінг: звертається до venue та amenities, тому викликається лише в транзакції
 * для сутностей, завантажених разом із цими зв'язками (join fetch).
 */
@Component
public class RoomDetailsMapper {

    public RoomDetailsDto toDto(RoomEntity room) {
        return new RoomDetailsDto(room.getId(), room.getName(), room.getCapacity(), room.getHourlyPrice(),
                room.getVenue().getId(), room.getVenue().getName(),
                room.getAmenities().stream().map(AmenityEntity::getName).sorted(Comparator.naturalOrder()).toList());
    }

    public RoomBriefDto toBrief(RoomEntity room) {
        return new RoomBriefDto(room.getId(), room.getName(), room.getCapacity());
    }
}
