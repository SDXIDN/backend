package com.course.booking.report;

import com.course.booking.booking.BookingEntity;
import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerProfileRequest;
import com.course.booking.customer.CustomerProfileService;
import com.course.booking.room.RoomEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReportApiTest extends AbstractReportTest {

    /** Керований годинник: дозволяє довести, що збережений рахунок не генерується повторно. */
    static class MutableClock extends Clock {
        private volatile Instant now = Instant.parse("2044-01-10T08:00:00Z");

        void set(Instant instant) {
            this.now = instant;
        }

        void advance(Duration duration) {
            this.now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock();
        }
    }

    @Autowired
    private MutableClock clock;
    @Autowired
    private CustomerProfileService profileService;
    @Autowired
    private GeneratedDocumentRepository documentRepository;

    private BookingEntity sampleBooking() {
        RoomEntity room = room("Коворкінг Хаб", "Блакитна кімната", "100.00");
        CustomerEntity customer = customer("Оксана Шевченко");
        // профіль створюється через сервіс: @MapsId потребує керованого (managed) клієнта в транзакції
        profileService.upsert(customer.getId(), new CustomerProfileRequest("uk", 120, null));
        // 10:00-12:30 UTC = 3 години (округлення вгору), у Києві взимку це 12:00-14:30
        return booking(room, customer, LocalDateTime.of(2044, 3, 1, 10, 0), LocalDateTime.of(2044, 3, 1, 12, 30));
    }

    @Test
    void confirmation_isPdfWithUkrainianTextZoneAndDiscountComputedInJava() throws Exception {
        BookingEntity booking = sampleBooking();

        MvcResult result = mvc.perform(get("/api/v1/bookings/" + booking.getId() + "/confirmation.pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn();

        byte[] pdf = result.getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        String text = text(pdf);
        assertThat(text).contains("Підтвердження бронювання", "Оксана Шевченко", "Блакитна кімната", "Коворкінг Хаб");
        assertThat(text).contains("01.03.2044 12:00");      // зона Europe/Kyiv, а не UTC
        assertThat(text).contains("300,00").contains("30,00").contains("270,00"); // 3 год x 100, знижка 10%
        assertThat(text).contains("Сторінка 1 з 1");
    }

    @Test
    void confirmation_unknownBooking_is404Json() throws Exception {
        mvc.perform(get("/api/v1/bookings/987654/confirmation.pdf"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void invoice_isIdempotent_storedDocumentIsReturnedInsteadOfNewOne() throws Exception {
        BookingEntity booking = sampleBooking();
        clock.set(Instant.parse("2044-01-10T08:00:00Z"));

        MvcResult first = mvc.perform(get("/api/v1/bookings/" + booking.getId() + "/invoice.pdf"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Document-Source", "GENERATED"))
                .andReturn();

        clock.advance(Duration.ofDays(1)); // якби документ генерувався знову, дата видачі була б іншою
        MvcResult second = mvc.perform(get("/api/v1/bookings/" + booking.getId() + "/invoice.pdf"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Document-Source", "STORED"))
                .andReturn();

        byte[] firstPdf = first.getResponse().getContentAsByteArray();
        byte[] secondPdf = second.getResponse().getContentAsByteArray();
        assertThat(secondPdf).isEqualTo(firstPdf);
        assertThat(second.getResponse().getHeader("X-Document-Sha256"))
                .isEqualTo(first.getResponse().getHeader("X-Document-Sha256"));
        String text = text(secondPdf);
        assertThat(text).contains("Рахунок на оплату", BookingDocumentFactory.invoiceNumber(booking.getId()));
        assertThat(text).contains("10.01.2044").doesNotContain("11.01.2044");
        // дата виділена жирним, тому порядок слів у видобутому тексті може відрізнятися
        assertThat(text).contains("Оплатити до").contains("17.01.2044");
        assertThat(documentRepository.findByDocTypeAndDocKey("INVOICE", String.valueOf(booking.getId()))).isPresent();
    }

    @Test
    void adminPdf_hasPageNumbersAndRepeatedTableHeaderOnEveryPage() throws Exception {
        RoomEntity room = room("Звітний хол", "Room R", "50.00");
        CustomerEntity customer = customer("Клієнт Звіту");
        LocalDateTime day = LocalDateTime.of(2045, 6, 1, 0, 0);
        for (int i = 0; i < 60; i++) {
            booking(room, customer, day.plusMinutes(20L * i), day.plusMinutes(20L * i + 15));
        }

        MvcResult result = mvc.perform(get("/api/v1/admin/reports/bookings.pdf")
                        .param("from", "2045-06-01").param("to", "2045-06-01")
                        .with(httpBasic("admin", "admin")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn();

        byte[] pdf = result.getResponse().getContentAsByteArray();
        int pages = pageCount(pdf);
        assertThat(pages).isGreaterThanOrEqualTo(2);
        for (int page = 1; page <= pages; page++) {
            String text = pageText(pdf, page);
            assertThat(text).as("header on page " + page).contains("Заклад").contains("Кімната");
            assertThat(text).as("page number " + page).contains("Сторінка " + page + " з " + pages);
        }
        assertThat(text(pdf)).contains("Звіт про бронювання").contains("Рядків: 60");
    }

    @Test
    void adminReports_requireAdmin() throws Exception {
        mvc.perform(get("/api/v1/admin/reports/bookings.pdf")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/reports/bookings.pdf").with(httpBasic("user", "user")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/reports/bookings.csv").with(httpBasic("user", "user")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/reports/bookings.pdf").param("from", "2045-06-02").param("to", "2045-06-01")
                        .with(httpBasic("admin", "admin")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void csv_isUtf8WithBomEscapedAndProtectedFromFormulaInjection() throws Exception {
        RoomEntity room = room("CSV хол", "Кімната CSV", "100.00");
        CustomerEntity comma = customer("Іваненко, Петро");
        CustomerEntity formula = customer("=HYPERLINK(\"http://evil\")");
        booking(room, comma, LocalDateTime.of(2046, 7, 1, 10, 0), LocalDateTime.of(2046, 7, 1, 11, 0));
        booking(room, formula, LocalDateTime.of(2046, 7, 1, 12, 0), LocalDateTime.of(2046, 7, 1, 14, 0));

        MvcResult result = mvc.perform(get("/api/v1/admin/reports/bookings.csv")
                        .param("from", "2046-07-01").param("to", "2046-07-01")
                        .with(httpBasic("admin", "admin")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn();

        String csv = new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(csv).startsWith("\uFEFFid,venue,room,customer,email,start,end,status,amount_without_discount");
        assertThat(csv.lines().count()).isEqualTo(3);
        assertThat(csv).contains("\"Іваненко, Петро\"");
        assertThat(csv).contains("\"'=HYPERLINK(\"\"http://evil\"\")\"");
        assertThat(csv).contains("01.07.2046 13:00"); // літній час у Києві: UTC+3
    }

}
