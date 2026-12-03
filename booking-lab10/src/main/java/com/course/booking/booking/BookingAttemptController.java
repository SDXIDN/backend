package com.course.booking.booking;

import com.course.booking.common.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import com.course.booking.common.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/booking-attempts")
@RequiredArgsConstructor
@Tag(name = "Booking attempts", description = "Audit log of booking attempts (successful and failed)")
public class BookingAttemptController {

    private final BookingAttemptService attemptService;

    @Operation(summary = "Page of booking attempts",
            description = "Newest attempts first. Failed attempts are kept even though their transaction was rolled back.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of attempts", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Validation failed, malformed body or invalid parameter value",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping
    public PageResponse<BookingAttemptDto> getPage(@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
                                                   @ParameterObject Pageable pageable) {
        return attemptService.findPage(pageable);
    }
}
