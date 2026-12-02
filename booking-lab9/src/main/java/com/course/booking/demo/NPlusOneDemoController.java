package com.course.booking.demo;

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
public class NPlusOneDemoController {

    private static final int MAX_SIZE = 100;

    private final NPlusOneDemoService demoService;

    @GetMapping("/venues")
    public List<VenueDetailsDto> venues() {
        return demoService.venuesNaive();
    }

    @GetMapping("/bookings")
    public List<BookingDetailsDto> bookings(@RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);
        return demoService.bookingsNaive(PageRequest.of(0, safeSize, Sort.by("id")));
    }
}
