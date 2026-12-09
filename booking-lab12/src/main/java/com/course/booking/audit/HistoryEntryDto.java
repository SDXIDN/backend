package com.course.booking.audit;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "One historical version of an entity")
public record HistoryEntryDto<T>(
        @Schema(description = "Revision number (global, increases with every change)", example = "12") Long revision,
        @Schema(description = "When the revision was made (UTC)", example = "2026-12-03T10:15:30") LocalDateTime revisionTime,
        @Schema(description = "Who made the change; null if nobody was authenticated", example = "admin") String revisionAuthor,
        @Schema(description = "ADD, MOD or DEL", example = "MOD") String revisionType,
        @Schema(description = "State of the entity after this revision") T snapshot) {
}
