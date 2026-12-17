package com.bookworm.cart.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CartItemDto(
        Long bookId, String title, String authorName, String format, String coverImageUrl,
        BigDecimal unitPrice, int quantity, BigDecimal lineTotal, boolean inStock,
        LocalDate estimatedDeliveryDate) {}
