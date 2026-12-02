package com.course.booking.room;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Повний новий набір зручностей кімнати; порожній список прибирає всі зручності. */
public record RoomAmenitiesRequest(@NotNull List<@NotNull Long> amenityIds) {
}
