package com.bookworm.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bookworm")
public record AppProperties(Jwt jwt, Pricing pricing, GiftPoints giftPoints, Orders orders) {

    public record Jwt(String secret, long expirationMinutes) {}

    /** gstRate e.g. 0.12; free delivery when subtotal is at or above the threshold. */
    public record Pricing(BigDecimal gstRate, BigDecimal deliveryCharge, BigDecimal freeDeliveryThreshold) {}

    /** 1 point = INR 1. earnPerRupees: one point earned per this many rupees spent. */
    public record GiftPoints(int maxRedeemPercent, int earnPerRupees) {}

    public record Orders(int cancelWindowHours, int pendingExpiryMinutes, int maxQuantity) {}
}
