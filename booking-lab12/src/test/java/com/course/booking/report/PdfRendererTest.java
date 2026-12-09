package com.course.booking.report;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** ЛР12 пп.2, 4, 6: шаблон -> PDF, українській текст читається, помилки не дають файлу. */
class PdfRendererTest {

    private PdfRenderer renderer;

    @BeforeEach
    void setUp() {
        ReportProperties props = new ReportProperties(ZoneId.of("Europe/Kyiv"), "UAH", 2000, 7,
                "fonts/DejaVuSans.ttf", "fonts/DejaVuSans-Bold.ttf");
        PdfFonts fonts = new PdfFonts(props);
        fonts.verify();
        renderer = new PdfRenderer(new ReportConfig().reportFreeMarker(), fonts);
    }

    static BookingDocumentModel model() {
        return BookingDocumentModel.builder()
                .documentTitle("Підтвердження бронювання").documentNumber("BK-1").invoice(false)
                .issuedAt("05.12.2026 12:00").dueDate("12.12.2026").zoneLabel("Europe/Kyiv (UTC+02:00)")
                .venueName("Коворкінг «Хаб»").venueAddress("вул. Головна, 12").venueCity("Чернівці")
                .roomName("Блакитна кімната").customerName("Оксана Шевченко").customerEmail("oksana@example.com")
                .start("01.03.2044 12:00").end("01.03.2044 15:30").status("CONFIRMED")
                .lines(List.of(new BookingDocumentModel.Line("Оренда кімнати «Блакитна кімната»", "4 год", "250,00", "1 000,00")))
                .subtotal("1 000,00").discountPercent(0).hasDiscount(false).discountAmount("0,00")
                .total("1 000,00").currency("UAH").build();
    }

    static String text(byte[] pdf) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(document).replaceAll("\\s+", " ");
        }
    }

    @Test
    void render_producesPdfWithReadableUkrainianText() throws IOException {
        byte[] pdf = renderer.render("booking-document", model());

        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        String text = text(pdf);
        assertThat(text).contains("Підтвердження бронювання", "Оксана Шевченко", "Блакитна кімната",
                "Чернівці", "1 000,00", "Разом до сплати");
    }

    @Test
    void render_includesStylesFromSeparateFile() {
        String html = renderer.renderHtml("booking-document", model());

        assertThat(html).contains("<style").contains("font-family: 'DejaVuSans'");
    }

    @Test
    void templateError_throwsInsteadOfProducingHalfEmptyDocument() {
        assertThatThrownBy(() -> renderer.render("broken", model()))
                .isInstanceOf(ReportGenerationException.class)
                .hasMessageContaining("broken");
    }

    @Test
    void missingTemplate_throws() {
        assertThatThrownBy(() -> renderer.render("does-not-exist", model()))
                .isInstanceOf(ReportGenerationException.class);
    }

    @Test
    void malformedMarkup_throws() {
        assertThatThrownBy(() -> renderer.render("malformed", model()))
                .isInstanceOf(ReportGenerationException.class);
    }
}
