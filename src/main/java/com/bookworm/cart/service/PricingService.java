package com.bookworm.cart.service;

import com.bookworm.cart.entity.Coupon;
import com.bookworm.cart.entity.DiscountType;
import com.bookworm.common.ApiException;
import com.bookworm.config.AppProperties;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Single home for every pricing rule:
 * <ul>
 *   <li>coupon discount (percentage with optional cap, or flat), subject to active/expiry/min-order</li>
 *   <li>GST on (subtotal - discount)</li>
 *   <li>delivery: free when subtotal >= threshold, otherwise a flat charge</li>
 *   <li>total = subtotal - discount + tax + delivery</li>
 * </ul>
 * All amounts are INR, scale 2, HALF_UP.
 */
@Service
@RequiredArgsConstructor
public class PricingService {

    private final AppProperties props;
    private final Clock clock;

    public record Pricing(BigDecimal subtotal, BigDecimal discount, BigDecimal tax, BigDecimal deliveryCharge,
                          BigDecimal total) {}

    public Pricing price(BigDecimal subtotal, Coupon coupon) {
        subtotal = money(subtotal);
        BigDecimal discount = coupon == null ? BigDecimal.ZERO.setScale(2) : couponDiscount(coupon, subtotal);
        BigDecimal tax = tax(subtotal.subtract(discount));
        BigDecimal delivery = deliveryCharge(subtotal);
        BigDecimal total = subtotal.subtract(discount).add(tax).add(delivery);
        return new Pricing(subtotal, discount, tax, delivery, total);
    }

    public BigDecimal tax(BigDecimal taxableAmount) {
        return money(taxableAmount.multiply(props.pricing().gstRate()));
    }

    public BigDecimal deliveryCharge(BigDecimal subtotal) {
        if (subtotal.signum() == 0) return BigDecimal.ZERO.setScale(2);
        return subtotal.compareTo(props.pricing().freeDeliveryThreshold()) >= 0
                ? BigDecimal.ZERO.setScale(2)
                : money(props.pricing().deliveryCharge());
    }

    /** Validates the coupon against the subtotal and returns the discount (never more than the subtotal). */
    public BigDecimal couponDiscount(Coupon coupon, BigDecimal subtotal) {
        validate(coupon, subtotal);
        BigDecimal discount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = money(subtotal.multiply(coupon.getDiscountValue()).divide(BigDecimal.valueOf(100), 4,
                    RoundingMode.HALF_UP));
            if (coupon.getMaxDiscount() != null && discount.compareTo(coupon.getMaxDiscount()) > 0) {
                discount = money(coupon.getMaxDiscount());
            }
        } else {
            discount = money(coupon.getDiscountValue());
        }
        return discount.min(subtotal);
    }

    public void validate(Coupon coupon, BigDecimal subtotal) {
        if (coupon == null || !coupon.isActive()) {
            throw ApiException.unprocessable("COUPON_INVALID", "Coupon is not valid");
        }
        if (coupon.getExpiresAt() != null && !coupon.getExpiresAt().isAfter(OffsetDateTime.now(clock))) {
            throw ApiException.unprocessable("COUPON_EXPIRED", "Coupon has expired");
        }
        if (subtotal.compareTo(coupon.getMinOrderValue()) < 0) {
            throw ApiException.unprocessable("MIN_ORDER_NOT_MET",
                    "Minimum order value for this coupon is " + coupon.getMinOrderValue().setScale(2));
        }
    }

    private static BigDecimal money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
