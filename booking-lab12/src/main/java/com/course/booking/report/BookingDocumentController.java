package com.course.booking.report;

import com.course.booking.common.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** ЛР12 пп.2-8: PDF-документи для клієнта. */
@Tag(name = "Booking documents", description = "PDF documents for a booking: confirmation and invoice")
@RestController
@RequestMapping("/api/v1/bookings/{id}")
@RequiredArgsConstructor
public class BookingDocumentController {

    private static final String JSON = "application/json";

    private final BookingDocumentService documentService;

    @Operation(summary = "Booking confirmation (PDF)",
            description = "Generates a PDF confirmation of the booking with the venue, room, customer, price lines, "
                    + "loyalty discount and total. Generated on every request. If generation fails, a JSON error is returned instead of a file.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The PDF document",
                    content = @Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "400", description = "Invalid booking id",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Booking not found",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "500", description = "The document could not be generated (no file is returned)",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/confirmation.pdf")
    public ResponseEntity<byte[]> confirmation(
            @Parameter(description = "Booking identifier", example = "1") @PathVariable Long id) {
        return pdf(documentService.confirmation(id));
    }

    @Operation(summary = "Booking invoice (PDF, idempotent)",
            description = "Returns the invoice of the booking. The first request generates and stores the PDF; every later request "
                    + "(also after an application restart) returns the stored file unchanged. Header X-Document-Source is "
                    + "GENERATED or STORED, X-Document-Sha256 identifies the file.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The PDF invoice",
                    content = @Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "400", description = "Invalid booking id",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Booking not found",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "500", description = "The document could not be generated (no file is returned)",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/invoice.pdf")
    public ResponseEntity<byte[]> invoice(
            @Parameter(description = "Booking identifier", example = "1") @PathVariable Long id) {
        return pdf(documentService.invoice(id));
    }

    private ResponseEntity<byte[]> pdf(DocumentResult document) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(document.fileName()).build().toString())
                .header("X-Document-Source", document.fromStore() ? "STORED" : "GENERATED")
                .header("X-Document-Sha256", document.sha256())
                .header("X-Document-Created-At", String.valueOf(document.createdAt()))
                .cacheControl(CacheControl.noStore())
                .contentLength(document.content().length)
                .body(document.content());
    }
}
