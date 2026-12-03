package com.course.booking;

import com.course.booking.booking.BookingAttemptEntity;
import com.course.booking.booking.BookingAttemptOutcome;
import com.course.booking.booking.BookingAttemptRepository;
import com.course.booking.booking.BookingAttemptService;
import com.course.booking.booking.BookingDto;
import com.course.booking.booking.BookingRepository;
import com.course.booking.booking.BookingRequest;
import com.course.booking.booking.BookingService;
import com.course.booking.common.ConflictException;
import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerRepository;
import com.course.booking.room.RoomEntity;
import com.course.booking.room.RoomRepository;
import com.course.booking.venue.VenueEntity;
import com.course.booking.venue.VenueRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.IllegalTransactionStateException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * ЛР9 п.6: Propagation. Клас НЕ транзакційний, щоб бачити реальні межі транзакцій сервісів.
 */
@SpringBootTest
@ActiveProfiles("h2")
class TransactionPropagationTest {

    private static final LocalDateTime START = LocalDateTime.of(2031, 3, 1, 10, 0);
    private static final LocalDateTime END = LocalDateTime.of(2031, 3, 1, 12, 0);

    @Autowired
    private VenueRepository venueRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private BookingService bookingService;
    @Autowired
    private BookingAttemptService attemptService;
    @Autowired
    private BookingAttemptRepository attemptRepository;

    private RoomEntity room() {
        VenueEntity venue = new VenueEntity();
        venue.setName("Tx venue");
        venue.setAddress("Tx street");
        venue.setCity("Tx");
        venueRepository.save(venue);
        RoomEntity room = new RoomEntity();
        room.setName("Tx room");
        room.setCapacity(5);
        room.setHourlyPrice(new BigDecimal("10.00"));
        room.setVenue(venue);
        return roomRepository.save(room);
    }

    private CustomerEntity customer() {
        CustomerEntity customer = new CustomerEntity();
        customer.setFullName("Tx customer");
        customer.setEmail("tx." + System.nanoTime() + "@example.com");
        return customerRepository.save(customer);
    }

    @Test
    void mandatory_recordSuccessWithoutTransaction_isRejected() {
        assertThatThrownBy(() -> attemptService.recordSuccess(1L, 1L, 1L))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void successfulBooking_writesSuccessAttemptInSameTransaction() {
        RoomEntity room = room();
        CustomerEntity customer = customer();

        BookingDto created = bookingService.create(new BookingRequest(room.getId(), customer.getId(), START, END, null));

        List<BookingAttemptEntity> attempts = attemptRepository.findByRoomIdOrderByIdAsc(room.getId());
        assertThat(attempts).hasSize(1);
        assertThat(attempts.get(0).getOutcome()).isEqualTo(BookingAttemptOutcome.SUCCESS);
        assertThat(attempts.get(0).getBookingId()).isEqualTo(created.id());
    }

    @Test
    void requiresNew_failedAttemptIsLoggedEvenThoughBookingRollsBack() {
        RoomEntity room = room();
        CustomerEntity customer = customer();
        bookingService.create(new BookingRequest(room.getId(), customer.getId(), START, END, null));

        // перетин у часі -> ConflictException -> rollback транзакції бронювання
        assertThatThrownBy(() -> bookingService.create(
                new BookingRequest(room.getId(), customer.getId(), START.plusHours(1), END.plusHours(1), null)))
                .isInstanceOf(ConflictException.class);

        List<BookingAttemptEntity> attempts = attemptRepository.findByRoomIdOrderByIdAsc(room.getId());
        assertThat(attempts).extracting(BookingAttemptEntity::getOutcome)
                .containsExactly(BookingAttemptOutcome.SUCCESS, BookingAttemptOutcome.FAILED);
        assertThat(attempts.get(1).getMessage()).contains("already booked");
        assertThat(bookingRepository.findByRoomId(room.getId())).hasSize(1);
    }
}
