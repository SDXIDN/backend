package com.course.booking.venue;

import com.course.booking.room.RoomDetailsMapper;
import com.course.booking.room.RoomEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;

/** Ручний маппінг, що чіпає lazy-колекцію rooms: лише в межах транзакції. */
@Component
@RequiredArgsConstructor
public class VenueDetailsMapper {

    private final RoomDetailsMapper roomDetailsMapper;

    public VenueDetailsDto toDto(VenueEntity venue) {
        return new VenueDetailsDto(venue.getId(), venue.getName(), venue.getCity(),
                venue.getRooms().stream()
                        .sorted(Comparator.comparing(RoomEntity::getId))
                        .map(roomDetailsMapper::toBrief)
                        .toList());
    }
}
