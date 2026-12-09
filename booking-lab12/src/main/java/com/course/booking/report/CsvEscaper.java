package com.course.booking.report;

/**
 * Екранування комірки CSV (RFC 4180) і захист від CSV injection: значення, що починається з = + - @,
 * Excel виконав би як формулу, тому перед ним ставиться апостроф.
 */
final class CsvEscaper {

    private CsvEscaper() {
    }

    static String cell(String value) {
        if (value == null) {
            return "";
        }
        String safe = value;
        if (!safe.isEmpty() && "=+-@\t\r".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}
