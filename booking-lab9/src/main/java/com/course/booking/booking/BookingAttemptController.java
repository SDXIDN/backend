package com.course.booking.booking;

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
public class BookingAttemptController {

    private final BookingAttemptService attemptService;

    @GetMapping
    public PageResponse<BookingAttemptDto> getPage(@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
                                                   Pageable pageable) {
        return attemptService.findPage(pageable);
    }
}
