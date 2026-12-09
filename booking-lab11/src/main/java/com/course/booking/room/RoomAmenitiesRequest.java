package com.course.booking.room;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Повний новий набір зручностей кімнати; порожній список прибирає всі зручності. */
@Schema(description = "Complete new set of amenities of a room")
public record RoomAmenitiesRequest(
        @Schema(description = "Identifiers of existing amenities; an empty list removes all amenities") @NotNull List<@NotNull Long> amenityIds) {
}
