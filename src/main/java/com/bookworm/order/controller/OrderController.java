package com.bookworm.order.controller;

import com.bookworm.common.PageResponse;
import com.bookworm.order.dto.BuyAgainResponse;
import com.bookworm.order.dto.CreateOrderRequest;
import com.bookworm.order.dto.OrderDto;
import com.bookworm.order.dto.OrderSummaryDto;
import com.bookworm.order.service.CancellationService;
import com.bookworm.order.service.CheckoutService;
import com.bookworm.order.service.OrderService;
import com.bookworm.security.AuthUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final CheckoutService checkout;
    private final OrderService orders;
    private final CancellationService cancellation;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto create(@AuthenticationPrincipal AuthUser auth, @Valid @RequestBody CreateOrderRequest req) {
        return checkout.checkout(auth.getId(), req);
    }

    @GetMapping
    public PageResponse<OrderSummaryDto> history(@AuthenticationPrincipal AuthUser auth,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return orders.history(auth.getId(), page, size);
    }

    @GetMapping("/{id}")
    public OrderDto get(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        return orders.get(auth.getId(), id);
    }

    @PostMapping("/{id}/cancel")
    public OrderDto cancel(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        return cancellation.cancel(auth.getId(), id);
    }

    @PostMapping("/{id}/buy-again")
    public BuyAgainResponse buyAgain(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        return orders.buyAgain(auth.getId(), id);
    }
}
