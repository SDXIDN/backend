package com.course.booking.review;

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
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
@Tag(name = "Reviews", description = "Ratings and comments left by customers about rooms")
public class ReviewController {

    private final ReviewService reviewService;

    @Operation(summary = "List reviews",
            description = "Returns all reviews, optionally only reviews of one room.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of reviews", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping
    public List<ReviewDto> getAll(@Parameter(description = "Only items of this room", example = "1") @RequestParam(required = false) Long roomId) {
        return reviewService.findAll(roomId);
    }

    @Operation(summary = "Get review by id",
            description = "Returns one review.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The review", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Review not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{id}")
    public ReviewDto getById(@Parameter(description = "Identifier of the review", example = "1") @PathVariable Long id) {
        return reviewService.findById(id);
    }

    @Operation(summary = "Create review",
            description = "Creates a review of a room by a customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Review created", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Room or customer not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto create(@Valid @RequestBody ReviewRequest request) {
        return reviewService.create(request);
    }

    @Operation(summary = "Replace review",
            description = "Fully replaces all fields of a review.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Review replaced", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Review, room or customer not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PutMapping("/{id}")
    public ReviewDto replace(@Parameter(description = "Identifier of the review", example = "1") @PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        return reviewService.update(id, request);
    }

    @Operation(summary = "Update review partially",
            description = "Updates only the fields present in the body.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Review updated", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Review not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PatchMapping("/{id}")
    public ReviewDto patch(@Parameter(description = "Identifier of the review", example = "1") @PathVariable Long id, @Valid @RequestBody ReviewPatchRequest request) {
        return reviewService.patch(id, request);
    }

    @Operation(summary = "Delete review",
            description = "Deletes a review.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Review deleted"),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Review not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "Identifier of the review", example = "1") @PathVariable Long id) {
        reviewService.delete(id);
    }
}
