package com.course.booking.report;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Форматування сум і дат для документів. Робиться в Java, щоб шаблон залишався простим. */
final class Formats {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private Formats() {
    }

    static String money(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.00", symbols).format(value);
    }

    /** У БД час зберігається як UTC (LocalDateTime без зони); тут він переводиться в зону друку. */
    static String dateTime(LocalDateTime utc, ZoneId zone) {
        return DATE_TIME.format(utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(zone));
    }

    static String dateTime(Instant instant, ZoneId zone) {
        return DATE_TIME.format(instant.atZone(zone));
    }

    static String date(Instant instant, ZoneId zone) {
        return DATE.format(instant.atZone(zone));
    }

    static String zoneLabel(ZoneId zone, Instant at) {
        return zone.getId() + " (UTC" + zone.getRules().getOffset(at) + ")";
    }
}
