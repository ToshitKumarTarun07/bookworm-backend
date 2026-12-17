package com.bookworm.payment.dto;

import com.bookworm.order.dto.OrderDto;
import com.bookworm.shipment.dto.ShipmentDto;

/** Matches the purchase-success screen: purchased items, totals and delivery dates. */
public record PaymentConfirmationDto(String message, PaymentDto payment, OrderDto order, ShipmentDto shipment) {}
