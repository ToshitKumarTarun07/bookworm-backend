package com.bookworm.payment.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PaymentDto(
        Long id, Long orderId, String method, String status, BigDecimal amount, String maskedInstrument,
        String gatewayReference, String failureReason, OffsetDateTime createdAt) {}
