# Requirements Analysis: Book Worm eBookstore

Derived from the wireframes (use case, architecture, home/catalogue, product detail, cart/checkout, payment, success) and reconciled with what the backend implements.

## 1. Entities

| Entity (table) | Key fields | Wireframe source |
| --- | --- | --- |
| User (`users`) | id, email (unique), password_hash, first_name, last_name, phone, role (CUSTOMER/ADMIN), created_at | Login page, profile icon |
| Address (`addresses`) | user_id, first/last name, line1, line2, email, city, state, pin_code, country, phone, is_default | Checkout "Address" form, "Use Saved Address" |
| Category (`categories`) | name, sort_order | Left sidebar (All, Romance, Mystery ...) |
| Author (`authors`) | name, bio, photo_url | "About the writer", "My Writers" |
| Publisher (`publishers`) | name | "Published by ABC Publishers" |
| Tag (`tags`, `book_tags`) | name | Genre tags under each title (Non-fiction, Self Help) |
| Book (`books`) | isbn, title, description, about, cover/back cover URL, language, format (PAPERBACK/HARDCOVER/EBOOK), price, stock, copies_sold, published_date, delivery_days, avg_rating, rating_count, category, author, publisher | Cards, product page ("149 copies sold", rating, delivery date) |
| Review (`reviews`) | book_id, user_id, rating 1-5, comment (max 100), created_at | Review form with 0/100 counter |
| WishlistItem (`wishlist_items`) | user_id, book_id | "Add to Wishlist", "My Wishlist" |
| Cart / CartItem (`carts`, `cart_items`) | user_id (one cart per user), coupon_id; cart_id, book_id, quantity | Cart icon badge, Shopping Cart panel |
| Coupon (`coupons`) | code, type (PERCENTAGE/FLAT), value, min_order_value, max_discount, expires_at, active | "Apply Coupon" |
| Order / OrderItem (`orders`, `order_items`) | status, subtotal, tax, delivery_charge, coupon_code, coupon_discount, gift_points_redeemed, total_amount, shipping address snapshot, placed_at; title and unit_price captured at purchase | Grand Total panel, "My Orders" |
| Payment (`payments`) | method, status, amount, gateway_reference, masked_instrument, idempotency_key | Complete Payment dialog |
| GiftPointsEntry (`gift_points_ledger`) | user_id, order_id, signed points, type (EARNED/REDEEMED/REVERSED) | "Redeem gift points" |
| Shipment (`shipments`) | order_id, status, carrier, tracking_number, estimated_delivery | Architecture: Shipping domain |

## 2. Relationships

```mermaid
erDiagram
    USERS ||--o{ ADDRESSES : has
    USERS ||--o| CARTS : owns
    USERS ||--o{ ORDERS : places
    USERS ||--o{ REVIEWS : writes
    USERS ||--o{ WISHLIST_ITEMS : saves
    USERS ||--o{ GIFT_POINTS_LEDGER : accrues
    CATEGORIES ||--o{ BOOKS : groups
    AUTHORS ||--o{ BOOKS : writes
    PUBLISHERS ||--o{ BOOKS : publishes
    BOOKS }o--o{ TAGS : tagged
    BOOKS ||--o{ REVIEWS : receives
    BOOKS ||--o{ WISHLIST_ITEMS : in
    CARTS ||--o{ CART_ITEMS : contains
    BOOKS ||--o{ CART_ITEMS : in
    COUPONS ||--o{ CARTS : applied_to
    ORDERS ||--|{ ORDER_ITEMS : contains
    BOOKS ||--o{ ORDER_ITEMS : sold_as
    ORDERS ||--o{ PAYMENTS : paid_by
    ORDERS ||--o| SHIPMENTS : shipped_by
    ORDERS ||--o{ GIFT_POINTS_LEDGER : affects
```

Uniqueness: user email, book ISBN, one review per (user, book), one wishlist row per (user, book), one cart item per (cart, book), one cart per user, one shipment per order.

## 3. Features by screen

- **Home / catalogue:** search; language, format and price-range filters; sort (relevance, price, newest, bestselling, rating); category sidebar with counts; Recommended for You; Bestsellers this Month; New Launches; browse by publisher and by author.
- **Product detail:** cover images, author and publisher links, tags, price, estimated delivery date, language, rating, copies sold, Add to Cart, Add to Wishlist, About the writer, Related Reads, reviews (post and list).
- **Cart / checkout:** quantity +/-, remove, saved address or new address, apply/remove coupon, tax, delivery charge, discount, total, gift-points redemption.
- **Payment:** credit card, debit card, UPI, wallet; payable amount; retry after failure.
- **Success:** purchased items with price and delivery date, totals.
- **Account:** register, login, profile, address book, order history with Buy Again, cancel within 48 hours, gift-points balance and ledger, shipment status.
- **Admin:** book create/update/delete, stock update.

## 4. Business rules

- Estimated delivery date = today + `delivery_days`, Sundays excluded.
- Stock is checked when adding to cart and re-checked under row locks at checkout; stock decrements when the order is placed and is restored on cancellation or expiry.
- Order items keep the unit price and title from purchase time; the shipping address is snapshotted onto the order.
- Cart quantity is 1-10 per book; setting 0 removes the item.
- GST 12% on (subtotal - discount). Delivery is free at subtotal >= 499, otherwise 40. All configurable.
- Coupon: percentage (optional cap) or flat; needs to be active, unexpired and meet the minimum order. A coupon that stops qualifying after a cart change is detached.
- Gift points: 1 point = INR 1, at most 20% of the order value, never above the balance. 1 point earned per INR 100 paid. Redeemed points are returned and earned points taken back on cancellation.
- Review: rating 1-5, comment up to 100 characters, one per user per book; average rating is recomputed on each review.
- Payment: card number must pass Luhn and the card must be unexpired; CVV is validated and never stored; only a masked instrument is saved. A failed payment leaves the order in PENDING_PAYMENT. `Idempotency-Key` replays return the stored result.
- Cancellation: owner only, within 48 hours of placement, status PENDING_PAYMENT or CONFIRMED. Otherwise `CANCELLATION_WINDOW_EXPIRED` or `ORDER_NOT_CANCELLABLE`.
- Unpaid orders older than 30 minutes are cancelled by a scheduled job and their stock restored.
- Other users' orders and addresses return 404.

## 5. Decisions on points that were open or unclear in the wireframes

| Point | Decision taken |
| --- | --- |
| Sidebar shows about 20 categories, the brief mentions 12 | Seeded 19 from the sidebar, excluding "All" |
| Cart wireframe totals do not reconcile (508 vs 580) | Pricing rules govern; mock-up numbers are illustrative |
| Book format and price differ between the two catalogue slides | One consistent set seeded |
| Gift-points control not drawn on any screen | Exposed as `giftPointsToRedeem` on order placement |
| Returns, return shipments, refunds beyond cancellation, store/policy management, up-sell and cross-sell appear in the architecture diagram | Out of scope for this build |
| No wireframe for login, order history, cancel, wishlist page, My Writers | Implemented as API only |
| Payment dialog has a CVV field | Accepted for validation only, never persisted or logged |
