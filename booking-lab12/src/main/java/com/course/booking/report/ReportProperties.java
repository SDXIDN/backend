package com.course.booking.report;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.ZoneId;

/**
 * Налаштування звітів (ЛР12).
 *
 * @param zone           часова зона, у якій друкуються дати (у БД час зберігається в UTC)
 * @param currency       код валюти в документах
 * @param maxRows        максимум рядків в адмін-звіті; більше дає зрозумілу помилку 422
 * @param invoiceDueDays через скільки днів після видачі треба оплатити рахунок
 * @param fontRegular    classpath-шлях до звичайного шрифту з кирилицею
 * @param fontBold       classpath-шлях до жирного шрифту
 */
@ConfigurationProperties(prefix = "app.report")
public record ReportProperties(
        @DefaultValue("Europe/Kyiv") ZoneId zone,
        @DefaultValue("UAH") String currency,
        @DefaultValue("2000") int maxRows,
        @DefaultValue("7") int invoiceDueDays,
        @DefaultValue("fonts/DejaVuSans.ttf") String fontRegular,
        @DefaultValue("fonts/DejaVuSans-Bold.ttf") String fontBold) {
}
