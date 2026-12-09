package com.course.booking.demo;

import com.course.booking.common.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.course.booking.booking.BookingDetailsDto;
import com.course.booking.venue.VenueDetailsDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Демонстраційні ендпоінти проблеми N+1. Дивіться SQL у консолі (spring.jpa.show-sql=true) і порівнюйте з
 * оптимізованими GET /api/v1/venues/details та GET /api/v1/bookings/page.
 */
@RestController
@RequestMapping("/api/v1/demo/n-plus-one")
@RequiredArgsConstructor
@Tag(name = "N+1 demo", description = "Intentionally inefficient endpoints that demonstrate the N+1 query problem (see SQL in the console)")
public class NPlusOneDemoController {

    private static final int MAX_SIZE = 100;

    private final NPlusOneDemoService demoService;

    @Operation(summary = "Venues with rooms (N+1)",
            description = "Loads venues and then rooms lazily, one SQL query per venue. Compare with GET /api/v1/venues/details.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venues with nested rooms", useReturnTypeSchema = true)
    })
    @GetMapping("/venues")
    public List<VenueDetailsDto> venues() {
        return demoService.venuesNaive();
    }

    @Operation(summary = "Bookings with details (N+1)",
            description = "Loads bookings and then room, venue and customer lazily. Compare with GET /api/v1/bookings/page.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Bookings with names", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping("/bookings")
    public List<BookingDetailsDto> bookings(@Parameter(description = "Number of rows to load (1-100)", example = "20") @RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);
        return demoService.bookingsNaive(PageRequest.of(0, safeSize, Sort.by("id")));
    }
}
