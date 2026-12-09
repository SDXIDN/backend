package com.course.booking.amenity;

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
@RequestMapping("/api/v1/amenities")
@RequiredArgsConstructor
@Tag(name = "Amenities", description = "Reference list of amenities a room can have")
public class AmenityController {

    private final AmenityService amenityService;

    @Operation(summary = "List amenities",
            description = "Returns all amenities sorted by name.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of amenities", useReturnTypeSchema = true)
    })
    @GetMapping
    public List<AmenityDto> getAll() {
        return amenityService.findAll();
    }

    @Operation(summary = "Create amenity",
            description = "Adds an amenity; names are unique case-insensitively.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Amenity created", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Amenity with this name already exists",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AmenityDto create(@Valid @RequestBody AmenityRequest request) {
        return amenityService.create(request);
    }

    @Operation(summary = "Delete amenity",
            description = "Deletes an amenity that is not assigned to any room.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Amenity deleted"),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Amenity not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Amenity is used by rooms",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "Identifier of the amenity", example = "1") @PathVariable Long id) {
        amenityService.delete(id);
    }
}
