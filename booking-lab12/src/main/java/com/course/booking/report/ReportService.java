package com.course.booking.report;

import com.course.booking.booking.BookingEntity;
import com.course.booking.booking.BookingRepository;
import com.course.booking.room.RoomEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Адміністративні звіти по бронюваннях: PDF (з лімітом) і CSV (потоково, без обмеження обсягу).
 */
@Service
public class ReportService {

    private static final LocalDateTime MIN = LocalDateTime.of(1900, 1, 1, 0, 0);
    private static final LocalDateTime MAX = LocalDateTime.of(9999, 12, 31, 0, 0);
    private static final int CSV_FETCH_SIZE = 500;

    private final BookingRepository bookingRepository;
    private final PdfRenderer renderer;
    private final ReportProperties properties;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate readOnlyTx;
    private final Clock clock;

    public ReportService(BookingRepository bookingRepository, PdfRenderer renderer, ReportProperties properties,
                         JdbcTemplate jdbc, PlatformTransactionManager transactionManager, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.renderer = renderer;
        this.properties = properties;
        this.jdbc = jdbc;
        this.readOnlyTx = new TransactionTemplate(transactionManager);
        this.readOnlyTx.setReadOnly(true);
        this.clock = clock;
    }

    /** ЛР12 п.5: PDF зі списком; якщо рядків більше за app.report.max-rows, повертається зрозуміла помилка. */
    public byte[] bookingsPdf(LocalDate from, LocalDate to) {
        validate(from, to);
        LocalDateTime fromTs = from == null ? MIN : from.atStartOfDay();
        LocalDateTime toTs = to == null ? MAX : to.plusDays(1).atStartOfDay();

        long count = bookingRepository.countForReport(fromTs, toTs);
        if (count > properties.maxRows()) {
            throw new ReportTooLargeException(count, properties.maxRows());
        }
        BookingsReportModel model = readOnlyTx.execute(status -> {
            List<BookingEntity> bookings = bookingRepository.findForReport(fromTs, toTs);
            if (bookings.size() > properties.maxRows()) {
                throw new ReportTooLargeException(bookings.size(), properties.maxRows());
            }
            return buildModel(bookings, from, to);
        });
        return renderer.render("bookings-report", model);
    }

    private BookingsReportModel buildModel(List<BookingEntity> bookings, LocalDate from, LocalDate to) {
        var zone = properties.zone();
        Instant now = clock.instant();
        BigDecimal total = BigDecimal.ZERO;
        List<BookingsReportModel.Row> rows = new java.util.ArrayList<>();
        for (BookingEntity b : bookings) {
            RoomEntity room = b.getRoom();
            BigDecimal amount = BookingPricing.calculate(b.getStartTime(), b.getEndTime(), room.getHourlyPrice(), 0).subtotal();
            total = total.add(amount);
            rows.add(new BookingsReportModel.Row(b.getId(), room.getVenue().getName(), room.getName(),
                    b.getCustomer().getFullName(), Formats.dateTime(b.getStartTime(), zone),
                    Formats.dateTime(b.getEndTime(), zone), b.getStatus() == null ? "" : b.getStatus().name(),
                    Formats.money(amount)));
        }
        String period = (from == null && to == null) ? "весь час"
                : (from == null ? "до " + to : (to == null ? "від " + from : from + " — " + to));
        return BookingsReportModel.builder()
                .title("Звіт про бронювання")
                .period(period)
                .generatedAt(Formats.dateTime(now, zone))
                .zoneLabel(Formats.zoneLabel(zone, now))
                .currency(properties.currency())
                .rowCount(rows.size())
                .totalAmount(Formats.money(total))
                .rows(rows)
                .build();
    }

    /**
     * CSV для таблиць (Excel тощо). Дані читаються курсором (fetchSize) і одразу пишуться у вихідний потік,
     * тому пам'ять не залежить від обсягу даних і сервіс не зупиняється на великих вивантаженнях.
     */
    public void writeBookingsCsv(OutputStream out, LocalDate from, LocalDate to) {
        validate(from, to);
        LocalDateTime fromTs = from == null ? MIN : from.atStartOfDay();
        LocalDateTime toTs = to == null ? MAX : to.plusDays(1).atStartOfDay();
        var zone = properties.zone();
        try {
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8), 1 << 16);
            writer.write('\uFEFF'); // BOM: Excel розпізнає UTF-8 і кирилицю
            writer.write("id,venue,room,customer,email,start,end,status,amount_without_discount\n");
            readOnlyTx.executeWithoutResult(status -> jdbc.query(connection -> {
                PreparedStatement ps = connection.prepareStatement("""
                        select b.id, v.name, r.name, c.full_name, c.email, b.start_time, b.end_time, b.status, r.hourly_price
                        from bookings b
                        join rooms r on r.id = b.room_id
                        join venues v on v.id = r.venue_id
                        join customers c on c.id = b.customer_id
                        where b.start_time >= ? and b.start_time < ?
                        order by b.start_time, b.id
                        """, ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY);
                ps.setFetchSize(CSV_FETCH_SIZE);
                ps.setTimestamp(1, Timestamp.valueOf(fromTs));
                ps.setTimestamp(2, Timestamp.valueOf(toTs));
                return ps;
            }, (RowCallbackHandler) rs -> writeCsvRow(writer, rs, zone)));
            writer.flush();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void writeCsvRow(BufferedWriter writer, ResultSet rs, java.time.ZoneId zone) throws SQLException {
        try {
            LocalDateTime start = rs.getTimestamp(6).toLocalDateTime();
            LocalDateTime end = rs.getTimestamp(7).toLocalDateTime();
            BigDecimal amount = BookingPricing.calculate(start, end, rs.getBigDecimal(9), 0).subtotal();
            writer.write(String.join(",",
                    String.valueOf(rs.getLong(1)),
                    CsvEscaper.cell(rs.getString(2)),
                    CsvEscaper.cell(rs.getString(3)),
                    CsvEscaper.cell(rs.getString(4)),
                    CsvEscaper.cell(rs.getString(5)),
                    Formats.dateTime(start, zone),
                    Formats.dateTime(end, zone),
                    CsvEscaper.cell(rs.getString(8)),
                    amount.toPlainString()));
            writer.write('\n');
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void validate(LocalDate from, LocalDate to) {
        if (from != null && to != null && to.isBefore(from)) {
            throw new IllegalArgumentException("'to' must not be before 'from'");
        }
    }
}
