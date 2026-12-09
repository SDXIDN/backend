package com.course.booking.report;

/** У звіті більше рядків, ніж дозволяє app.report.max-rows (ЛР12 п.5). */
public class ReportTooLargeException extends RuntimeException {

    public ReportTooLargeException(long rows, int limit) {
        super("The report would contain " + rows + " rows, but the limit is " + limit
                + ". Narrow the period with the 'from' and 'to' parameters.");
    }
}
