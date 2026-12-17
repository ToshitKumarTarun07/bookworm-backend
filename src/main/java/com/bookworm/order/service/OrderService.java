package com.bookworm.order.service;

import com.bookworm.cart.dto.CartDto;
import com.bookworm.cart.entity.Cart;
import com.bookworm.cart.entity.CartItem;
import com.bookworm.cart.service.CartService;
import com.bookworm.catalog.entity.Book;
import com.bookworm.common.ApiException;
import com.bookworm.common.PageResponse;
import com.bookworm.config.AppProperties;
import com.bookworm.order.dto.BuyAgainResponse;
import com.bookworm.order.dto.OrderDto;
import com.bookworm.order.dto.OrderSummaryDto;
import com.bookworm.order.entity.Order;
import com.bookworm.order.entity.OrderItem;
import com.bookworm.order.mapper.OrderMapper;
import com.bookworm.order.repository.OrderRepository;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orders;
    private final CartService carts;
    private final OrderMapper mapper;
    private final AppProperties props;
    private final Clock clock;

    /** Newest first. Two queries total: one for the page of orders, one for all their items and books. */
    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryDto> history(Long userId, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "placedAt").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Order> result = orders.findByUserId(userId, pageable);
        List<Long> ids = result.getContent().stream().map(Order::getId).toList();
        Map<Long, Order> withItems = new HashMap<>();
        if (!ids.isEmpty()) {
            orders.findAllWithItemsByIdIn(ids).forEach(o -> withItems.put(o.getId(), o));
        }
        List<OrderSummaryDto> content = ids.stream().map(id -> mapper.toSummary(withItems.get(id))).toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages());
    }

    /** Other users' orders return 404 (not 403) so order ids cannot be probed. */
    @Transactional(readOnly = true)
    public OrderDto get(Long userId, Long orderId) {
        Order o = orders.findDetailById(orderId).filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found"));
        return mapper.toDto(o);
    }

    /** Re-adds the order's items at current prices; out-of-stock/missing items are skipped and reported. */
    @Transactional
    public BuyAgainResponse buyAgain(Long userId, Long orderId) {
        Order order = orders.findDetailById(orderId).filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found"));
        Cart cart = carts.cartOf(userId);
        List<BuyAgainResponse.Unavailable> unavailable = new ArrayList<>();
        int max = props.orders().maxQuantity();

        for (OrderItem oi : order.getItems()) {
            Book book = oi.getBook();
            CartItem existing = cart.getItems().stream()
                    .filter(c -> c.getBook().getId().equals(book.getId())).findFirst().orElse(null);
            int already = existing == null ? 0 : existing.getQuantity();
            int want = Math.min(already + oi.getQuantity(), max);
            if (book.getStock() <= 0) {
                unavailable.add(new BuyAgainResponse.Unavailable(book.getId(), book.getTitle(), "OUT_OF_STOCK"));
                continue;
            }
            int qty = Math.min(want, book.getStock());
            if (qty <= already) {
                // Nothing more can be added (already at stock/limit).
                unavailable.add(new BuyAgainResponse.Unavailable(book.getId(), book.getTitle(), "INSUFFICIENT_STOCK"));
                continue;
            }
            if (qty < already + oi.getQuantity() && qty < max) {
                unavailable.add(new BuyAgainResponse.Unavailable(book.getId(), book.getTitle(),
                        "ONLY_" + book.getStock() + "_AVAILABLE"));
            }
            if (existing == null) {
                existing = new CartItem();
                existing.setCart(cart);
                existing.setBook(book);
                cart.getItems().add(existing);
            }
            existing.setQuantity(qty);
        }
        cart.setUpdatedAt(OffsetDateTime.now(clock));
        CartDto dto = carts.get(userId);
        return new BuyAgainResponse(dto, unavailable);
    }
}
