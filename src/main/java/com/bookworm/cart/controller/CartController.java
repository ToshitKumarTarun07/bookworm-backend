package com.bookworm.cart.controller;

import com.bookworm.cart.dto.AddCartItemRequest;
import com.bookworm.cart.dto.ApplyCouponRequest;
import com.bookworm.cart.dto.CartDto;
import com.bookworm.cart.dto.UpdateQuantityRequest;
import com.bookworm.cart.service.CartService;
import com.bookworm.security.AuthUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cart;

    @GetMapping
    public CartDto get(@AuthenticationPrincipal AuthUser auth) {
        return cart.get(auth.getId());
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CartDto add(@AuthenticationPrincipal AuthUser auth, @Valid @RequestBody AddCartItemRequest req) {
        return cart.addItem(auth.getId(), req.bookId(), req.quantity());
    }

    @PatchMapping("/items/{bookId}")
    public CartDto setQuantity(@AuthenticationPrincipal AuthUser auth, @PathVariable Long bookId,
                               @Valid @RequestBody UpdateQuantityRequest req) {
        return cart.setQuantity(auth.getId(), bookId, req.quantity());
    }

    @DeleteMapping("/items/{bookId}")
    public CartDto remove(@AuthenticationPrincipal AuthUser auth, @PathVariable Long bookId) {
        return cart.removeItem(auth.getId(), bookId);
    }

    @PostMapping("/coupon")
    public CartDto applyCoupon(@AuthenticationPrincipal AuthUser auth, @Valid @RequestBody ApplyCouponRequest req) {
        return cart.applyCoupon(auth.getId(), req.code());
    }

    @DeleteMapping("/coupon")
    public CartDto removeCoupon(@AuthenticationPrincipal AuthUser auth) {
        return cart.removeCoupon(auth.getId());
    }
}
