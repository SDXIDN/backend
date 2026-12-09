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

import java.util.List;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
@Tag(name = "Customers", description = "People who make bookings and leave reviews")
public class CustomerController {

    private final CustomerService customerService;

    @Operation(summary = "List customers",
            description = "Returns all customers.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of customers", useReturnTypeSchema = true)
    })
    @GetMapping
    public List<CustomerDto> getAll() {
        return customerService.findAll();
    }

    @Operation(summary = "Get customer by id",
            description = "Returns one customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The customer", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Customer not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/{id}")
    public CustomerDto getById(@Parameter(description = "Identifier of the customer", example = "1") @PathVariable Long id) {
        return customerService.findById(id);
    }

    @Operation(summary = "Create customer",
            description = "Registers a customer. The e-mail must be unique.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Customer created", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Customer with this e-mail already exists",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerDto create(@Valid @RequestBody CustomerRequest request) {
        return customerService.create(request);
    }

    @Operation(summary = "Replace customer",
            description = "Fully replaces all fields of a customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer replaced", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Customer not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "E-mail already used by another customer",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PutMapping("/{id}")
    public CustomerDto replace(@Parameter(description = "Identifier of the customer", example = "1") @PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        return customerService.update(id, request);
    }

    @Operation(summary = "Update customer partially",
            description = "Updates only the fields present in the body.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer updated", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Customer not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "E-mail already used by another customer",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @PatchMapping("/{id}")
    public CustomerDto patch(@Parameter(description = "Identifier of the customer", example = "1") @PathVariable Long id, @Valid @RequestBody CustomerPatchRequest request) {
        return customerService.patch(id, request);
    }

    @Operation(summary = "Delete customer",
            description = "Deletes a customer without bookings or reviews. The profile is removed together with the customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Customer deleted"),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Customer not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Customer is referenced by bookings or reviews",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "Identifier of the customer", example = "1") @PathVariable Long id) {
        customerService.delete(id);
    }
}
