package com.course.booking.report;

import com.course.booking.booking.BookingEntity;
import com.course.booking.customer.CustomerProfileRepository;
import com.course.booking.room.RoomEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Перетворює BookingEntity на DTO для друку. Має викликатися в транзакції (читає lazy-зв'язки).
 * Тут обчислюються дати в зоні друку, знижка та підсумки (ЛР12 п.3).
 */
@Component
@RequiredArgsConstructor
public class BookingDocumentFactory {

    private final CustomerProfileRepository profileRepository;
    private final ReportProperties properties;
    private final Clock clock;

    public BookingDocumentModel confirmation(BookingEntity booking) {
        return build(booking, "Підтвердження бронювання", "BK-" + booking.getId(), false);
    }

    public BookingDocumentModel invoice(BookingEntity booking) {
        return build(booking, "Рахунок на оплату", invoiceNumber(booking.getId()), true);
    }

    public static String invoiceNumber(Long bookingId) {
        return "INV-" + String.format("%07d", bookingId);
    }

    private BookingDocumentModel build(BookingEntity booking, String title, String number, boolean invoice) {
        RoomEntity room = booking.getRoom();
        int points = profileRepository.findById(booking.getCustomer().getId())
                .map(profile -> profile.getLoyaltyPoints()).orElse(0);
        BookingPricing.Result price = BookingPricing.calculate(
                booking.getStartTime(), booking.getEndTime(), room.getHourlyPrice(), points);

        Instant now = clock.instant();
        var zone = properties.zone();

        List<BookingDocumentModel.Line> lines = new ArrayList<>();
        lines.add(new BookingDocumentModel.Line(
                "Оренда кімнати «" + room.getName() + "»",
                price.hours() + " год",
                Formats.money(room.getHourlyPrice()),
                Formats.money(price.subtotal())));
        if (price.discountPercent() > 0) {
            lines.add(new BookingDocumentModel.Line(
                    "Знижка за програмою лояльності (" + price.discountPercent() + "%)",
                    "1", Formats.money(price.discountAmount().negate()), Formats.money(price.discountAmount().negate())));
        }

        return BookingDocumentModel.builder()
                .documentTitle(title)
                .documentNumber(number)
                .invoice(invoice)
                .issuedAt(Formats.dateTime(now, zone))
                .dueDate(Formats.date(now.plus(java.time.Duration.ofDays(properties.invoiceDueDays())), zone))
                .zoneLabel(Formats.zoneLabel(zone, now))
                .venueName(room.getVenue().getName())
                .venueAddress(room.getVenue().getAddress())
                .venueCity(room.getVenue().getCity())
                .roomName(room.getName())
                .customerName(booking.getCustomer().getFullName())
                .customerEmail(booking.getCustomer().getEmail())
                .start(Formats.dateTime(booking.getStartTime(), zone))
                .end(Formats.dateTime(booking.getEndTime(), zone))
                .status(booking.getStatus() == null ? "" : booking.getStatus().name())
                .lines(lines)
                .subtotal(Formats.money(price.subtotal()))
                .discountPercent(price.discountPercent())
                .hasDiscount(price.discountPercent() > 0)
                .discountAmount(Formats.money(price.discountAmount()))
                .total(Formats.money(price.total()))
                .currency(properties.currency())
                .build();
    }
}
