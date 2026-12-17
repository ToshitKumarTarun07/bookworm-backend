package com.bookworm.cart.repository;

import com.bookworm.cart.entity.Cart;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartRepository extends JpaRepository<Cart, Long> {

    /** Loads the cart with items, books, authors and coupon in a single query. */
    @EntityGraph(attributePaths = {"items", "items.book", "items.book.author", "coupon"})
    Optional<Cart> findByUserId(Long userId);
}
