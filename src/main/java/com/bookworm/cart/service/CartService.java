package com.bookworm.cart.service;

import com.bookworm.cart.dto.CartDto;
import com.bookworm.cart.dto.CartItemDto;
import com.bookworm.cart.entity.Cart;
import com.bookworm.cart.entity.CartItem;
import com.bookworm.cart.entity.Coupon;
import com.bookworm.cart.repository.CartRepository;
import com.bookworm.cart.repository.CouponRepository;
import com.bookworm.catalog.entity.Book;
import com.bookworm.catalog.repository.BookRepository;
import com.bookworm.common.ApiException;
import com.bookworm.common.DeliveryDateCalculator;
import com.bookworm.config.AppProperties;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository carts;
    private final CouponRepository coupons;
    private final BookRepository books;
    private final PricingService pricing;
    private final DeliveryDateCalculator deliveryDates;
    private final AppProperties props;
    private final Clock clock;

    @Transactional
    public CartDto get(Long userId) {
        Cart cart = cartOf(userId);
        dropCouponIfNoLongerValid(cart);
        return toDto(cart);
    }

    @Transactional
    public CartDto addItem(Long userId, Long bookId, Integer quantity) {
        int qty = quantity == null ? 1 : quantity;
        Book book = books.findById(bookId)
                .orElseThrow(() -> ApiException.notFound("BOOK_NOT_FOUND", "Book " + bookId + " not found"));
        Cart cart = cartOf(userId);
        CartItem item = find(cart, bookId);
        int newQty = (item == null ? 0 : item.getQuantity()) + qty;
        checkQuantity(book, newQty);
        if (item == null) {
            item = new CartItem();
            item.setCart(cart);
            item.setBook(book);
            cart.getItems().add(item);
        }
        item.setQuantity(newQty);
        touch(cart);
        return toDto(carts.save(cart));
    }

    @Transactional
    public CartDto setQuantity(Long userId, Long bookId, int quantity) {
        Cart cart = cartOf(userId);
        CartItem item = find(cart, bookId);
        if (item == null) {
            throw ApiException.notFound("CART_ITEM_NOT_FOUND", "Book is not in the cart");
        }
        if (quantity == 0) {
            cart.getItems().remove(item);
        } else {
            checkQuantity(item.getBook(), quantity);
            item.setQuantity(quantity);
        }
        touch(cart);
        dropCouponIfNoLongerValid(cart);
        return toDto(carts.save(cart));
    }

    @Transactional
    public CartDto removeItem(Long userId, Long bookId) {
        Cart cart = cartOf(userId);
        CartItem item = find(cart, bookId);
        if (item == null) {
            throw ApiException.notFound("CART_ITEM_NOT_FOUND", "Book is not in the cart");
        }
        cart.getItems().remove(item);
        touch(cart);
        dropCouponIfNoLongerValid(cart);
        return toDto(carts.save(cart));
    }

    @Transactional
    public CartDto applyCoupon(Long userId, String code) {
        Cart cart = cartOf(userId);
        Coupon coupon = coupons.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> ApiException.unprocessable("COUPON_INVALID", "Coupon is not valid"));
        pricing.validate(coupon, subtotal(cart));
        cart.setCoupon(coupon);
        touch(cart);
        return toDto(carts.save(cart));
    }

    @Transactional
    public CartDto removeCoupon(Long userId) {
        Cart cart = cartOf(userId);
        cart.setCoupon(null);
        touch(cart);
        return toDto(carts.save(cart));
    }

    /** Used by checkout and "buy again" to read or create the user's single active cart. */
    @Transactional
    public Cart cartOf(Long userId) {
        return carts.findByUserId(userId).orElseGet(() -> {
            Cart c = new Cart();
            c.setUserId(userId);
            c.setUpdatedAt(OffsetDateTime.now(clock));
            return carts.save(c);
        });
    }

    public BigDecimal subtotal(Cart cart) {
        return cart.getItems().stream()
                .map(i -> i.getBook().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void checkQuantity(Book book, int qty) {
        int max = props.orders().maxQuantity();
        if (qty > max) {
            throw ApiException.unprocessable("QUANTITY_LIMIT_EXCEEDED", "At most " + max + " copies per book");
        }
        if (book.getStock() < qty) {
            throw ApiException.conflict("OUT_OF_STOCK", "Only " + book.getStock() + " copies of '"
                    + book.getTitle() + "' available");
        }
    }

    private CartItem find(Cart cart, Long bookId) {
        return cart.getItems().stream().filter(i -> i.getBook().getId().equals(bookId)).findFirst().orElse(null);
    }

    private void touch(Cart cart) {
        cart.setUpdatedAt(OffsetDateTime.now(clock));
    }

    /** If the cart changed so the coupon no longer qualifies (min order, expiry), detach it. */
    private void dropCouponIfNoLongerValid(Cart cart) {
        if (cart.getCoupon() == null) return;
        try {
            pricing.validate(cart.getCoupon(), subtotal(cart));
        } catch (ApiException e) {
            cart.setCoupon(null);
        }
    }

    private CartDto toDto(Cart cart) {
        List<CartItemDto> items = cart.getItems().stream().map(i -> {
            Book b = i.getBook();
            BigDecimal line = b.getPrice().multiply(BigDecimal.valueOf(i.getQuantity()));
            return new CartItemDto(b.getId(), b.getTitle(), b.getAuthor().getName(), b.getFormat().name(),
                    b.getCoverImageUrl(), b.getPrice(), i.getQuantity(), line, b.getStock() >= i.getQuantity(),
                    deliveryDates.estimate(b.getDeliveryDays()));
        }).toList();
        PricingService.Pricing p = pricing.price(subtotal(cart), cart.getCoupon());
        int count = cart.getItems().stream().mapToInt(CartItem::getQuantity).sum();
        return new CartDto(items, count, p.subtotal(), p.tax(), p.deliveryCharge(), p.discount(),
                cart.getCoupon() == null ? null : cart.getCoupon().getCode(), p.total());
    }
}
