package com.course.booking.customer;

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

@RestController
@RequestMapping("/api/v1/customers/{customerId}/profile")
@RequiredArgsConstructor
@Tag(name = "Customer profiles", description = "One-to-one profile of a customer (language, loyalty points)")
public class CustomerProfileController {

    private final CustomerProfileService profileService;

    @Operation(summary = "Get customer profile",
            description = "Returns the profile of a customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The profile", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Customer profile not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping
    public CustomerProfileDto get(@Parameter(description = "Identifier of the customer", example = "1") @PathVariable Long customerId) {
        return profileService.get(customerId);
    }

    @Operation(summary = "Create or replace customer profile",
            description = "Creates the profile if it does not exist, otherwise replaces it.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile saved", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Customer not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PutMapping
    public CustomerProfileDto put(@Parameter(description = "Identifier of the customer", example = "1") @PathVariable Long customerId, @Valid @RequestBody CustomerProfileRequest request) {
        return profileService.upsert(customerId, request);
    }

    @Operation(summary = "Delete customer profile",
            description = "Removes only the profile, the customer stays.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Profile deleted"),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Customer profile not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "Identifier of the customer", example = "1") @PathVariable Long customerId) {
        profileService.delete(customerId);
    }
}
