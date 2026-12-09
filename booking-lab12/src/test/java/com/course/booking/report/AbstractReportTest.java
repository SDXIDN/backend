package com.course.booking.report;

import com.course.booking.booking.BookingEntity;
import com.course.booking.booking.BookingRepository;
import com.course.booking.booking.BookingStatus;
import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerRepository;
import com.course.booking.room.RoomEntity;
import com.course.booking.room.RoomRepository;
import com.course.booking.venue.VenueEntity;
import com.course.booking.venue.VenueRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
abstract class AbstractReportTest {

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected VenueRepository venueRepository;
    @Autowired
    protected RoomRepository roomRepository;
    @Autowired
    protected CustomerRepository customerRepository;
    @Autowired
    protected BookingRepository bookingRepository;

    protected RoomEntity room(String venueName, String roomName, String hourlyPrice) {
        VenueEntity venue = new VenueEntity();
        venue.setName(venueName);
        venue.setAddress("вул. Тестова, 1");
        venue.setCity("Чернівці");
        venueRepository.save(venue);
        RoomEntity room = new RoomEntity();
        room.setName(roomName);
        room.setCapacity(10);
        room.setHourlyPrice(new BigDecimal(hourlyPrice));
        room.setVenue(venue);
        return roomRepository.save(room);
    }

    protected CustomerEntity customer(String fullName) {
        CustomerEntity customer = new CustomerEntity();
        customer.setFullName(fullName);
        customer.setEmail("report." + System.nanoTime() + "@example.com");
        return customerRepository.save(customer);
    }

    protected BookingEntity booking(RoomEntity room, CustomerEntity customer, LocalDateTime start, LocalDateTime end) {
        BookingEntity booking = new BookingEntity();
        booking.setRoom(room);
        booking.setCustomer(customer);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setStatus(BookingStatus.CONFIRMED);
        return bookingRepository.save(booking);
    }

    protected static int pageCount(byte[] pdf) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return document.getNumberOfPages();
        }
    }

    protected static String pageText(byte[] pdf, int page) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(page);
            stripper.setEndPage(page);
            return normalize(stripper.getText(document));
        }
    }

    protected static String text(byte[] pdf) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return normalize(new PDFTextStripper().getText(document));
        }
    }

    /** Перенос рядків у комірках не має впливати на перевірку тексту. */
    protected static String normalize(String text) {
        return text.replaceAll("\\s+", " ");
    }
}
