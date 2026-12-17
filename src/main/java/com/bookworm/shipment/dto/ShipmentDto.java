package com.bookworm.shipment.dto;

import java.time.LocalDate;

public record ShipmentDto(Long orderId, String status, String carrier, String trackingNumber, LocalDate estimatedDelivery) {}
