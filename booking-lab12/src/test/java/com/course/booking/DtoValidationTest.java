package com.course.booking;

import com.course.booking.booking.BookingRequest;
import com.course.booking.customer.CustomerRequest;
import com.course.booking.review.ReviewRequest;
import com.course.booking.room.RoomRequest;
import com.course.booking.venue.VenueRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class DtoValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void init() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    @Test
    void venueRequest_blankFields_haveThreeViolations() {
        assertThat(validator.validate(new VenueRequest(" ", "", null))).hasSize(3);
    }

    @Test
    void venueRequest_valid_hasNoViolations() {
        assertThat(validator.validate(new VenueRequest("Hall", "Main 1", "Kyiv"))).isEmpty();
    }

    @Test
    void customerRequest_badEmailAndPhone_hasTwoViolations() {
        assertThat(validator.validate(new CustomerRequest("Ann", "not-an-email", "abc"))).hasSize(2);
    }

    @Test
    void customerRequest_emptyRequiredFields_areRejected() {
        assertThat(validator.validate(new CustomerRequest("", "", null))).isNotEmpty();
    }

    @Test
    void customerRequest_validWithoutPhone_isOk() {
        assertThat(validator.validate(new CustomerRequest("Ann", "ann@example.com", null))).isEmpty();
    }

    @Test
    void roomRequest_outOfRangeValues_areRejected() {
        assertThat(validator.validate(new RoomRequest("A", 0, new BigDecimal("-1"), null))).hasSize(3);
    }

    @Test
    void roomRequest_tooManyDecimals_isRejected() {
        assertThat(validator.validate(new RoomRequest("A", 5, new BigDecimal("10.123"), 1L))).hasSize(1);
    }

    @Test
    void roomRequest_valid_isOk() {
        assertThat(validator.validate(new RoomRequest("A", 10, new BigDecimal("99.99"), 1L))).isEmpty();
    }

    @Test
    void bookingRequest_missingRequiredFields_haveFourViolations() {
        assertThat(validator.validate(new BookingRequest(null, null, null, null, null))).hasSize(4);
    }

    @Test
    void bookingRequest_valid_isOk() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 1, 10, 0);

        assertThat(validator.validate(new BookingRequest(1L, 1L, start, start.plusHours(1), null))).isEmpty();
    }

    @Test
    void reviewRequest_ratingAboveFive_isRejected() {
        assertThat(validator.validate(new ReviewRequest(1L, 1L, 6, null))).hasSize(1);
    }

    @Test
    void reviewRequest_missingIds_areRejected() {
        assertThat(validator.validate(new ReviewRequest(null, null, 3, "ok"))).hasSize(2);
    }
}
