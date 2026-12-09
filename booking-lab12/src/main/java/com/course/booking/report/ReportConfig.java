package com.course.booking.report;

import freemarker.core.TemplateClassResolver;
import freemarker.template.TemplateExceptionHandler;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

@org.springframework.context.annotation.Configuration
public class ReportConfig {

    /**
     * Налаштування FreeMarker для звітів. Важливо для п.6: RETHROW_HANDLER кидає виняток при помилці в шаблоні
     * (за замовчуванням FreeMarker друкує помилку прямо в документ і продовжує, тобто виходить напівпорожній файл).
     */
    @Bean
    public freemarker.template.Configuration reportFreeMarker() {
        freemarker.template.Configuration cfg = new freemarker.template.Configuration(freemarker.template.Configuration.VERSION_2_3_34);
        cfg.setClassForTemplateLoading(ReportConfig.class, "/templates/pdf");
        cfg.setDefaultEncoding("UTF-8");
        cfg.setOutputEncoding("UTF-8");
        cfg.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        cfg.setLogTemplateExceptions(false);
        cfg.setWrapUncheckedExceptions(true);
        cfg.setFallbackOnNullLoopVariable(false);
        // шаблони не повинні мати змоги створювати довільні Java-об'єкти
        cfg.setNewBuiltinClassResolver(TemplateClassResolver.ALLOWS_NOTHING_RESOLVER);
        return cfg;
    }

    /** Годинник як бін, щоб час видачі документів можна було підмінити в тестах. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
