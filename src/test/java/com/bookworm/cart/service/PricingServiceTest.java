package com.bookworm.cart.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bookworm.cart.entity.Coupon;
import com.bookworm.cart.entity.DiscountType;
import com.bookworm.common.ApiException;
import com.bookworm.config.AppProperties;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class PricingServiceTest {

    private static final Instant NOW = Instant.parse("2025-07-01T10:00:00Z");
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final AppProperties props = new AppProperties(
            new AppProperties.Jwt("x".repeat(40), 60),
            new AppProperties.Pricing(new BigDecimal("0.12"), new BigDecimal("40"), new BigDecimal("499")),
            new AppProperties.GiftPoints(20, 100),
            new AppProperties.Orders(48, 30, 10));
    private final PricingService pricing = new PricingService(props, clock);

    private Coupon coupon(DiscountType type, String value, String min, String max, OffsetDateTime exp, boolean active) {
        Coupon c = new Coupon();
        c.setCode("X");
        c.setDiscountType(type);
        c.setDiscountValue(new BigDecimal(value));
        c.setMinOrderValue(new BigDecimal(min));
        c.setMaxDiscount(max == null ? null : new BigDecimal(max));
        c.setExpiresAt(exp);
        c.setActive(active);
        return c;
    }

    @Test
    void gstIsTwelvePercentOfSubtotal() {
        assertThat(pricing.tax(new BigDecimal("508"))).isEqualByComparingTo("60.96");
    }

    @Test
    void deliveryIsChargedBelowThresholdAndFreeAtOrAbove() {
        assertThat(pricing.deliveryCharge(new BigDecimal("498.99"))).isEqualByComparingTo("40");
        assertThat(pricing.deliveryCharge(new BigDecimal("499"))).isEqualByComparingTo("0");
        assertThat(pricing.deliveryCharge(new BigDecimal("508"))).isEqualByComparingTo("0");
    }

    @Test
    void emptyCartHasNoDeliveryCharge() {
        assertThat(pricing.deliveryCharge(BigDecimal.ZERO)).isEqualByComparingTo("0");
    }

    @Test
    void totalWithoutCouponMatchesCartWireframe() {
        // Joy of Minimalism 149 + The Path to Success 359 = 508 -> tax 60.96, free delivery
        var p = pricing.price(new BigDecimal("508"), null);
        assertThat(p.discount()).isEqualByComparingTo("0");
        assertThat(p.tax()).isEqualByComparingTo("60.96");
        assertThat(p.deliveryCharge()).isEqualByComparingTo("0");
        assertThat(p.total()).isEqualByComparingTo("568.96");
    }

    @Test
    void smallOrderPaysDeliveryAndTax() {
        var p = pricing.price(new BigDecimal("149"), null);
        assertThat(p.tax()).isEqualByComparingTo("17.88");
        assertThat(p.deliveryCharge()).isEqualByComparingTo("40");
        assertThat(p.total()).isEqualByComparingTo("206.88");
    }

    @Test
    void percentageCouponIsCappedByMaxDiscount() {
        var c = coupon(DiscountType.PERCENTAGE, "10", "200", "150", null, true);
        assertThat(pricing.couponDiscount(c, new BigDecimal("508"))).isEqualByComparingTo("50.80");
        assertThat(pricing.couponDiscount(c, new BigDecimal("5000"))).isEqualByComparingTo("150.00");
    }

    @Test
    void flatCouponAppliesButNeverExceedsSubtotal() {
        var c = coupon(DiscountType.FLAT, "50", "0", null, null, true);
        assertThat(pricing.couponDiscount(c, new BigDecimal("300"))).isEqualByComparingTo("50");
        assertThat(pricing.couponDiscount(c, new BigDecimal("30"))).isEqualByComparingTo("30");
    }

    @Test
    void discountReducesTaxableAmount() {
        var c = coupon(DiscountType.FLAT, "100", "0", null, null, true);
        var p = pricing.price(new BigDecimal("600"), c);
        assertThat(p.discount()).isEqualByComparingTo("100");
        assertThat(p.tax()).isEqualByComparingTo("60.00"); // 12% of 500
        assertThat(p.total()).isEqualByComparingTo("560.00");
    }

    @Test
    void inactiveCouponIsInvalid() {
        var c = coupon(DiscountType.FLAT, "50", "0", null, null, false);
        assertThatThrownBy(() -> pricing.validate(c, new BigDecimal("500")))
                .isInstanceOf(ApiException.class).extracting("code").isEqualTo("COUPON_INVALID");
    }

    @Test
    void nullCouponIsInvalid() {
        assertThatThrownBy(() -> pricing.validate(null, new BigDecimal("500")))
                .extracting("code").isEqualTo("COUPON_INVALID");
    }

    @Test
    void expiredCouponIsRejected() {
        var c = coupon(DiscountType.FLAT, "50", "0", null, OffsetDateTime.ofInstant(NOW.minusSeconds(1), ZoneOffset.UTC), true);
        assertThatThrownBy(() -> pricing.validate(c, new BigDecimal("500")))
                .extracting("code").isEqualTo("COUPON_EXPIRED");
    }

    @Test
    void minimumOrderValueIsEnforced() {
        var c = coupon(DiscountType.FLAT, "50", "300", null, null, true);
        assertThatThrownBy(() -> pricing.validate(c, new BigDecimal("299.99")))
                .extracting("code").isEqualTo("MIN_ORDER_NOT_MET");
        pricing.validate(c, new BigDecimal("300"));
    }
}
