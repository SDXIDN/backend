package com.course.booking.report;

import com.course.booking.common.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDate;

/** ЛР12 п.5 і сценарій адміністратора: PDF-звіт із лімітом та потоковий CSV. Лише ADMIN. */
@Tag(name = "Admin reports", description = "Bookings reports as PDF and CSV (ADMIN only)")
@SecurityRequirement(name = "basicAuth")
@RestController
@RequestMapping("/api/v1/admin/reports")
@RequiredArgsConstructor
public class AdminReportController {

    private static final String JSON = "application/json";

    private final ReportService reportService;

    @Operation(summary = "Bookings report (PDF)",
            description = "PDF table of bookings started in the period (UTC days, both ends inclusive; no parameters = all bookings). "
                    + "Landscape pages, page numbers and a repeated table header on every page. "
                    + "If the period contains more rows than app.report.max-rows, a 422 error asks to narrow the period.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The PDF report",
                    content = @Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "400", description = "Invalid date or 'to' before 'from'",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN role required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "422", description = "Too many rows for a PDF report; narrow the period",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "500", description = "The report could not be generated (no file is returned)",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/bookings.pdf")
    public ResponseEntity<byte[]> bookingsPdf(
            @Parameter(description = "First day (inclusive), yyyy-MM-dd", example = "2026-01-02")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Last day (inclusive), yyyy-MM-dd", example = "2026-01-02")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        byte[] pdf = reportService.bookingsPdf(from, to);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("bookings-report.pdf").build().toString())
                .cacheControl(CacheControl.noStore())
                .contentLength(pdf.length)
                .body(pdf);
    }

    @Operation(summary = "Bookings export (CSV, streamed)",
            description = "Streams all bookings of the period as UTF-8 CSV for spreadsheets. Rows are read with a database cursor "
                    + "and written directly to the response, so memory use does not depend on the data volume and there is no row limit.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The CSV file",
                    content = @Content(mediaType = "text/csv", schema = @Schema(type = "string"))),
            @ApiResponse(responseCode = "400", description = "Invalid date or 'to' before 'from'",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN role required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping(value = "/bookings.csv", produces = "text/csv")
    public void bookingsCsv(
            @Parameter(description = "First day (inclusive), yyyy-MM-dd", example = "2026-01-02")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Last day (inclusive), yyyy-MM-dd", example = "2026-01-02")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletResponse response) throws IOException {
        if (from != null && to != null && to.isBefore(from)) {
            throw new IllegalArgumentException("'to' must not be before 'from'"); // до початку відповіді
        }
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename("bookings.csv").build().toString());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        reportService.writeBookingsCsv(response.getOutputStream(), from, to);
    }
}
