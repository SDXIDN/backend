package com.course.booking.venue;

import com.course.booking.room.RoomBriefDto;

import java.util.List;

public record VenueDetailsDto(Long id, String name, String city, List<RoomBriefDto> rooms) {
}
