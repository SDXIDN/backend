package com.course.booking.room;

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
@RequestMapping("/api/v1/rooms")
@RequiredArgsConstructor
@Tag(name = "Rooms", description = "Bookable rooms inside venues, their amenities and statistics")
public class RoomController {

    private final RoomService roomService;

    @Operation(summary = "List rooms",
            description = "Returns all rooms, optionally only rooms of one venue.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of rooms", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping
    public List<RoomDto> getAll(@Parameter(description = "Only rooms of this venue", example = "1") @RequestParam(required = false) Long venueId) {
        return roomService.findAll(venueId);
    }

    @Operation(summary = "Room rating statistics",
            description = "Returns average rating and review count per room; rooms with fewer reviews than minReviews are skipped.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statistics per room", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/stats")
    public List<RoomStatsDto> getStats(@Parameter(description = "Skip rooms with fewer reviews than this", example = "3") @RequestParam(defaultValue = "0") int minReviews) {
        return roomService.getStats(minReviews);
    }

    @Operation(summary = "Page of rooms with amenities",
            description = "Paginated rooms with venue name and amenities. Uses a two-step query so pagination happens in SQL. Page size is capped at 100.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of rooms", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/page")
    public PageResponse<RoomDetailsDto> getPage(@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC)
                                                @ParameterObject Pageable pageable) {
        return roomService.findPageWithDetails(pageable);
    }

    @Operation(summary = "Get room with venue and amenities",
            description = "Returns one room together with its venue name and amenities.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Room details", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Room not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{id}/details")
    public RoomDetailsDto getDetails(@Parameter(description = "Identifier of the room", example = "1") @PathVariable Long id) {
        return roomService.findDetails(id);
    }

    @Operation(summary = "Replace room amenities",
            description = "Sets the complete list of amenities of a room; an empty list removes all of them.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Room with the new amenities", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Room or one of the amenities not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PutMapping("/{id}/amenities")
    public RoomDetailsDto replaceAmenities(@Parameter(description = "Identifier of the room", example = "1") @PathVariable Long id, @Valid @RequestBody RoomAmenitiesRequest request) {
        return roomService.replaceAmenities(id, request.amenityIds());
    }

    @Operation(summary = "Get room by id",
            description = "Returns one room.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The room", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Room not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{id}")
    public RoomDto getById(@Parameter(description = "Identifier of the room", example = "1") @PathVariable Long id) {
        return roomService.findById(id);
    }

    @Operation(summary = "Create room",
            description = "Creates a room in an existing venue.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Room created", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Venue not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomDto create(@Valid @RequestBody RoomRequest request) {
        return roomService.create(request);
    }

    @Operation(summary = "Replace room",
            description = "Fully replaces all fields of a room.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Room replaced", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Room or venue not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PutMapping("/{id}")
    public RoomDto replace(@Parameter(description = "Identifier of the room", example = "1") @PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return roomService.update(id, request);
    }

    @Operation(summary = "Update room partially",
            description = "Updates only the fields present in the body.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Room updated", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Room or venue not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PatchMapping("/{id}")
    public RoomDto patch(@Parameter(description = "Identifier of the room", example = "1") @PathVariable Long id, @Valid @RequestBody RoomPatchRequest request) {
        return roomService.patch(id, request);
    }

    @Operation(summary = "Delete room",
            description = "Deletes a room that has no bookings or reviews.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Room deleted"),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Room not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Room is referenced by bookings or reviews",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "Identifier of the room", example = "1") @PathVariable Long id) {
        roomService.delete(id);
    }
}
