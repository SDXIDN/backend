package com.course.booking.report;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import freemarker.template.Template;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * HTML-шаблон FreeMarker -> XHTML -> PDF (openhtmltopdf).
 *
 * <p>Документ повністю збирається в пам'яті й повертається лише якщо ВСІ кроки успішні.
 * Будь-яка помилка шаблону чи рендерингу перетворюється на ReportGenerationException, тому
 * контролер не встигає почати відповідь файлом (ЛР12 п.6).
 */
@Slf4j
@Service
public class PdfRenderer {

    static final String FONT_FAMILY = "DejaVuSans";

    private final freemarker.template.Configuration freeMarker;
    private final PdfFonts fonts;

    public PdfRenderer(freemarker.template.Configuration reportFreeMarker, PdfFonts fonts) {
        this.freeMarker = reportFreeMarker;
        this.fonts = fonts;
    }

    /** @param templateName ім'я шаблону без розширення (файл templates/pdf/NAME.ftlh), у шаблоні модель доступна як m */
    public byte[] render(String templateName, Object model) {
        String html = renderHtml(templateName, model);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useFont(fonts.regular(), FONT_FAMILY, 400, BaseRendererBuilder.FontStyle.NORMAL, true);
            builder.useFont(fonts.bold(), FONT_FAMILY, 700, BaseRendererBuilder.FontStyle.NORMAL, true);
            builder.withHtmlContent(html, null);
            builder.toStream(out);
            builder.run();
            byte[] pdf = out.toByteArray();
            if (pdf.length < 5 || !new String(pdf, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) {
                throw new ReportGenerationException("Renderer produced an invalid PDF for template " + templateName);
            }
            return pdf;
        } catch (ReportGenerationException e) {
            throw e;
        } catch (Exception e) {
            log.error("PDF rendering failed for template {}", templateName, e);
            throw new ReportGenerationException("PDF rendering failed for template " + templateName, e);
        }
    }

    String renderHtml(String templateName, Object model) {
        try (StringWriter writer = new StringWriter()) {
            Template template = freeMarker.getTemplate(templateName + ".ftlh");
            template.process(Map.of("m", model), writer);
            return writer.toString();
        } catch (Exception e) {
            log.error("Template processing failed for {}", templateName, e);
            throw new ReportGenerationException("Template processing failed for " + templateName, e);
        }
    }
}
