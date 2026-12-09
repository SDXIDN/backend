package com.course.booking.report;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Обчислення сум виконується в Java (ЛР12 п.3), тому перевіряється окремо від шаблону. */
class BookingPricingTest {

    private static final LocalDateTime START = LocalDateTime.of(2030, 1, 1, 10, 0);

    @Test
    void hours_areRoundedUp_andNeverLessThanOne() {
        assertThat(BookingPricing.hours(START, START.plusMinutes(10))).isEqualTo(1);
        assertThat(BookingPricing.hours(START, START.plusMinutes(60))).isEqualTo(1);
        assertThat(BookingPricing.hours(START, START.plusMinutes(61))).isEqualTo(2);
        assertThat(BookingPricing.hours(START, START.plusHours(3).plusMinutes(30))).isEqualTo(4);
    }

    @Test
    void discount_dependsOnLoyaltyPoints() {
        assertThat(BookingPricing.discountPercent(0)).isZero();
        assertThat(BookingPricing.discountPercent(49)).isZero();
        assertThat(BookingPricing.discountPercent(50)).isEqualTo(5);
        assertThat(BookingPricing.discountPercent(100)).isEqualTo(10);
        assertThat(BookingPricing.discountPercent(500)).isEqualTo(15);
    }

    @Test
    void calculate_appliesDiscountAndRoundsHalfUp() {
        var result = BookingPricing.calculate(START, START.plusHours(3), new BigDecimal("99.99"), 100);

        assertThat(result.hours()).isEqualTo(3);
        assertThat(result.subtotal()).isEqualByComparingTo("299.97");
        assertThat(result.discountPercent()).isEqualTo(10);
        assertThat(result.discountAmount()).isEqualByComparingTo("30.00");
        assertThat(result.total()).isEqualByComparingTo("269.97");
    }

    @Test
    void calculate_withoutDiscount_totalEqualsSubtotal() {
        var result = BookingPricing.calculate(START, START.plusHours(2), new BigDecimal("150.50"), 0);

        assertThat(result.discountAmount()).isEqualByComparingTo("0.00");
        assertThat(result.total()).isEqualByComparingTo("301.00");
    }
}
