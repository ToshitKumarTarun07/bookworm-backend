package com.bookworm.common;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Estimated delivery = today + N days, where Sundays do not count and are never a delivery day. */
@Component
@RequiredArgsConstructor
public class DeliveryDateCalculator {

    private final Clock clock;

    public LocalDate estimate(int deliveryDays) {
        return estimate(LocalDate.now(clock), deliveryDays);
    }

    public LocalDate estimate(LocalDate from, int deliveryDays) {
        LocalDate date = from;
        int remaining = Math.max(deliveryDays, 0);
        while (remaining > 0) {
            date = date.plusDays(1);
            if (date.getDayOfWeek() != DayOfWeek.SUNDAY) {
                remaining--;
            }
        }
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date;
    }
}
