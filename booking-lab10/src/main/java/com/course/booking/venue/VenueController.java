package com.course.booking.venue;

import com.course.booking.common.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/venues")
@RequiredArgsConstructor
@Tag(name = "Venues", description = "Venues (places) that own bookable rooms")
public class VenueController {

    private final VenueService venueService;

    @Operation(summary = "List venues",
            description = "Returns all venues, optionally filtered by city.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of venues (empty list if none match)", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping
    public List<VenueDto> getAll(@Parameter(description = "Only venues in this city (case-insensitive)", example = "Chernivtsi") @RequestParam(required = false) String city) {
        return venueService.findAll(city);
    }

    @Operation(summary = "List venues with their rooms",
            description = "Returns every venue together with a brief description of its rooms. Loaded with a single join-fetch query (no N+1).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venues with nested rooms", useReturnTypeSchema = true)
    })
    @GetMapping("/details")
    public List<VenueDetailsDto> getAllWithRooms() {
        return venueService.findAllWithRooms();
    }

    @Operation(summary = "Get venue by id",
            description = "Returns one venue.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The venue", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Venue not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{id}")
    public VenueDto getById(@Parameter(description = "Identifier of the venue", example = "1") @PathVariable Long id) {
        return venueService.findById(id);
    }

    @Operation(summary = "Create venue",
            description = "Creates a new venue.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Venue created", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VenueDto create(@Valid @RequestBody VenueRequest request) {
        return venueService.create(request);
    }

    @Operation(summary = "Replace venue",
            description = "Fully replaces all fields of a venue.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venue replaced", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Venue not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PutMapping("/{id}")
    public VenueDto replace(@Parameter(description = "Identifier of the venue", example = "1") @PathVariable Long id, @Valid @RequestBody VenueRequest request) {
        return venueService.update(id, request);
    }

    @Operation(summary = "Update venue partially",
            description = "Updates only the fields present in the body; absent fields stay unchanged.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venue updated", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Venue not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PatchMapping("/{id}")
    public VenueDto patch(@Parameter(description = "Identifier of the venue", example = "1") @PathVariable Long id, @Valid @RequestBody VenuePatchRequest request) {
        return venueService.patch(id, request);
    }

    @Operation(summary = "Delete venue",
            description = "Deletes a venue that has no rooms.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Venue deleted"),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Venue not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Venue still has rooms",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "Identifier of the venue", example = "1") @PathVariable Long id) {
        venueService.delete(id);
    }
}
