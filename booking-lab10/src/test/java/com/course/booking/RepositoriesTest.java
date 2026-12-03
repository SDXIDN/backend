package com.course.booking;

import com.course.booking.booking.BookingEntity;
import com.course.booking.booking.BookingRepository;
import com.course.booking.booking.BookingStatus;
import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerRepository;
import com.course.booking.review.ReviewEntity;
import com.course.booking.review.ReviewRepository;
import com.course.booking.room.RoomEntity;
import com.course.booking.room.RoomRepository;
import com.course.booking.venue.VenueEntity;
import com.course.booking.venue.VenueRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("h2")
class RepositoriesTest {

    private static final LocalDateTime T10 = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final LocalDateTime T12 = LocalDateTime.of(2026, 12, 1, 12, 0);

    @Autowired
    private TestEntityManager em;
    @Autowired
    private VenueRepository venueRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private ReviewRepository reviewRepository;

    private VenueEntity venue(String city) {
        VenueEntity venue = new VenueEntity();
        venue.setName("Hall");
        venue.setAddress("Main 1");
        venue.setCity(city);
        return em.persistAndFlush(venue);
    }

    private RoomEntity room(VenueEntity venue) {
        RoomEntity room = new RoomEntity();
        room.setName("R");
        room.setCapacity(10);
        room.setHourlyPrice(new BigDecimal("100.00"));
        room.setVenue(venue);
        return em.persistAndFlush(room);
    }

    private CustomerEntity customer(String email) {
        CustomerEntity customer = new CustomerEntity();
        customer.setFullName("Ann");
        customer.setEmail(email);
        return em.persistAndFlush(customer);
    }

    private BookingEntity booking(RoomEntity room, CustomerEntity customer, LocalDateTime start,
                                  LocalDateTime end, BookingStatus status) {
        BookingEntity booking = new BookingEntity();
        booking.setRoom(room);
        booking.setCustomer(customer);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setStatus(status);
        return em.persistAndFlush(booking);
    }

    @Test
    void venue_findByCityIgnoreCase_matchesRegardlessOfCase() {
        venue("Kyiv");
        venue("Lviv");

        assertThat(venueRepository.findByCityIgnoreCase("kYiV")).hasSize(1);
    }

    @Test
    void room_findByVenueIdAndExistsByVenueId() {
        VenueEntity first = venue("Kyiv");
        VenueEntity second = venue("Lviv");
        room(first);
        room(first);

        assertThat(roomRepository.findByVenueId(first.getId())).hasSize(2);
        assertThat(roomRepository.existsByVenueId(first.getId())).isTrue();
        assertThat(roomRepository.existsByVenueId(second.getId())).isFalse();
    }

    @Test
    void customer_emailChecksIgnoreCaseAndCanExcludeSelf() {
        CustomerEntity customer = customer("Ann@Example.com");

        assertThat(customerRepository.existsByEmailIgnoreCase("ann@example.com")).isTrue();
        assertThat(customerRepository.existsByEmailIgnoreCaseAndIdNot("ann@example.com", customer.getId())).isFalse();
        assertThat(customerRepository.existsByEmailIgnoreCaseAndIdNot("ann@example.com", customer.getId() + 1)).isTrue();
    }

    @Test
    void booking_finders_filterByRoomAndCustomer() {
        RoomEntity room = room(venue("Kyiv"));
        CustomerEntity first = customer("a@example.com");
        CustomerEntity second = customer("b@example.com");
        booking(room, first, T10, T12, BookingStatus.PENDING);
        booking(room, second, T12, T12.plusHours(1), BookingStatus.PENDING);

        assertThat(bookingRepository.findByRoomId(room.getId())).hasSize(2);
        assertThat(bookingRepository.findByCustomerId(first.getId())).hasSize(1);
        assertThat(bookingRepository.findByRoomIdAndCustomerId(room.getId(), second.getId())).hasSize(1);
        assertThat(bookingRepository.existsByRoomId(room.getId())).isTrue();
        assertThat(bookingRepository.existsByCustomerId(second.getId())).isTrue();
    }

    @Test
    void booking_existsOverlapping_detectsIntersectionsOnly() {
        RoomEntity room = room(venue("Kyiv"));
        CustomerEntity customer = customer("c@example.com");
        BookingEntity existing = booking(room, customer, T10, T12, BookingStatus.CONFIRMED);

        assertThat(bookingRepository.existsOverlapping(room.getId(), T10.plusHours(1), T12.plusHours(1), -1L,
                BookingStatus.CANCELLED)).isTrue();
        assertThat(bookingRepository.existsOverlapping(room.getId(), T12, T12.plusHours(1), -1L,
                BookingStatus.CANCELLED)).isFalse();
        assertThat(bookingRepository.existsOverlapping(room.getId(), T10, T12, existing.getId(),
                BookingStatus.CANCELLED)).isFalse();
    }

    @Test
    void booking_existsOverlapping_ignoresCancelledBookings() {
        RoomEntity room = room(venue("Kyiv"));
        CustomerEntity customer = customer("d@example.com");
        booking(room, customer, T10, T12, BookingStatus.CANCELLED);

        assertThat(bookingRepository.existsOverlapping(room.getId(), T10, T12, -1L, BookingStatus.CANCELLED))
                .isFalse();
    }

    @Test
    void review_finders_filterByRoomAndCustomer() {
        RoomEntity room = room(venue("Kyiv"));
        CustomerEntity customer = customer("e@example.com");
        ReviewEntity review = new ReviewEntity();
        review.setRoom(room);
        review.setCustomer(customer);
        review.setRating(5);
        review.setComment("great");
        em.persistAndFlush(review);

        assertThat(reviewRepository.findByRoomId(room.getId())).hasSize(1);
        assertThat(reviewRepository.existsByRoomId(room.getId())).isTrue();
        assertThat(reviewRepository.existsByCustomerId(customer.getId())).isTrue();
        assertThat(reviewRepository.existsByCustomerId(customer.getId() + 1)).isFalse();
    }
}
