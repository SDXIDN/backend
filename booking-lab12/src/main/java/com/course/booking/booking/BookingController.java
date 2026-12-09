package com.course.booking.booking;

import com.course.booking.common.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import com.course.booking.common.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
@Tag(name = "Bookings", description = "Reservations of rooms for a time range")
public class BookingController {

    private final BookingService bookingService;

    @Operation(summary = "List bookings",
            description = "Returns all bookings, optionally filtered by room and/or customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of bookings", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping
    public List<BookingDto> getAll(@Parameter(description = "Only items of this room", example = "1") @RequestParam(required = false) Long roomId, @Parameter(description = "Only items of this customer", example = "1") @RequestParam(required = false) Long customerId) {
        return bookingService.findAll(roomId, customerId);
    }

    /**
     * Пагінований перегляд: ?page=0&size=20&sort=startTime,desc. Розмір сторінки обмежено 100
     * (spring.data.web.pageable.max-page-size).
     */
    @Operation(summary = "Page of bookings with details",
            description = "Paginated bookings with room, venue and customer names (one join-fetch query + count). Page size is capped at 100; sort only by id, startTime, endTime or status.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of bookings", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Invalid parameter or unsupported sort property",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/page")
    public PageResponse<BookingDetailsDto> getPage(@PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.DESC)
                                                   @ParameterObject Pageable pageable) {
        return bookingService.findPageWithDetails(pageable);
    }

    @Operation(summary = "Get booking by id",
            description = "Returns one booking.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The booking", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Booking not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{id}")
    public BookingDto getById(@Parameter(description = "Identifier of the booking", example = "1") @PathVariable Long id) {
        return bookingService.findById(id);
    }

    @Operation(summary = "Create booking",
            description = "Creates a booking. The time range must not overlap another active booking of the same room. The attempt is logged even when it fails.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Booking created", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Room or customer not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Room is already booked for this time range",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingDto create(@Valid @RequestBody BookingRequest request) {
        return bookingService.create(request);
    }

    @Operation(summary = "Replace booking",
            description = "Fully replaces all fields of a booking.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Booking replaced", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Booking, room or customer not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Room is already booked for this time range",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PutMapping("/{id}")
    public BookingDto replace(@Parameter(description = "Identifier of the booking", example = "1") @PathVariable Long id, @Valid @RequestBody BookingRequest request) {
        return bookingService.update(id, request);
    }

    @Operation(summary = "Update booking partially",
            description = "Updates only the fields present in the body.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Booking updated", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Booking, room or customer not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Room is already booked for this time range",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PatchMapping("/{id}")
    public BookingDto patch(@Parameter(description = "Identifier of the booking", example = "1") @PathVariable Long id, @Valid @RequestBody BookingPatchRequest request) {
        return bookingService.patch(id, request);
    }

    @Operation(summary = "Delete booking",
            description = "Deletes a booking.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Booking deleted"),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Booking not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "Identifier of the booking", example = "1") @PathVariable Long id) {
        bookingService.delete(id);
    }
}
