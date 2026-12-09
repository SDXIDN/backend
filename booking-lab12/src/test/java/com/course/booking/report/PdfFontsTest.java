package com.course.booking.report;

import org.junit.jupiter.api.Test;

import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** ЛР12 п.4: перевірка наявності шрифту з кирилицею під час старту. */
class PdfFontsTest {

    private static ReportProperties props(String regular, String bold) {
        return new ReportProperties(ZoneId.of("Europe/Kyiv"), "UAH", 2000, 7, regular, bold);
    }

    @Test
    void bundledFonts_supportUkrainianAlphabet() {
        assertThatCode(() -> new PdfFonts(props("fonts/DejaVuSans.ttf", "fonts/DejaVuSans-Bold.ttf")).verify())
                .doesNotThrowAnyException();
    }

    @Test
    void missingFont_failsFastWithClearMessage() {
        PdfFonts fonts = new PdfFonts(props("fonts/missing.ttf", "fonts/DejaVuSans-Bold.ttf"));

        assertThatThrownBy(fonts::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("fonts/missing.ttf");
    }

    @Test
    void notAFontFile_failsFast() {
        // application.properties існує на classpath, але це не шрифт
        PdfFonts fonts = new PdfFonts(props("application.properties", "fonts/DejaVuSans-Bold.ttf"));

        assertThatThrownBy(fonts::verify).isInstanceOf(IllegalStateException.class);
    }
}
