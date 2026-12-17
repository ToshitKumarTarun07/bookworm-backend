package com.bookworm.order.dto;

import com.bookworm.cart.dto.CartDto;
import java.util.List;

public record BuyAgainResponse(CartDto cart, List<Unavailable> unavailable) {
    public record Unavailable(Long bookId, String title, String reason) {}
}
