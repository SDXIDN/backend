package com.course.booking.report;

import com.openhtmltopdf.extend.FSSupplier;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

/**
 * Шрифти для PDF (ЛР12 п.4). Стандартні шрифти PDF (Helvetica тощо) не містять кирилиці, тому
 * шрифт із підтримкою української вбудовується в документ.
 *
 * <p>Наявність і придатність шрифтів перевіряється під час старту (fail-fast): якщо файлу немає або в ньому
 * немає українських літер, застосунок не запуститься, а не віддаватиме користувачам PDF із порожніми квадратиками.
 */
@Component
public class PdfFonts implements InitializingBean {

    /** Усі літери українського алфавіту в обох регістрах, цифри та типова пунктуація. */
    static final String SAMPLE = "АБВГҐДЕЄЖЗИІЇЙКЛМНОПРСТУФХЦЧШЩЬЮЯабвгґдеєжзиіїйклмнопрстуфхцчшщьюя0123456789№«»—";

    private final ReportProperties properties;

    public PdfFonts(ReportProperties properties) {
        this.properties = properties;
    }

    @Override
    public void afterPropertiesSet() {
        verify();
    }

    public void verify() {
        check(properties.fontRegular());
        check(properties.fontBold());
    }

    public FSSupplier<InputStream> regular() {
        return supplier(properties.fontRegular());
    }

    public FSSupplier<InputStream> bold() {
        return supplier(properties.fontBold());
    }

    private FSSupplier<InputStream> supplier(String path) {
        return () -> {
            try {
                return new ClassPathResource(path).getInputStream();
            } catch (IOException e) {
                throw new ReportGenerationException("Font is not available: " + path, e);
            }
        };
    }

    private void check(String path) {
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            throw new IllegalStateException("PDF font not found on classpath: '" + path
                    + "'. Put a TTF font with Cyrillic support there or change app.report.font-*");
        }
        try (InputStream in = resource.getInputStream(); PDDocument document = new PDDocument()) {
            PDType0Font font = PDType0Font.load(document, in, true);
            font.encode(SAMPLE); // кидає IllegalArgumentException, якщо для якоїсь літери немає гліфа
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("PDF font '" + path + "' cannot display Ukrainian text: " + e.getMessage(), e);
        } catch (IOException e) {
            throw new IllegalStateException("PDF font '" + path + "' cannot be loaded: " + e.getMessage(), e);
        }
    }
}
