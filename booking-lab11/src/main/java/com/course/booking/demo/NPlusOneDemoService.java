package com.course.booking.demo;

import com.course.booking.booking.BookingDetailsDto;
import com.course.booking.booking.BookingDetailsMapper;
import com.course.booking.booking.BookingRepository;
import com.course.booking.venue.VenueDetailsDto;
import com.course.booking.venue.VenueDetailsMapper;
import com.course.booking.venue.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * НАВМИСНО НЕОПТИМАЛЬНІ реалізації — лише для демонстрації проблеми N+1.
 * Оптимальні аналоги: VenueRepository#findAllWithRooms та BookingRepository#findPageWithDetails.
 */
@Service
@RequiredArgsConstructor
public class NPlusOneDemoService {

    private final VenueRepository venueRepository;
    private final BookingRepository bookingRepository;
    private final VenueDetailsMapper venueDetailsMapper;
    private final BookingDetailsMapper bookingDetailsMapper;

    /** 1 запит на venues + N запитів на rooms (по одному на кожен заклад, бо rooms — lazy OneToMany). */
    @Transactional(readOnly = true)
    public List<VenueDetailsDto> venuesNaive() {
        return venueRepository.findAll().stream().map(venueDetailsMapper::toDto).toList();
    }

    /**
     * 1 запит на сторінку (+ count) + до 3 запитів на кожне бронювання: room, room.venue, customer (lazy ManyToOne).
     */
    @Transactional(readOnly = true)
    public List<BookingDetailsDto> bookingsNaive(Pageable pageable) {
        return bookingRepository.findAll(pageable).stream().map(bookingDetailsMapper::toDto).toList();
    }
}
