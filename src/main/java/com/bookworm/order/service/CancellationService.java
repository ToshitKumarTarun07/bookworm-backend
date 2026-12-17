package com.bookworm.order.service;

import com.bookworm.catalog.service.BookLockService;
import com.bookworm.common.ApiException;
import com.bookworm.config.AppProperties;
import com.bookworm.order.dto.OrderDto;
import com.bookworm.order.entity.Order;
import com.bookworm.order.entity.OrderItem;
import com.bookworm.order.entity.OrderStatus;
import com.bookworm.order.mapper.OrderMapper;
import com.bookworm.order.repository.OrderRepository;
import com.bookworm.catalog.repository.BookRepository;
import com.bookworm.payment.entity.GiftPointsEntry;
import com.bookworm.payment.entity.Payment;
import com.bookworm.payment.entity.PaymentStatus;
import com.bookworm.payment.gateway.PaymentGateway;
import com.bookworm.payment.repository.PaymentRepository;
import com.bookworm.payment.service.GiftPointsService;
import com.bookworm.shipment.service.ShipmentService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Customer cancellation and release of unpaid orders. Both lock the order row first, so they cannot
 * race with a payment on the same order, and both restore stock under the book row locks.
 */
@Service
@RequiredArgsConstructor
public class CancellationService {

    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final BookLockService bookLocks;
    private final BookRepository books;
    private final PaymentGateway gateway;
    private final GiftPointsService giftPoints;
    private final ShipmentService shipments;
    private final OrderMapper orderMapper;
    private final AppProperties props;
    private final Clock clock;

    @Transactional
    public OrderDto cancel(Long userId, Long orderId) {
        Order order = orders.findByIdForUpdate(orderId)
                .filter(o -> o.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found"));

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT && order.getStatus() != OrderStatus.CONFIRMED) {
            throw ApiException.conflict("ORDER_NOT_CANCELLABLE",
                    "Order is " + order.getStatus() + " and can no longer be cancelled");
        }
        OffsetDateTime deadline = order.getPlacedAt().plusHours(props.orders().cancelWindowHours());
        if (OffsetDateTime.now(clock).isAfter(deadline)) {
            throw ApiException.conflict("CANCELLATION_WINDOW_EXPIRED",
                    "Orders can only be cancelled within " + props.orders().cancelWindowHours() + " hours of placement");
        }
        boolean wasPaid = order.getStatus() == OrderStatus.CONFIRMED;
        restore(order, wasPaid, "Cancelled order #" + orderId);
        return orderMapper.toDto(order);
    }

    /** Releases a PENDING_PAYMENT order (used by the scheduled job). No-op if it was paid meanwhile. */
    @Transactional
    public boolean expireIfStillPending(Long orderId) {
        Order order = orders.findByIdForUpdate(orderId).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.PENDING_PAYMENT) return false;
        restore(order, false, "Order #" + orderId + " expired unpaid");
        return true;
    }

    private void restore(Order order, boolean wasPaid, String note) {
        // Restore stock under row locks, in id order.
        var locked = bookLocks.lockAndRefresh(order.getItems().stream().map(i -> i.getBook().getId()).toList());
        for (OrderItem item : order.getItems()) {
            var book = locked.get(item.getBook().getId());
            if (book != null) {
                book.setStock(book.getStock() + item.getQuantity());
                if (wasPaid) books.decrementCopiesSold(book.getId(), item.getQuantity());
            }
        }
        // Give back redeemed points.
        if (order.getGiftPointsRedeemed() > 0) {
            giftPoints.record(order.getUserId(), order.getId(), order.getGiftPointsRedeemed(),
                    GiftPointsEntry.Type.REVERSED, "Redeemed points returned: " + note);
        }
        if (wasPaid) {
            // Take back points that were earned on this payment.
            int earned = order.getTotalAmount().divideToIntegralValue(
                    BigDecimal.valueOf(props.giftPoints().earnPerRupees())).intValue();
            giftPoints.record(order.getUserId(), order.getId(), -earned, GiftPointsEntry.Type.REVERSED,
                    "Earned points reversed: " + note);
            List<Payment> paid = payments.findByOrderIdOrderByIdAsc(order.getId());
            for (Payment p : paid) {
                if (p.getStatus() == PaymentStatus.SUCCESS) {
                    gateway.refund(p.getGatewayReference(), p.getAmount());
                    p.setStatus(PaymentStatus.REFUNDED);
                }
            }
            shipments.cancelFor(order.getId());
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(OffsetDateTime.now(clock));
    }
}
