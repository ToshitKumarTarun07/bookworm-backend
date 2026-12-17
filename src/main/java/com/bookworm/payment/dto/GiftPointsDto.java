package com.bookworm.payment.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record GiftPointsDto(int balance, List<Entry> ledger) {
    public record Entry(Long id, Long orderId, int points, String type, String note, OffsetDateTime createdAt) {}
}
