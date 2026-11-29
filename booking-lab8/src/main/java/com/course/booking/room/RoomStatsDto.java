package com.course.booking.room;

public record RoomStatsDto(Long roomId, String roomName, double avgRating, long reviewCount) {
}
