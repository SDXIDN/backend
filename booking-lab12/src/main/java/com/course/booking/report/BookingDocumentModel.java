package com.course.booking.report;

import lombok.Builder;
import lombok.Value;

import java.util.List;

/**
 * DTO для друку (ЛР12 п.3): шаблон отримує не entity, а цей клас із готовими рядками.
 * Дати вже переведені в потрібну зону й відформатовані, суми пораховані й відформатовані в Java.
 */
@Value
@Builder
public class BookingDocumentModel {

    String documentTitle;
    String documentNumber;
    /** true для рахунку: показується строк оплати. */
    boolean invoice;
    String issuedAt;
    String dueDate;
    String zoneLabel;

    String venueName;
    String venueAddress;
    String venueCity;
    String roomName;
    String customerName;
    String customerEmail;

    String start;
    String end;
    String status;

    List<Line> lines;
    String subtotal;
    int discountPercent;
    boolean hasDiscount;
    String discountAmount;
    String total;
    String currency;

    @Value
    public static class Line {
        String description;
        String quantity;
        String unitPrice;
        String amount;
    }
}
