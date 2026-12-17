package com.bookworm.cart.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartDto(
        List<CartItemDto> items, int itemCount, BigDecimal subtotal, BigDecimal tax, BigDecimal deliveryCharge,
        BigDecimal discount, String couponCode, BigDecimal total) {}
