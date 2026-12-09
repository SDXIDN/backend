package com.course.booking.audit;

import com.course.booking.booking.BookingDto;
import com.course.booking.common.ApiError;
import com.course.booking.customer.CustomerDto;
import com.course.booking.room.RoomDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** ЛР11 п.5: історія змін, лише для ADMIN (правило в SecurityConfig для /api/v1/admin/**). */
@Tag(name = "Audit history", description = "Version history of audited entities (ADMIN only)")
@SecurityRequirement(name = "basicAuth")
@RestController
@RequestMapping("/api/v1/admin/history")
@RequiredArgsConstructor
public class AuditHistoryController {

    private static final String JSON = "application/json";

    private final AuditHistoryService historyService;

    @Operation(summary = "Customer history",
            description = "Every stored version of a customer: revision number, time, author and the state after the change.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Revisions, oldest first (empty if the customer was only changed by raw SQL)", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN role required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Customer not found and has no history",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/customers/{id}")
    public List<HistoryEntryDto<CustomerDto>> customer(
            @Parameter(description = "Customer identifier", example = "1") @PathVariable Long id) {
        return historyService.customerHistory(id);
    }

    @Operation(summary = "Room history",
            description = "Every stored version of a room: revision number, time, author and the state after the change.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Revisions, oldest first", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN role required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Room not found and has no history",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/rooms/{id}")
    public List<HistoryEntryDto<RoomDto>> room(
            @Parameter(description = "Room identifier", example = "1") @PathVariable Long id) {
        return historyService.roomHistory(id);
    }

    @Operation(summary = "Booking history",
            description = "Every stored version of a booking: revision number, time, author and the state after the change.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Revisions, oldest first", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN role required",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Booking not found and has no history",
                    content = @Content(mediaType = JSON, schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/bookings/{id}")
    public List<HistoryEntryDto<BookingDto>> booking(
            @Parameter(description = "Booking identifier", example = "1") @PathVariable Long id) {
        return historyService.bookingHistory(id);
    }
}
