package com.course.booking.report;

import com.course.booking.booking.BookingEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** ЛР12 п.6: помилка рендерингу дає помилку клієнту, а не напівпорожній файл. */
class ReportFailureTest extends AbstractReportTest {

    @MockitoBean
    private PdfRenderer renderer;
    @Autowired
    private GeneratedDocumentRepository documentRepository;

    @Test
    void renderingFailure_returnsJsonError_notAPdf() throws Exception {
        BookingEntity booking = booking(room("Fail хол", "Fail room", "10.00"), customer("Fail клієнт"),
                LocalDateTime.of(2048, 1, 1, 10, 0), LocalDateTime.of(2048, 1, 1, 11, 0));
        when(renderer.render(anyString(), any())).thenThrow(new ReportGenerationException("boom"));

        MvcResult result = mvc.perform(get("/api/v1/bookings/" + booking.getId() + "/confirmation.pdf")
                        .accept("application/pdf"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.status").value(500))
                .andReturn();

        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body).doesNotContain("%PDF").doesNotContain("boom");
    }

    @Test
    void failedInvoice_isNotStored() throws Exception {
        BookingEntity booking = booking(room("Fail хол 2", "Fail room 2", "10.00"), customer("Fail клієнт 2"),
                LocalDateTime.of(2048, 2, 1, 10, 0), LocalDateTime.of(2048, 2, 1, 11, 0));
        when(renderer.render(anyString(), any())).thenThrow(new ReportGenerationException("boom"));

        mvc.perform(get("/api/v1/bookings/" + booking.getId() + "/invoice.pdf")).andExpect(status().isInternalServerError());
        assertThat(documentRepository.findByDocTypeAndDocKey("INVOICE", String.valueOf(booking.getId()))).isEmpty();
        mvc.perform(get("/api/v1/admin/reports/bookings.pdf").param("from", "2048-02-01").param("to", "2048-02-01")
                        .with(httpBasic("admin", "admin")))
                .andExpect(status().isInternalServerError());
    }
}
