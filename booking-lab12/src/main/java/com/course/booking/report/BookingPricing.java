package com.course.booking.report;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Усі обчислення суми живуть тут, у Java (ЛР12 п.3), а не в шаблоні: шаблон лише друкує готові значення.
 *
 * <p>Правила: кількість годин округлюється вгору (мінімум 1); знижка залежить від балів лояльності клієнта:
 * від 500 балів 15%, від 100 балів 10%, від 50 балів 5%.
 */
public final class BookingPricing {

    private BookingPricing() {
    }

    public record Result(int hours, BigDecimal subtotal, int discountPercent, BigDecimal discountAmount, BigDecimal total) {
    }

    public static Result calculate(LocalDateTime start, LocalDateTime end, BigDecimal hourlyPrice, int loyaltyPoints) {
        int hours = hours(start, end);
        BigDecimal subtotal = hourlyPrice.multiply(BigDecimal.valueOf(hours)).setScale(2, RoundingMode.HALF_UP);
        int percent = discountPercent(loyaltyPoints);
        BigDecimal discount = subtotal.multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new Result(hours, subtotal, percent, discount, subtotal.subtract(discount));
    }

    public static int hours(LocalDateTime start, LocalDateTime end) {
        long minutes = Duration.between(start, end).toMinutes();
        return (int) Math.max(1, (minutes + 59) / 60);
    }

    public static int discountPercent(int loyaltyPoints) {
        if (loyaltyPoints >= 500) {
            return 15;
        }
        if (loyaltyPoints >= 100) {
            return 10;
        }
        return loyaltyPoints >= 50 ? 5 : 0;
    }
}
