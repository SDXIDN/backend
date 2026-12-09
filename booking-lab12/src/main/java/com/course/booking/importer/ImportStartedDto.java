package com.course.booking.importer;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Result of starting an import: the job runs in the background")
public record ImportStartedDto(
        @Schema(description = "Job execution id, use it to poll the status", example = "1") Long executionId,
        @Schema(description = "Status right after the start", example = "STARTING") String status,
        @Schema(description = "Relative URL of the status endpoint", example = "/api/v1/admin/imports/1") String statusUrl) {
}
