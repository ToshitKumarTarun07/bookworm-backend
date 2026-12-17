package com.bookworm.payment.service;

import com.bookworm.catalog.repository.BookRepository;
import com.bookworm.common.ApiException;
import com.bookworm.config.AppProperties;
import com.bookworm.order.dto.OrderDto;
import com.bookworm.order.entity.Order;
import com.bookworm.order.entity.OrderItem;
import com.bookworm.order.entity.OrderStatus;
import com.bookworm.order.mapper.OrderMapper;
import com.bookworm.order.repository.OrderRepository;
import com.bookworm.payment.dto.PaymentConfirmationDto;
import com.bookworm.payment.dto.PaymentDto;
import com.bookworm.payment.dto.PaymentRequest;
import com.bookworm.payment.entity.GiftPointsEntry;
import com.bookworm.payment.entity.Payment;
import com.bookworm.payment.entity.PaymentStatus;
import com.bookworm.payment.gateway.PaymentGateway;
import com.bookworm.payment.repository.PaymentRepository;
import com.bookworm.shipment.service.ShipmentService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * pay() locks the order row first, so two concurrent payments (or a payment racing a cancellation) are
 * serialised. A decline is recorded as a FAILED payment and committed (noRollbackFor), while the order
 * stays PENDING_PAYMENT so the customer can retry. Idempotency-Key replays return the stored result.
 */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final BookRepository books;
    private final PaymentValidator validator;
    private final PaymentGateway gateway;
    private final GiftPointsService giftPoints;
    private final ShipmentService shipments;
    private final OrderMapper orderMapper;
    private final AppProperties props;
    private final Clock clock;

    @Transactional(noRollbackFor = PaymentDeclinedException.class)
    public PaymentConfirmationDto pay(Long userId, Long orderId, PaymentRequest req, String idempotencyKey) {
        Order order = orders.findByIdForUpdate(orderId)
                .filter(o -> o.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found"));

        String key = idempotencyKey == null || idempotencyKey.isBlank() ? null : idempotencyKey.trim();
        if (key != null) {
            var existing = payments.findByOrderIdAndIdempotencyKey(orderId, key);
            if (existing.isPresent()) {
                return replay(existing.get(), order);
            }
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw ApiException.conflict("ORDER_NOT_PAYABLE", "Order is " + order.getStatus() + " and cannot be paid");
        }

        String masked = validator.validateAndMask(req);
        PaymentGateway.ChargeResult result = gateway.charge(
                new PaymentGateway.ChargeRequest(orderId, req.method(), order.getTotalAmount(), masked));

        Payment p = new Payment();
        p.setOrderId(orderId);
        p.setMethod(req.method());
        p.setAmount(order.getTotalAmount());
        p.setMaskedInstrument(masked);
        p.setIdempotencyKey(key);
        p.setCreatedAt(OffsetDateTime.now(clock));

        if (!result.success()) {
            p.setStatus(PaymentStatus.FAILED);
            p.setFailureReason(result.failureReason());
            payments.save(p);
            throw new PaymentDeclinedException(result.failureReason());
        }

        p.setStatus(PaymentStatus.SUCCESS);
        p.setGatewayReference(result.reference());
        payments.save(p);

        order.setStatus(OrderStatus.CONFIRMED);
        for (OrderItem item : order.getItems()) {
            books.incrementCopiesSold(item.getBook().getId(), item.getQuantity());
        }
        int earned = earnedPoints(order.getTotalAmount());
        giftPoints.record(userId, orderId, earned, GiftPointsEntry.Type.EARNED, "Earned on order #" + orderId);

        LocalDate eta = order.getItems().stream().map(OrderItem::getDeliveryDate).filter(d -> d != null)
                .max(Comparator.naturalOrder()).orElse(LocalDate.now(clock).plusDays(3));
        var shipment = shipments.create(orderId, eta);

        return new PaymentConfirmationDto("Your purchase was successful", toDto(p), orderMapper.toDto(order),
                shipments.toDto(shipment));
    }

    @Transactional(readOnly = true)
    public List<PaymentDto> list(Long userId, Long orderId) {
        orders.findById(orderId).filter(o -> o.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found"));
        return payments.findByOrderIdOrderByIdAsc(orderId).stream().map(this::toDto).toList();
    }

    /** 1 point per INR 100 spent (rounded down). Also used when reversing on cancellation. */
    public int earnedPoints(BigDecimal amountPaid) {
        return amountPaid.divideToIntegralValue(BigDecimal.valueOf(props.giftPoints().earnPerRupees())).intValue();
    }

    private PaymentConfirmationDto replay(Payment p, Order order) {
        if (p.getStatus() == PaymentStatus.FAILED) {
            throw new PaymentDeclinedException(p.getFailureReason());
        }
        OrderDto dto = orderMapper.toDto(order);
        var shipment = shipments.find(order.getId());
        return new PaymentConfirmationDto("Your purchase was successful", toDto(p), dto,
                shipment == null ? null : shipments.toDto(shipment));
    }

    PaymentDto toDto(Payment p) {
        return new PaymentDto(p.getId(), p.getOrderId(), p.getMethod().name(), p.getStatus().name(), p.getAmount(),
                p.getMaskedInstrument(), p.getGatewayReference(), p.getFailureReason(), p.getCreatedAt());
    }
}
