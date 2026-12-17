package com.bookworm.shipment.service;

import com.bookworm.common.ApiException;
import com.bookworm.order.repository.OrderRepository;
import com.bookworm.shipment.dto.ShipmentDto;
import com.bookworm.shipment.entity.Shipment;
import com.bookworm.shipment.repository.ShipmentRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ShipmentService {

    private static final String CARRIER = "BookWorm Express";

    private final ShipmentRepository shipments;
    private final OrderRepository orders;
    private final Clock clock;

    /** Called by PaymentService in the payment transaction. */
    @Transactional
    public Shipment create(Long orderId, LocalDate estimatedDelivery) {
        Shipment s = new Shipment();
        s.setOrderId(orderId);
        s.setStatus(Shipment.Status.PROCESSING);
        s.setCarrier(CARRIER);
        s.setTrackingNumber("BW" + orderId + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase());
        s.setEstimatedDelivery(estimatedDelivery);
        s.setCreatedAt(OffsetDateTime.now(clock));
        return shipments.save(s);
    }

    @Transactional
    public void cancelFor(Long orderId) {
        shipments.findByOrderId(orderId).ifPresent(s -> s.setStatus(Shipment.Status.CANCELLED));
    }

    @Transactional(readOnly = true)
    public Shipment find(Long orderId) {
        return shipments.findByOrderId(orderId).orElse(null);
    }

    @Transactional(readOnly = true)
    public ShipmentDto forOrder(Long userId, Long orderId) {
        orders.findById(orderId).filter(o -> o.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found"));
        Shipment s = shipments.findByOrderId(orderId)
                .orElseThrow(() -> ApiException.notFound("SHIPMENT_NOT_FOUND", "No shipment yet for this order"));
        return toDto(s);
    }

    public ShipmentDto toDto(Shipment s) {
        return new ShipmentDto(s.getOrderId(), s.getStatus().name(), s.getCarrier(), s.getTrackingNumber(),
                s.getEstimatedDelivery());
    }
}
