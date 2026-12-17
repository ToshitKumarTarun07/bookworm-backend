package com.bookworm.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateOrderRequest(@NotNull Long addressId, @Min(0) Integer giftPointsToRedeem) {}
