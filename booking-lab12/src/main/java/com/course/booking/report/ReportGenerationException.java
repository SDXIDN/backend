package com.course.booking.report;

/** Помилка шаблону або рендерингу: клієнт отримує помилку, а не напівпорожній файл (ЛР12 п.6). */
public class ReportGenerationException extends RuntimeException {

    public ReportGenerationException(String message, Throwable cause) {
        super(message, cause);
    }

    public ReportGenerationException(String message) {
        super(message);
    }
}
