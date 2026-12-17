package com.bookworm.order.service;

import com.bookworm.cart.entity.Cart;
import com.bookworm.cart.entity.CartItem;
import com.bookworm.cart.service.CartService;
import com.bookworm.cart.service.PricingService;
import com.bookworm.catalog.entity.Book;
import com.bookworm.catalog.service.BookLockService;
import com.bookworm.common.ApiException;
import com.bookworm.common.DeliveryDateCalculator;
import com.bookworm.config.AppProperties;
import com.bookworm.order.dto.CreateOrderRequest;
import com.bookworm.order.dto.OrderDto;
import com.bookworm.order.entity.Order;
import com.bookworm.order.entity.OrderItem;
import com.bookworm.order.entity.OrderStatus;
import com.bookworm.order.mapper.OrderMapper;
import com.bookworm.order.repository.OrderRepository;
import com.bookworm.payment.entity.GiftPointsEntry;
import com.bookworm.payment.service.GiftPointsService;
import com.bookworm.user.entity.Address;
import com.bookworm.user.repository.UserRepository;
import com.bookworm.user.service.AddressService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Checkout runs in ONE transaction. Order of work matters for correctness:
 * <ol>
 *   <li>lock the user row (serialises this user's checkouts, protects the gift-points balance)</li>
 *   <li>lock the book rows in id order (PESSIMISTIC_WRITE) and refresh them</li>
 *   <li>verify stock for every line; if any fail, nothing is written and 409 OUT_OF_STOCK lists them</li>
 *   <li>price from the locked rows, snapshot address and unit prices, decrement stock, save order, clear cart</li>
 * </ol>
 * Any exception rolls the whole thing back, including the lock release.
 */
@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final UserRepository users;
    private final CartService carts;
    private final AddressService addresses;
    private final BookLockService bookLocks;
    private final PricingService pricing;
    private final GiftPointsService giftPoints;
    private final OrderRepository orders;
    private final OrderMapper orderMapper;
    private final DeliveryDateCalculator deliveryDates;
    private final AppProperties props;
    private final Clock clock;

    public record StockProblem(Long bookId, String title, int requested, int available) {}

    @Transactional
    public OrderDto checkout(Long userId, CreateOrderRequest req) {
        users.lockById(userId).orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));

        Cart cart = carts.cartOf(userId);
        if (cart.getItems().isEmpty()) {
            throw ApiException.unprocessable("CART_EMPTY", "Your cart is empty");
        }
        Address address = addresses.owned(userId, req.addressId());

        Map<Long, Book> locked = bookLocks.lockAndRefresh(
                cart.getItems().stream().map(i -> i.getBook().getId()).toList());

        List<StockProblem> problems = new ArrayList<>();
        for (CartItem item : cart.getItems()) {
            Book b = locked.get(item.getBook().getId());
            if (b == null) {
                problems.add(new StockProblem(item.getBook().getId(), item.getBook().getTitle(),
                        item.getQuantity(), 0));
            } else if (b.getStock() < item.getQuantity()) {
                problems.add(new StockProblem(b.getId(), b.getTitle(), item.getQuantity(), b.getStock()));
            }
        }
        if (!problems.isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "OUT_OF_STOCK",
                    "Some items are out of stock or have insufficient stock", problems);
        }

        BigDecimal subtotal = cart.getItems().stream()
                .map(i -> locked.get(i.getBook().getId()).getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        PricingService.Pricing p = pricing.price(subtotal, cart.getCoupon());

        int points = req.giftPointsToRedeem() == null ? 0 : req.giftPointsToRedeem();
        validatePoints(userId, points, p.total());

        OffsetDateTime now = OffsetDateTime.now(clock);
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setSubtotal(p.subtotal());
        order.setTax(p.tax());
        order.setDeliveryCharge(p.deliveryCharge());
        order.setCouponCode(cart.getCoupon() == null ? null : cart.getCoupon().getCode());
        order.setCouponDiscount(p.discount());
        order.setGiftPointsRedeemed(points);
        order.setTotalAmount(p.total().subtract(BigDecimal.valueOf(points)).setScale(2, RoundingMode.HALF_UP));
        order.setShipFirstName(address.getFirstName());
        order.setShipLastName(address.getLastName());
        order.setShipLine1(address.getLine1());
        order.setShipLine2(address.getLine2());
        order.setShipCity(address.getCity());
        order.setShipState(address.getState());
        order.setShipPinCode(address.getPinCode());
        order.setShipCountry(address.getCountry());
        order.setShipPhone(address.getPhone());
        order.setPlacedAt(now);

        for (CartItem ci : cart.getItems()) {
            Book b = locked.get(ci.getBook().getId());
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setBook(b);
            oi.setTitle(b.getTitle());
            oi.setUnitPrice(b.getPrice());
            oi.setQuantity(ci.getQuantity());
            oi.setDeliveryDate(deliveryDates.estimate(b.getDeliveryDays()));
            order.getItems().add(oi);
            b.setStock(b.getStock() - ci.getQuantity());
        }
        orders.save(order);

        if (points > 0) {
            giftPoints.record(userId, order.getId(), -points, GiftPointsEntry.Type.REDEEMED,
                    "Redeemed on order #" + order.getId());
        }

        cart.getItems().clear();
        cart.setCoupon(null);
        cart.setUpdatedAt(now);

        return orderMapper.toDto(order);
    }

    private void validatePoints(Long userId, int points, BigDecimal payableBeforePoints) {
        if (points <= 0) return;
        int balance = giftPoints.balance(userId);
        if (points > balance) {
            throw ApiException.unprocessable("INSUFFICIENT_GIFT_POINTS",
                    "You have " + balance + " gift points but tried to redeem " + points);
        }
        int max = payableBeforePoints.multiply(BigDecimal.valueOf(props.giftPoints().maxRedeemPercent()))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.DOWN).intValue();
        if (points > max) {
            throw ApiException.unprocessable("GIFT_POINTS_LIMIT_EXCEEDED",
                    "At most " + props.giftPoints().maxRedeemPercent() + "% of the order value ("
                            + max + " points) can be paid with gift points");
        }
        Objects.requireNonNull(payableBeforePoints);
    }
}
