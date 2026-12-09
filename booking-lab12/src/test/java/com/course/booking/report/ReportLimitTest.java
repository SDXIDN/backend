package com.course.booking.report;

import com.course.booking.customer.CustomerEntity;
import com.course.booking.room.RoomEntity;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** ЛР12 п.5: ліміт рядків береться з конфігурації. */
@TestPropertySource(properties = "app.report.max-rows=2")
class ReportLimitTest extends AbstractReportTest {

    @Test
    void tooManyRows_returnsClearError_notAFile() throws Exception {
        RoomEntity room = room("Limit хол", "Limit room", "10.00");
        CustomerEntity customer = customer("Limit клієнт");
        for (int i = 0; i < 3; i++) {
            booking(room, customer, LocalDateTime.of(2047, 8, 1, 8 + i, 0), LocalDateTime.of(2047, 8, 1, 9 + i, 0));
        }

        mvc.perform(get("/api/v1/admin/reports/bookings.pdf").param("from", "2047-08-01").param("to", "2047-08-01")
                        .with(httpBasic("admin", "admin")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message", containsString("limit is 2")));
    }

    @Test
    void withinLimit_returnsPdf() throws Exception {
        RoomEntity room = room("Limit хол 2", "Limit room 2", "10.00");
        CustomerEntity customer = customer("Limit клієнт 2");
        for (int i = 0; i < 2; i++) {
            booking(room, customer, LocalDateTime.of(2047, 9, 1, 8 + i, 0), LocalDateTime.of(2047, 9, 1, 9 + i, 0));
        }

        mvc.perform(get("/api/v1/admin/reports/bookings.pdf").param("from", "2047-09-01").param("to", "2047-09-01")
                        .with(httpBasic("admin", "admin")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"));
    }
}
