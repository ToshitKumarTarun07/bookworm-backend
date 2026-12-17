package com.bookworm.order.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/** Row in the order-history list: thumbnails for the "Buy Again" strip plus status. */
public record OrderSummaryDto(
        Long id, String status, OffsetDateTime placedAt, BigDecimal totalAmount, int itemCount,
        boolean cancellable, List<Thumbnail> items) {

    public record Thumbnail(Long bookId, String title, String coverImageUrl, int quantity) {}
}
