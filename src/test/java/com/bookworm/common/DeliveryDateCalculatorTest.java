package com.bookworm.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class DeliveryDateCalculatorTest {

    private final DeliveryDateCalculator calc = new DeliveryDateCalculator(Clock.systemUTC());

    @Test
    void skipsSundays() {
        LocalDate friday = LocalDate.of(2025, 7, 18);
        assertThat(friday.getDayOfWeek()).isEqualTo(DayOfWeek.FRIDAY);
        // Sat(1), Sun skipped, Mon(2), Tue(3)
        assertThat(calc.estimate(friday, 3)).isEqualTo(LocalDate.of(2025, 7, 22));
    }

    @Test
    void neverReturnsSunday() {
        LocalDate saturday = LocalDate.of(2025, 7, 19);
        for (int days = 0; days < 15; days++) {
            assertThat(calc.estimate(saturday, days).getDayOfWeek()).isNotEqualTo(DayOfWeek.SUNDAY);
        }
    }

    @Test
    void zeroDaysOnSundayMovesToMonday() {
        assertThat(calc.estimate(LocalDate.of(2025, 7, 20), 0)).isEqualTo(LocalDate.of(2025, 7, 21));
    }

    @Test
    void usesClockForToday() {
        Clock fixed = Clock.fixed(java.time.Instant.parse("2025-07-17T08:00:00Z"), ZoneOffset.UTC);
        assertThat(new DeliveryDateCalculator(fixed).estimate(1)).isEqualTo(LocalDate.of(2025, 7, 18));
    }
}
