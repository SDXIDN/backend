package com.course.booking.booking;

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
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @GetMapping
    public List<BookingDto> getAll(@RequestParam(required = false) Long roomId, @RequestParam(required = false) Long customerId) {
        return bookingService.findAll(roomId, customerId);
    }

    /**
     * Пагінований перегляд: ?page=0&size=20&sort=startTime,desc. Розмір сторінки обмежено 100
     * (spring.data.web.pageable.max-page-size).
     */
    @GetMapping("/page")
    public PageResponse<BookingDetailsDto> getPage(@PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.DESC)
                                                   Pageable pageable) {
        return bookingService.findPageWithDetails(pageable);
    }

    @GetMapping("/{id}")
    public BookingDto getById(@PathVariable Long id) {
        return bookingService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingDto create(@Valid @RequestBody BookingRequest request) {
        return bookingService.create(request);
    }

    @PutMapping("/{id}")
    public BookingDto replace(@PathVariable Long id, @Valid @RequestBody BookingRequest request) {
        return bookingService.update(id, request);
    }

    @PatchMapping("/{id}")
    public BookingDto patch(@PathVariable Long id, @Valid @RequestBody BookingPatchRequest request) {
        return bookingService.patch(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        bookingService.delete(id);
    }
}
