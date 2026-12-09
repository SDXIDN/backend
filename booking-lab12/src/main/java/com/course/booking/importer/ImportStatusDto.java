package com.course.booking.importer;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Status and counters of an import")
public record ImportStatusDto(
        @Schema(description = "Job execution id", example = "1") Long executionId,
        @Schema(description = "STARTING, STARTED, COMPLETED, FAILED, ...", example = "COMPLETED") String status,
        @Schema(description = "Spring Batch exit code", example = "COMPLETED") String exitCode,
        @Schema(description = "Start time") LocalDateTime startTime,
        @Schema(description = "End time, null while running") LocalDateTime endTime,
        @Schema(description = "Rows read successfully", example = "6") long read,
        @Schema(description = "Rows written (created or updated)", example = "3") long write,
        @Schema(description = "Rows filtered out because nothing changed", example = "1") long filter,
        @Schema(description = "Rows skipped because of errors (see the log for line numbers)", example = "3") long skip) {
}
