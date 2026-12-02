package com.course.booking;

import com.course.booking.booking.BookingEntity;
import com.course.booking.booking.BookingRepository;
import com.course.booking.booking.BookingService;
import com.course.booking.booking.BookingStatus;
import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerRepository;
import com.course.booking.demo.NPlusOneDemoService;
import com.course.booking.room.RoomEntity;
import com.course.booking.room.RoomRepository;
import com.course.booking.venue.VenueEntity;
import com.course.booking.venue.VenueRepository;
import com.course.booking.venue.VenueService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ЛР9 пп.4-5: N+1 доводиться кількістю SQL-запитів зі статистики Hibernate
 * (додатково SQL видно в консолі завдяки spring.jpa.show-sql=true).
 */
@SpringBootTest
@ActiveProfiles("h2")
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class NPlusOneTest {

    private static final int GROUP = 5;

    @Autowired
    private EntityManagerFactory emf;
    @Autowired
    private VenueRepository venueRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private NPlusOneDemoService demoService;
    @Autowired
    private VenueService venueService;
    @Autowired
    private BookingService bookingService;

    private Statistics statistics;

    @BeforeEach
    void createGraph() {
        statistics = emf.unwrap(SessionFactory.class).getStatistics();
        for (int i = 0; i < GROUP; i++) {
            VenueEntity venue = new VenueEntity();
            venue.setName("N+1 venue " + i);
            venue.setAddress("Street " + i);
            venue.setCity("Nplusone");
            venueRepository.save(venue);

            RoomEntity room = new RoomEntity();
            room.setName("N+1 room " + i);
            room.setCapacity(10);
            room.setHourlyPrice(new BigDecimal("50.00"));
            room.setVenue(venue);
            roomRepository.save(room);

            CustomerEntity customer = new CustomerEntity();
            customer.setFullName("N+1 customer " + i);
            customer.setEmail("nplusone." + System.nanoTime() + "." + i + "@example.com");
            customerRepository.save(customer);

            BookingEntity booking = new BookingEntity();
            booking.setRoom(room);
            booking.setCustomer(customer);
            booking.setStartTime(LocalDateTime.of(2030, 1, 1, 10, 0));
            booking.setEndTime(LocalDateTime.of(2030, 1, 1, 11, 0));
            booking.setStatus(BookingStatus.CONFIRMED);
            bookingRepository.save(booking);
        }
    }

    @Test
    void venuesWithRooms_naiveIsOnePlusN_fetchJoinIsOne() {
        long venues = venueRepository.count();

        statistics.clear();
        demoService.venuesNaive();
        long naive = statistics.getPrepareStatementCount();

        statistics.clear();
        venueService.findAllWithRooms();
        long optimized = statistics.getPrepareStatementCount();

        assertThat(naive).isEqualTo(1 + venues);
        assertThat(optimized).isEqualTo(1);
    }

    @Test
    void bookingsWithDetails_naiveIsOnePlusThreeN_fetchJoinNeedsSelectAndCountOnly() {
        // найновіші GROUP бронювань створені цим тестом: кожне має власні room, venue і customer
        PageRequest newest = PageRequest.of(0, GROUP, Sort.by(Sort.Direction.DESC, "id"));

        statistics.clear();
        demoService.bookingsNaive(newest);
        long naive = statistics.getPrepareStatementCount();

        statistics.clear();
        bookingService.findPageWithDetails(newest);
        long optimized = statistics.getPrepareStatementCount();

        // 1 select сторінки (+ count) і по 3 lazy-завантаження (room, venue, customer) на кожне бронювання
        assertThat(naive).isGreaterThanOrEqualTo(1 + 3L * GROUP);
        assertThat(optimized).isLessThanOrEqualTo(2);
    }
}
