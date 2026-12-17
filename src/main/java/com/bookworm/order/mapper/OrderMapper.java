package com.bookworm.order.mapper;

import com.bookworm.config.AppProperties;
import com.bookworm.order.dto.OrderDto;
import com.bookworm.order.dto.OrderDto.OrderItemDto;
import com.bookworm.order.dto.OrderDto.ShippingAddressDto;
import com.bookworm.order.dto.OrderSummaryDto;
import com.bookworm.order.entity.Order;
import com.bookworm.order.entity.OrderItem;
import com.bookworm.order.entity.OrderStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Comparator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderMapper {

    private final AppProperties props;
    private final Clock clock;

    public OrderDto toDto(Order o) {
        var items = o.getItems().stream().map(this::toItem).toList();
        var latest = o.getItems().stream().map(OrderItem::getDeliveryDate).filter(d -> d != null)
                .max(Comparator.naturalOrder()).orElse(null);
        var addr = new ShippingAddressDto(o.getShipFirstName(), o.getShipLastName(), o.getShipLine1(),
                o.getShipLine2(), o.getShipCity(), o.getShipState(), o.getShipPinCode(), o.getShipCountry(),
                o.getShipPhone());
        return new OrderDto(o.getId(), o.getStatus().name(), o.getPlacedAt(), cancellableUntil(o), items,
                o.getSubtotal(), o.getTax(), o.getDeliveryCharge(), o.getCouponCode(), o.getCouponDiscount(),
                o.getGiftPointsRedeemed(), o.getTotalAmount(), addr, latest);
    }

    public OrderSummaryDto toSummary(Order o) {
        var thumbs = o.getItems().stream()
                .map(i -> new OrderSummaryDto.Thumbnail(i.getBook().getId(), i.getTitle(),
                        i.getBook().getCoverImageUrl(), i.getQuantity()))
                .toList();
        int count = o.getItems().stream().mapToInt(OrderItem::getQuantity).sum();
        return new OrderSummaryDto(o.getId(), o.getStatus().name(), o.getPlacedAt(), o.getTotalAmount(), count,
                isCancellable(o), thumbs);
    }

    public boolean isCancellable(Order o) {
        boolean statusOk = o.getStatus() == OrderStatus.PENDING_PAYMENT || o.getStatus() == OrderStatus.CONFIRMED;
        return statusOk && !OffsetDateTime.now(clock).isAfter(cancellableUntil(o));
    }

    private OffsetDateTime cancellableUntil(Order o) {
        return o.getPlacedAt().plusHours(props.orders().cancelWindowHours());
    }

    private OrderItemDto toItem(OrderItem i) {
        BigDecimal line = i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()));
        return new OrderItemDto(i.getBook().getId(), i.getTitle(), i.getBook().getAuthor().getName(),
                i.getBook().getFormat().name(), i.getBook().getCoverImageUrl(), i.getUnitPrice(), i.getQuantity(),
                line, i.getDeliveryDate());
    }
}
