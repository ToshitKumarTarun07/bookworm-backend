package com.bookworm.order.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record OrderDto(
        Long id, String status, OffsetDateTime placedAt, OffsetDateTime cancellableUntil,
        List<OrderItemDto> items, BigDecimal subtotal, BigDecimal tax, BigDecimal deliveryCharge,
        String couponCode, BigDecimal couponDiscount, int giftPointsRedeemed, BigDecimal totalAmount,
        ShippingAddressDto shippingAddress, LocalDate estimatedDelivery) {

    public record OrderItemDto(
            Long bookId, String title, String authorName, String format, String coverImageUrl,
            BigDecimal unitPrice, int quantity, BigDecimal lineTotal, LocalDate deliveryDate) {}

    public record ShippingAddressDto(
            String firstName, String lastName, String line1, String line2, String city, String state,
            String pinCode, String country, String phone) {}
}
