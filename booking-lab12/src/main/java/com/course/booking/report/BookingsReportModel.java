package com.course.booking.report;

import lombok.Builder;
import lombok.Value;

import java.util.List;

/** DTO адміністративного PDF-звіту зі списком бронювань. */
@Value
@Builder
public class BookingsReportModel {

    String title;
    String period;
    String generatedAt;
    String zoneLabel;
    String currency;
    int rowCount;
    String totalAmount;
    List<Row> rows;

    @Value
    public static class Row {
        long id;
        String venue;
        String room;
        String customer;
        String start;
        String end;
        String status;
        String amount;
    }
}
