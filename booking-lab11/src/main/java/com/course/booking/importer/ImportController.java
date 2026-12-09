package com.course.booking.importer;

import com.course.booking.common.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/** ЛР11 п.10: запуск імпорту (202) і окремий ендпоінт статусу з лічильниками. Лише ADMIN. */
@Tag(name = "Customer import", description = "Background CSV import of customers (Spring Batch, ADMIN only)")
@SecurityRequirement(name = "basicAuth")
@RestController
@RequestMapping("/api/v1/admin/imports")
@RequiredArgsConstructor
public class ImportController {

    private static final String JSON = "application/json";

    private final ImportService importService;

    @Operation(summary = "Start customers import",
            description = "Starts a background import of a CSV file (columns: fullName,email,phone) from the configured import directory. "
                    + "Returns immediately; poll the status endpoint. Rows are created, updated or filtered out when unchanged; "
                    + "invalid rows are skipped and logged with the line number. Changes are recorded as user 'batch-import'.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Import accepted and running in the background", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Invalid file name (path traversal is rejected)",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN role required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "File not found in the import directory",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "This file was already imported (or is running); use force=true to import again",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping("/customers")
    public ResponseEntity<ImportStartedDto> start(
            @Parameter(description = "CSV file name inside the import directory", example = "customers.csv")
            @RequestParam String fileName,
            @Parameter(description = "Deliberately run again a file that was already imported", example = "false")
            @RequestParam(defaultValue = "false") boolean force) {
        ImportStartedDto started = importService.start(fileName, force);
        return ResponseEntity.accepted().location(URI.create(started.statusUrl())).body(started);
    }

    @Operation(summary = "Import status",
            description = "Returns the job status with counters: read, write, filter (unchanged rows) and skip (invalid rows).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Current status and counters", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Invalid execution id",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN role required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Execution not found",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{executionId}")
    public ImportStatusDto status(
            @Parameter(description = "Job execution id returned by the start endpoint", example = "1")
            @PathVariable Long executionId) {
        return importService.status(executionId);
    }
}
